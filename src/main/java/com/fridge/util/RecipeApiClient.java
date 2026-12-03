package com.fridge.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import com.fridge.dto.RecipeDTO;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Calls the Food Safety Korea Open API (COOKRCP01) and converts the JSON rows into RecipeDTO objects.
 *
 * Request:  {base-url}/{api.key}/COOKRCP01/json/{start}/{end}
 * Response: {"COOKRCP01": {"total_count": "1146", "row": [ {...}, ... ], "RESULT": {"CODE": "INFO-000", ...}}}
 * On errors (for example a wrong key) the answer only contains {"RESULT": {"CODE": "...", "MSG": "..."}}.
 *
 * Settings (config.properties): api.key (required), api.batch-size, api.base-url (optional).
 */
public class RecipeApiClient {

    private static final String DEFAULT_BASE_URL = "http://openapi.foodsafetykorea.go.kr/api";
    private static final String SERVICE_ID = "COOKRCP01";
    private static final String SUCCESS_CODE = "INFO-000";
    private static final String NO_DATA_CODE = "INFO-200";
    private static final int MANUAL_STEP_COUNT = 20;
    private static final String STEP_SEPARATOR = "||";

    // Some answers end a step with a stray letter after the sentence mark ("...한다.a"). Strict guess: remove it.
    private static final Pattern STRAY_LETTER_AT_END = Pattern.compile("(?<=[.!?…])[A-Za-z]$");

    /**
     * One answer of the API: the total number of recipes, the recipes of the requested range,
     * skipped rows, and whether the answer still looked incomplete after all retries.
     */
    public record Page(int totalCount, List<RecipeDTO> recipes, int skippedRows, boolean incomplete) {
    }

    private static final int MAX_ATTEMPTS = 3;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final String baseUrl;
    private final String apiKey;
    private final int batchSize;
    private long retryDelayMillis = 1500; // waits 1x, 2x, ... this long between attempts (tests make it short)

    /** Reads the settings. Throws IllegalStateException (with a Korean message) when the key is not set. */
    public RecipeApiClient() {
        String key = ConfigLoader.get("api.key", "");
        if (key.isBlank() || key.startsWith("YOUR_")) {
            throw new IllegalStateException("config.properties의 api.key에 식품안전나라 인증키를 입력해 주세요.");
        }
        this.apiKey = key;

        String url = ConfigLoader.get("api.base-url", DEFAULT_BASE_URL);
        this.baseUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;

        this.batchSize = Math.max(1, ConfigLoader.getInt("api.batch-size", 1000));
    }

    /** Number of recipes requested per call. */
    public int getBatchSize() {
        return batchSize;
    }

    /** Only for tests: shortens the pause between attempts. */
    void setRetryDelayMillis(long millis) {
        this.retryDelayMillis = millis;
    }

    /**
     * Like {@link #fetchPage}, but asks again (up to 3 attempts) when the answer looks incomplete.
     * The public API sometimes answers with fewer recipes than it has; a retry usually helps.
     *
     * An answer is incomplete when
     *  - it contains fewer rows than the range should have (the total_count tells how many exist), or
     *  - it is the first call (knownTotal &lt; 0) and total_count is smaller than minExpectedTotal
     *    (the number of recipes we already stored).
     *
     * @param knownTotal       total_count of an earlier call, or -1 for the very first call
     * @param minExpectedTotal number of recipes already in the database (0 = no expectation)
     * @param logger           receives one line per attempt (may be null)
     */
    public Page fetchPageWithRetry(int start, int end, int knownTotal, int minExpectedTotal,
            Consumer<String> logger) throws IOException {
        Page page = null;
        boolean incomplete = false;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            page = fetchPage(start, end);

            int received = page.recipes().size() + page.skippedRows();
            int total = (knownTotal < 0) ? page.totalCount() : knownTotal;
            int expectedRows = Math.max(0, Math.min(end, total) - start + 1);
            incomplete = received < expectedRows
                    || (knownTotal < 0 && page.totalCount() < minExpectedTotal);

            if (logger != null) {
                logger.accept("API range " + start + "-" + end + " attempt " + attempt + ": total_count="
                        + page.totalCount() + ", rows=" + received + " (skipped " + page.skippedRows()
                        + "), expected rows=" + expectedRows + (incomplete ? "  -> INCOMPLETE" : ""));
            }
            if (!incomplete) {
                break;
            }
            if (attempt < MAX_ATTEMPTS) {
                try {
                    Thread.sleep(retryDelayMillis * attempt);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("API 호출이 중단되었습니다.");
                }
            }
        }
        return new Page(page.totalCount(), page.recipes(), page.skippedRows(), incomplete);
    }

    /**
     * Fetches the recipes from number {@code start} to {@code end} (both inclusive, starting at 1).
     *
     * @throws IOException when the network fails or the API answers with an error
     */
    public Page fetchPage(int start, int end) throws IOException {
        String body = request(start, end);

        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(body);
            if (!parsed.isJsonObject()) {
                throw new IOException("API 응답이 예상한 JSON 형식이 아닙니다.");
            }
            root = parsed.getAsJsonObject();
        } catch (JsonParseException e) {
            throw new IOException("API 응답을 JSON으로 읽을 수 없습니다.", e);
        }

        // Error answer: only RESULT at the top
        if (!root.has(SERVICE_ID)) {
            throw new IOException("API 오류: " + describeResult(root.get("RESULT")));
        }

        JsonElement serviceElement = root.get(SERVICE_ID);
        if (!serviceElement.isJsonObject()) {
            throw new IOException("API 응답 형식이 올바르지 않습니다.");
        }
        JsonObject service = serviceElement.getAsJsonObject();

        String code = resultCode(service.get("RESULT"));
        if (code != null && !code.equals(SUCCESS_CODE) && !code.equals(NO_DATA_CODE)) {
            throw new IOException("API 오류: " + describeResult(service.get("RESULT")));
        }

        int totalCount = parseIntOrZero(text(service, "total_count"));
        List<RecipeDTO> recipes = new ArrayList<>();
        int skipped = 0;

        JsonElement rows = service.get("row");
        if (rows != null && rows.isJsonArray()) {
            for (JsonElement element : rows.getAsJsonArray()) {
                RecipeDTO recipe = element.isJsonObject() ? toRecipe(element.getAsJsonObject()) : null;
                if (recipe == null) {
                    skipped++;
                } else {
                    recipes.add(recipe);
                }
            }
        }
        return new Page(totalCount, recipes, skipped, false);
    }

    // ------------------------------------------------------------------ HTTP

    private String request(int start, int end) throws IOException {
        // The key is part of the address, so it must never be written into an error message.
        String url = baseUrl + "/" + apiKey + "/" + SERVICE_ID + "/json/" + start + "/" + end;
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("API 호출이 중단되었습니다.", e);
        } catch (IOException e) {
            // the original message may contain the address (and so the key): use our own message
            throw new IOException("API 서버에 연결하지 못했습니다. 네트워크 상태를 확인해 주세요.");
        }
        if (response.statusCode() != 200) {
            throw new IOException("API 서버가 오류를 반환했습니다. (HTTP " + response.statusCode() + ")");
        }
        return response.body();
    }

    // ------------------------------------------------------------------ JSON -> RecipeDTO

    /** Converts one JSON row. Returns null when the row cannot be used (no number or no name). */
    private RecipeDTO toRecipe(JsonObject row) {
        int recipeId;
        try {
            recipeId = Integer.parseInt(text(row, "RCP_SEQ"));
        } catch (NumberFormatException e) {
            return null;
        }
        String name = limit(text(row, "RCP_NM"), 100);
        if (name.isEmpty()) {
            return null;
        }

        String rawIngredients = text(row, "RCP_PARTS_DTLS");

        RecipeDTO recipe = new RecipeDTO();
        recipe.setRecipeId(recipeId);
        recipe.setName(name);
        recipe.setCategory(emptyToNull(limit(text(row, "RCP_PAT2"), 50)));
        recipe.setCookingMethod(emptyToNull(limit(text(row, "RCP_WAY2"), 50)));
        recipe.setCalories(parseCalories(text(row, "INFO_ENG")));
        recipe.setIngredientsRaw(emptyToNull(rawIngredients));
        recipe.setThumbnailUrl(emptyToNull(limit(text(row, "ATT_FILE_NO_MAIN"), 255)));
        recipe.setManualSteps(emptyToNull(joinManualSteps(row)));
        recipe.setIngredients(IngredientParser.parse(rawIngredients));
        return recipe;
    }

    /** Calories: decimals are cut off, an empty or invalid value becomes 0. */
    static int parseCalories(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }
        try {
            int calories = (int) Double.parseDouble(value.trim());
            return Math.max(calories, 0);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** MANUAL01..MANUAL20 without the empty ones, joined with "||". */
    private String joinManualSteps(JsonObject row) {
        List<String> steps = new ArrayList<>();
        for (int i = 1; i <= MANUAL_STEP_COUNT; i++) {
            String step = cleanStep(text(row, String.format("MANUAL%02d", i)));
            if (!step.isEmpty()) {
                steps.add(step);
            }
        }
        return String.join(STEP_SEPARATOR, steps);
    }

    static String cleanStep(String step) {
        String trimmed = step == null ? "" : step.trim();
        return STRAY_LETTER_AT_END.matcher(trimmed).replaceAll("").trim();
    }

    // ------------------------------------------------------------------ small helpers

    /** Text of a field, or "" when it is missing or null. */
    private static String text(JsonObject object, String key) {
        JsonElement element = object.get(key);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return "";
        }
        return element.getAsString().trim();
    }

    private static String resultCode(JsonElement result) {
        if (result != null && result.isJsonObject()) {
            String code = text(result.getAsJsonObject(), "CODE");
            return code.isEmpty() ? null : code;
        }
        return null;
    }

    private static String describeResult(JsonElement result) {
        if (result != null && result.isJsonObject()) {
            JsonObject object = result.getAsJsonObject();
            String message = text(object, "MSG");
            String code = text(object, "CODE");
            if (!message.isEmpty()) {
                return code.isEmpty() ? message : message + " (" + code + ")";
            }
        }
        return "알 수 없는 오류";
    }

    private static int parseIntOrZero(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String limit(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }
}
