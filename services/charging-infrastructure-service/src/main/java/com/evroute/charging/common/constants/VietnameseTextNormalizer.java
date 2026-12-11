package com.evroute.charging.common.constants;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class VietnameseTextNormalizer {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    public static final String SQL_VIETNAMESE_ACCENTED =
            "áàảãạăắằẳẵặâấầẩẫậđéèẻẽẹêếềểễệíìỉĩịóòỏõọôốồổỗộơớờởỡợúùủũụưứừửữựýỳỷỹỵ";
    public static final String SQL_VIETNAMESE_ASCII =
            "aaaaaaaaaaaaaaaaadeeeeeeeeeeeiiiiiooooooooooooooooouuuuuuuuuuuyyyyy";

    private VietnameseTextNormalizer() {
    }

    public static String normalize(String input) {
        if (input == null) {
            return "";
        }

        String trimmed = input.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }

        String replacedD = trimmed.replace('đ', 'd');
        String decomposed = Normalizer.normalize(replacedD, Normalizer.Form.NFD);
        String stripped = COMBINING_MARKS.matcher(decomposed).replaceAll("");

        return WHITESPACE.matcher(stripped).replaceAll(" ");
    }

    public static String escapeLikePattern(String normalizedText) {
        if (normalizedText == null || normalizedText.isEmpty()) {
            return "";
        }

        return normalizedText
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
