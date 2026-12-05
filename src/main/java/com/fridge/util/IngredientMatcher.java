package com.fridge.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Decides whether an ingredient the member has ("fridge name") is the same ingredient as one a recipe needs.
 * (design 4.3, rule "C" chosen after checking the real ingredient names)
 *
 * Both names are first turned into a "canonical form":
 *  1. all spaces removed, lower case                          " 다진 마늘 "        -> "다진마늘"
 *  2. a trailing note about the preparation removed            "마늘다진것"         -> "마늘"
 *  3. a leading preparation word removed                       "다진마늘", "다진파"   -> "마늘", "파"
 *  4. synonyms replaced by one representative word             "달걀흰자"           -> "계란흰자"
 *
 * Two canonical names match when
 *  - they are equal, or
 *  - both have two or more letters and one ENDS WITH the other   ("청양고추" / "고추", "다진마늘" / "마늘")
 *    (ends with, not "contains": the fridge item 고추 must not match 고추장, 새우 must not match 새우젓,
 *     감자 must not match 감자전분, 호박 must not match 호박잎)
 *  - or one is the other plus a body-part word                   ("새우" / "새우살", "돼지고기" / "돼지고기등심")
 * Words of one letter ("무", "파", "배") match only when equal (after synonyms).
 */
public final class IngredientMatcher {

    /** Notes the data puts behind a name: "마늘 다진 것", "양파채썬것". */
    private static final Pattern TRAILING_NOTE = Pattern.compile(
            "(?:다진|채썬|채친|갈은|마른|작게자른|갠|큰|작은|불린|삶은|데친|으깬|썬|볶은|구운)것$");

    /** Preparation words in front of a name: "다진파", "송송썬붉은고추". Longest first. */
    private static final List<String> LEADING_NOTES = List.of(
            "껍질벗긴", "얇게썬", "송송썬", "채썬", "채친", "다진", "불린", "삶은", "데친", "구운", "볶은", "으깬", "갈은", "마른");

    /** A name plus one of these (a part or a cut) is still the same ingredient: 새우살, 돼지고기등심, 계란노른자. */
    private static final Set<String> PART_WORDS = Set.of(
            "살", "살코기", "등심", "안심", "양지", "사태", "우둔살", "목살", "삼겹살", "가슴살", "다리살", "목심",
            "갈비", "채끝", "앞다리살", "뒷다리살", "불고기", "다짐육", "구이용", "찌개용", "국거리", "수육용",
            "흰자", "노른자");

    /** variant -> representative word, filled by group(); sorted longest variant first in VARIANTS. */
    private static final Map<String, String> SYNONYMS = new LinkedHashMap<>();
    private static final List<Map.Entry<String, String>> VARIANTS;

    static {
        // The first word of a group is the representative. (Starting set; extend it when real use shows gaps.)
        group("계란", "달걀");
        group("소고기", "쇠고기");
        group("파", "대파", "쪽파", "실파");
        group("전분", "녹말가루", "감자전분", "녹말");
        group("요거트", "요구르트", "플레인요거트");
        group("브로콜리", "브로컬리");
        group("파프리카", "홍파프리카", "홍피망");
        group("들깨가루", "들깻가루");
        group("새송이", "새송이버섯");
        group("양송이", "양송이버섯");
        group("표고", "표고버섯");
        group("올리브유", "올리브오일");
        group("청주", "정종");
        group("후추", "후춧가루");

        List<Map.Entry<String, String>> list = new ArrayList<>(SYNONYMS.entrySet());
        list.sort(Comparator.comparingInt((Map.Entry<String, String> e) -> e.getKey().length()).reversed());
        VARIANTS = List.copyOf(list);
    }

    private IngredientMatcher() {
    }

    private static void group(String representative, String... variants) {
        for (String variant : variants) {
            SYNONYMS.put(variant, representative);
        }
    }

    // ------------------------------------------------------------------ canonical form

    /** Removes all spaces and lower-cases ("다진 마늘" -> "다진마늘"). */
    public static String normalize(String name) {
        if (name == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!Character.isWhitespace(c) && c != '\u3000') {
                sb.append(c);
            }
        }
        return sb.toString().toLowerCase(Locale.ROOT);
    }

    /** The form used for comparing (see the class comment). */
    public static String canonical(String name) {
        String s = normalize(name);

        String withoutNote = TRAILING_NOTE.matcher(s).replaceFirst("");
        if (!withoutNote.isEmpty()) {
            s = withoutNote;
        }

        for (String note : LEADING_NOTES) {
            if (s.startsWith(note) && s.length() > note.length()) {
                s = s.substring(note.length());
                break;
            }
        }

        return applySynonyms(s);
    }

    /** A synonym is replaced when it is the whole name or its first/last part ("달걀흰자" -> "계란흰자"). */
    private static String applySynonyms(String name) {
        String s = name;
        for (Map.Entry<String, String> entry : VARIANTS) {
            String variant = entry.getKey();
            String representative = entry.getValue();
            if (s.equals(variant)) {
                s = representative;
            } else if (s.startsWith(variant)) {
                s = representative + s.substring(variant.length());
            } else if (s.endsWith(variant)) {
                s = s.substring(0, s.length() - variant.length()) + representative;
            }
        }
        return s;
    }

    // ------------------------------------------------------------------ matching

    /** True if the fridge ingredient and the recipe ingredient are the same ingredient. */
    public static boolean matches(String fridgeName, String recipeIngredientName) {
        return matchesCanonical(canonical(fridgeName), canonical(recipeIngredientName));
    }

    /** Like {@link #matches} for names that are already canonical (so the fridge names are prepared only once). */
    
    
    
    public static boolean matchesCanonical(String fridge, String recipe) {
        if (fridge.isEmpty() || recipe.isEmpty()) {
            return false;
        }
        if (fridge.equals(recipe)) {
            return true;
        }
        if (fridge.length() < 2 || recipe.length() < 2) {
            return false; // one-letter names must be equal
        }
        if (recipe.endsWith(fridge) || fridge.endsWith(recipe)) {
            return true;
        }
        return isNamePlusPart(recipe, fridge) || isNamePlusPart(fridge, recipe);
    }

    
    
    
    /** True if {@code longer} is {@code base} followed by one body-part word ("새우살" = "새우" + "살"). */
    private static boolean isNamePlusPart(String longer, String base) {
        return longer.startsWith(base) && PART_WORDS.contains(longer.substring(base.length()));
    }

    /** True if the recipe ingredient matches at least one of the (already canonical) fridge names. */
    public static boolean matchesAny(Collection<String> canonicalFridgeNames, String recipeIngredientName) {
        String recipe = canonical(recipeIngredientName);
        for (String fridge : canonicalFridgeNames) {
            if (matchesCanonical(fridge, recipe)) {
                return true;
            }
        }
        return false;
    }
}
