package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;

import java.util.Locale;
import java.util.Map;

public record StationImageUploadSpec(
        byte[] content,
        String contentType,
        String extension
) {

    public static final long MAX_IMAGE_SIZE_BYTES = 5_242_880L;

    private static final Map<String, String> ALLOWED_CONTENT_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    public StationImageUploadSpec {
        if (content == null || content.length == 0) {
            throw DomainException.invalidField("file", "tệp ảnh không được để trống");
        }
        if (content.length > MAX_IMAGE_SIZE_BYTES) {
            throw DomainException.invalidField("file", "dung lượng ảnh tối đa là 5 MB");
        }

        String normalizedType = normalizeContentType(contentType);
        String resolvedExtension = ALLOWED_CONTENT_TYPES.get(normalizedType);
        if (resolvedExtension == null) {
            throw DomainException.invalidField(
                    "file",
                    "chỉ hỗ trợ định dạng ảnh JPEG, PNG hoặc WEBP"
            );
        }

        if (!matchesMagicBytes(content, resolvedExtension)) {
            throw DomainException.invalidField(
                    "file",
                    "nội dung tệp không khớp định dạng ảnh hợp lệ (" + resolvedExtension.toUpperCase(Locale.ROOT) + ")"
            );
        }

        content = content.clone();
        contentType = "jpg".equals(resolvedExtension) ? "image/jpeg" : normalizedType;
        extension = resolvedExtension;
    }

    public static StationImageUploadSpec of(byte[] content, String contentType) {
        return new StationImageUploadSpec(content, contentType, null);
    }

    private static String normalizeContentType(String rawContentType) {
        if (rawContentType == null || rawContentType.isBlank()) {
            return "";
        }

        String trimmed = rawContentType.trim().toLowerCase(Locale.ROOT);
        int semicolon = trimmed.indexOf(';');

        return semicolon >= 0 ? trimmed.substring(0, semicolon).trim() : trimmed;
    }

    private static boolean matchesMagicBytes(byte[] bytes, String ext) {
        return switch (ext) {
            case "jpg" -> bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
            case "png" -> bytes.length >= 8
                    && (bytes[0] & 0xFF) == 0x89
                    && bytes[1] == 0x50
                    && bytes[2] == 0x4E
                    && bytes[3] == 0x47;
            case "webp" -> bytes.length >= 12
                    && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }
}
