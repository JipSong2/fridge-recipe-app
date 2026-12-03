package com.fridge.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import com.fridge.dto.RecipeIngredientDTO;

/**
 * Cleans the free-text ingredient field (RCP_PARTS_DTLS) of a recipe into single ingredients,
 * and decides which of them are basic seasonings.  (design: chapter 4.1, 4.2)
 *
 * The real data is line based. Typical shapes (checked on 1000 real recipes):
 * <pre>
 *   새우두부계란찜                                  <- title line (no quantity at all)
 *   연두부 75g(3/4모), 칵테일새우 20g(5마리)          <- ingredients with quantities
 *   고명                                          <- heading line
 *   재료 통조림 햄(30g), 우유(100g)                  <- group label + first ingredient, no colon
 *   완자 다진 돼지고기(20g), 다진 파(5g)             <- group label can be any word
 *   육수 돼지고기(앞다리살, 100g)                    <- comma inside brackets
 *   - 닭가슴살 : 닭살(100g), 소금(0.2g)             <- "label : ingredient"
 *   ... 후춧가루 0.01g<br />저나트륨 양념간장:간장 6g   <- HTML line break
 * </pre>
 *
 * Steps (per recipe):
 *  1. HTML: &lt;br&gt; and every other tag become line breaks
 *  2. split into lines; a line without any quantity, comma or colon is a heading/title -> skipped
 *  3. per line: remove brackets and their content (a bracket also ends an ingredient),
 *     split into pieces by commas and similar separators
 *     (a missing comma after a measured quantity such as "30g 근대" is repaired)
 *  4. per piece: remove "label :" prefixes, quantities, special characters
 *  5. the first piece of a line may start with a group label ("재료", "…소스", "완자") -> removed
 *  6. remove empty/too long pieces and duplicates
 */
public final class IngredientParser {

    /**
     * Basic seasonings that most homes have. (code constant, easy to edit later)
     * A name is "basic" when it equals one of these, or - for entries of two or more letters -
     * contains one (e.g. 국간장 contains 간장). One-letter entries (물, 깨) must match exactly,
     * so that 물엿 is not treated as water.
     */
    private static final List<String> BASIC_SEASONINGS = List.of(
            "소금", "후추", "후춧가루", "설탕", "간장", "참기름", "들기름", "식용유", "올리브유", "올리브오일",
            "포도씨유", "카놀라유", "튀김기름", "물", "식초", "맛술", "미림", "청주", "정종", "고춧가루",
            "다진마늘", "마늘다진것", "깨", "통깨", "참깨", "깨소금");

    /** Words that name a group of ingredients ("재료", "양념", ...). They are not ingredients. */
    private static final Set<String> LABEL_WORDS = Set.of(
            "재료", "주재료", "부재료", "속재료", "양념", "양념장", "소스", "드레싱", "육수", "반죽", "밑간",
            "고명", "장식", "곁들임", "토핑", "국물");

    /** If a piece consists of nothing but one of these words it is dropped ("재료 1인분 봄동 10g" -> "재료" + "봄동"). */
    private static final Set<String> PURE_LABELS = Set.of(
            "재료", "주재료", "부재료", "속재료", "양념", "고명", "장식", "곁들임", "토핑");

    /** A word ending with one of these names a group too ("허브오일드레싱", "고기완자양념", ...). */
    private static final List<String> LABEL_SUFFIXES = List.of(
            "소스", "드레싱", "양념", "양념장", "밑간", "재료", "육수", "반죽");

    /**
     * Group names that are only trusted at the START of a line (checked on 1000 real recipes):
     * there every multi-word piece whose first word is one of these (or ends like 볶음밥, 두부강된장,
     * 콩나물무침, 홍초물) was a group label. In the middle of a line the same shapes can be real
     * ingredients ("일식된장 미소"), and "소" is also the first syllable of beef words.
     */
    private static final Set<String> LINE_START_LABELS = Set.of("소", "완자", "굴림만두", "새알심");

    /** The longest ingredient name we keep (same limit as the fridge input). */
    private static final int MAX_NAME_LENGTH = 20;

    // 1. HTML
    private static final Pattern HTML_BREAK = Pattern.compile("<\\s*br\\s*/?\\s*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");

    // 2. lines, and what makes a line "has a quantity"
    private static final Pattern LINE_BREAKS = Pattern.compile("\\r\\n|\\r|\\n");
    private static final Pattern HAS_QUANTITY =
            Pattern.compile("[0-9¼½¾⅐-⅞]|약간|적당량|적당히|조금|소량|한줌");
    private static final Pattern HAS_SEPARATOR_OR_COLON = Pattern.compile("[,，、;；:：]");

    // 3. brackets: "(" "（" "[" "［" ... innermost pair first, repeated for nested brackets
    private static final Pattern BRACKET_PAIR =
            Pattern.compile("[(（\\[［][^()（）\\[\\]［］]*[)）\\]］]");
    private static final Pattern FIRST_OPEN_BRACKET = Pattern.compile("[(（\\[［].*$");
    private static final Pattern STRAY_BRACKETS = Pattern.compile("[)）\\]］]");

    // separators between ingredients (circled numbers such as ① ② also separate)
    private static final Pattern SEPARATORS =
            Pattern.compile("[,，、;；·ㆍ/／\\u2460-\\u2473]+");

    // 4. leading marks such as ●, ★, ①, -
    private static final Pattern LEADING_MARKS =
            Pattern.compile("^[\\s●○◎■□◆◇▶▷★☆※•*\\-\\u2460-\\u2473]+");

    // quantities: sizes like 5x5, then number (with fraction/decimal) + optional unit (longest first)
    private static final Pattern DIMENSION =
            Pattern.compile("[0-9.]+\\s*[xX×]\\s*[0-9.]+\\s*(?:cm|mm|m)?", Pattern.CASE_INSENSITIVE);
    private static final String UNITS =
            "큰술|작은술|티스푼|스푼|숟가락|인분|조각|토막|공기|그릇|접시|봉지|송이|가닥|줄기|꼬집|덩어리|덩이|"
            + "움큼|방울|꼭지|포기|뿌리|마리|스틱|kg|ml|mg|mm|cm|cc|g|l|m|컵|개|모|쪽|장|봉|통|줌|알|근|대|단|캔|병|잔|판|포|팩|줄";
    private static final Pattern QUANTITY =
            Pattern.compile("[0-9¼½¾⅐-⅞]+(?:[.][0-9]+)?\\s*(?:" + UNITS + ")?", Pattern.CASE_INSENSITIVE);
    private static final Pattern QUANTITY_WORDS =
            Pattern.compile("약간씩|약간|적당량|적당히|조금|소량|한줌|각각|정도|가량|내외|기준|분량|사방|정사각형");
    // one-syllable fillers such as "약 200g" or "각 씩" are removed only when they stand alone
    private static final Pattern STANDALONE_FILLERS =
            Pattern.compile("(?<![가-힣A-Za-z])(?:약|각|총|등|및|또는|씩|cm|mm|m)(?![가-힣A-Za-z])");

    // a comma is missing when a measured quantity (number + unit) is directly followed by another name
    private static final Pattern MISSING_COMMA =
            Pattern.compile("([0-9]+(?:[.][0-9]+)?\\s*(?:" + UNITS + "))\\s+(?=[가-힣A-Za-z])", Pattern.CASE_INSENSITIVE);

    // 5. everything except Korean letters, English letters and spaces
    private static final Pattern NON_TEXT = Pattern.compile("[^가-힣A-Za-z\\s]");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private IngredientParser() {
    }

    /**
     * Cleans the raw ingredient text into a list of unique ingredients (order kept).
     * Returns an empty list for null or empty input.
     */
    public static List<RecipeIngredientDTO> parse(String raw) {
        List<RecipeIngredientDTO> result = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }

        // key = name without spaces, lower case -> avoids "다진 마늘" / "다진마늘" duplicates
        Map<String, String> unique = new LinkedHashMap<>();

        String text = HTML_BREAK.matcher(raw).replaceAll("\n");
        text = HTML_TAG.matcher(text).replaceAll("\n").replace("&nbsp;", " ");

        for (String line : LINE_BREAKS.split(text)) {
            if (line.isBlank()) {
                continue;
            }
            if (isHeadingLine(line)) {
                continue;
            }

            String withoutBrackets = removeBrackets(line);
            String[] pieces = SEPARATORS.split(MISSING_COMMA.matcher(withoutBrackets).replaceAll("$1,"));
            boolean firstPiece = true;
            for (String piece : pieces) {
                String name = cleanPiece(piece, firstPiece);
                if (!piece.isBlank()) {
                    firstPiece = false; // only the first piece with content can start with a group label
                }
                if (name.isEmpty()) {
                    continue;
                }
                String key = removeSpaces(name).toLowerCase(Locale.ROOT);
                if (key.length() > MAX_NAME_LENGTH) {
                    continue; // probably a sentence, not an ingredient
                }
                unique.putIfAbsent(key, name);
            }
        }

        for (String name : unique.values()) {
            result.add(new RecipeIngredientDTO(name, isBasic(name)));
        }
        return result;
    }

    /** True if the ingredient name is a basic seasoning (see BASIC_SEASONINGS). */
    public static boolean isBasic(String name) {
        if (name == null) {
            return false;
        }
        String normalized = removeSpaces(name);
        for (String basic : BASIC_SEASONINGS) {
            if (normalized.equals(basic)) {
                return true;
            }
            if (basic.length() >= 2 && normalized.contains(basic)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ internals

    /**
     * A heading or title line has no quantity (digits, "약간", ...), no comma and no colon,
     * for example the recipe title or "고명". In the real data every ingredient line has a quantity,
     * but a line that is only a basic seasoning (like "소금") is kept to be safe.
     */
    private static boolean isHeadingLine(String line) {
        if (HAS_QUANTITY.matcher(line).find() || HAS_SEPARATOR_OR_COLON.matcher(line).find()) {
            return false;
        }
        String name = cleanPiece(removeBrackets(line), false);
        return name.isEmpty() || !isBasic(name);
    }

    private static String removeBrackets(String text) {
        String current = text;
        while (true) {
            String next = BRACKET_PAIR.matcher(current).replaceAll(",");
            if (next.equals(current)) {
                return current;
            }
            current = next;
        }
    }

    private static String cleanPiece(String piece, boolean firstPieceOfLine) {
        String s = piece.trim();

        // unclosed bracket -> cut there; stray closing brackets -> remove
        s = FIRST_OPEN_BRACKET.matcher(s).replaceAll("");
        s = STRAY_BRACKETS.matcher(s).replaceAll("");

        // "label : ingredient" -> keep only what is after the last colon
        s = LEADING_MARKS.matcher(s).replaceFirst("");
        int colon = Math.max(s.lastIndexOf(':'), s.lastIndexOf('：'));
        if (colon >= 0) {
            s = s.substring(colon + 1);
        }

        // quantities
        s = DIMENSION.matcher(s).replaceAll(" ");
        s = QUANTITY.matcher(s).replaceAll(" ");
        s = QUANTITY_WORDS.matcher(s).replaceAll(" ");
        s = STANDALONE_FILLERS.matcher(s).replaceAll(" ");

        // special characters, spaces
        s = NON_TEXT.matcher(s).replaceAll(" ");
        s = SPACES.matcher(s).replaceAll(" ").trim();

        String name = removeGroupLabel(s, firstPieceOfLine);
        return PURE_LABELS.contains(name) ? "" : name;
    }

    /**
     * "재료 통조림 햄" -> "통조림 햄", "닭고기 삶는 재료 된장" -> "된장", "허브오일드레싱 양파" -> "양파".
     * Everything up to the LAST label word is removed, but never the last word itself
     * (so "사골육수" or "통조림 햄" alone stay as they are).
     */
    private static String removeGroupLabel(String name, boolean firstPieceOfLine) {
        String[] tokens = name.split(" ");
        if (tokens.length < 2) {
            return name;
        }
        int lastLabel = -1;
        for (int i = 0; i < tokens.length - 1; i++) {
            if (isLabelToken(tokens[i], firstPieceOfLine)) {
                lastLabel = i;
            }
        }
        if (lastLabel < 0) {
            return name;
        }
        return String.join(" ", java.util.Arrays.copyOfRange(tokens, lastLabel + 1, tokens.length));
    }

    private static boolean isLabelToken(String token, boolean atLineStart) {
        if (LABEL_WORDS.contains(token)) {
            return true;
        }
        for (String suffix : LABEL_SUFFIXES) {
            if (token.length() > suffix.length() && token.endsWith(suffix)) {
                return true;
            }
        }
        if (!atLineStart) {
            return false;
        }
        return LINE_START_LABELS.contains(token)
                || (token.length() > 2 && token.endsWith("무침"))
                || (token.length() >= 2 && token.endsWith("밥"))
                || (token.length() >= 3 && token.endsWith("장"))
                || (token.length() >= 3 && token.endsWith("초물"))
                || (token.length() >= 3 && token.endsWith("촛물"));
    }

    private static String removeSpaces(String s) {
        return SPACES.matcher(s).replaceAll("");
    }
}
