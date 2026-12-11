package com.evroute.charging.common.model;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.error.DomainException;

import java.util.Locale;

public record BoundingBox(
        double minLongitude,
        double minLatitude,
        double maxLongitude,
        double maxLatitude
) {

    private static final int EXPECTED_PARTS = 4;

    public BoundingBox {
        validateLongitude(minLongitude, "bbox");
        validateLongitude(maxLongitude, "bbox");
        validateLatitude(minLatitude, "bbox");
        validateLatitude(maxLatitude, "bbox");

        if (minLongitude >= maxLongitude) {
            throw DomainException.invalidField("bbox", "minLongitude phải nhỏ hơn maxLongitude");
        }
        if (minLatitude >= maxLatitude) {
            throw DomainException.invalidField("bbox", "minLatitude phải nhỏ hơn maxLatitude");
        }
    }

    public static BoundingBox parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw DomainException.invalidField(
                    "bbox",
                    "phải có dạng minLongitude,minLatitude,maxLongitude,maxLatitude"
            );
        }

        String[] parts = raw.trim().split(",", -1);
        if (parts.length != EXPECTED_PARTS) {
            throw DomainException.invalidField(
                    "bbox",
                    "phải gồm đúng 4 số minLongitude,minLatitude,maxLongitude,maxLatitude"
            );
        }

        try {
            double minLon = Double.parseDouble(parts[0].trim());
            double minLat = Double.parseDouble(parts[1].trim());
            double maxLon = Double.parseDouble(parts[2].trim());
            double maxLat = Double.parseDouble(parts[3].trim());

            return new BoundingBox(minLon, minLat, maxLon, maxLat);
        } catch (NumberFormatException ex) {
            throw DomainException.invalidField("bbox", "tọa độ bbox không phải số hợp lệ");
        }
    }

    public String format() {
        return String.format(
                Locale.ROOT,
                "%s,%s,%s,%s",
                Double.toString(minLongitude),
                Double.toString(minLatitude),
                Double.toString(maxLongitude),
                Double.toString(maxLatitude)
        );
    }

    private static void validateLatitude(double value, String field) {
        if (!Double.isFinite(value)
                || value < GeoConstants.MIN_LATITUDE
                || value > GeoConstants.MAX_LATITUDE) {
            throw DomainException.invalidField(field, "vĩ độ phải nằm trong khoảng [-90, 90]");
        }
    }

    private static void validateLongitude(double value, String field) {
        if (!Double.isFinite(value)
                || value < GeoConstants.MIN_LONGITUDE
                || value > GeoConstants.MAX_LONGITUDE) {
            throw DomainException.invalidField(field, "kinh độ phải nằm trong khoảng [-180, 180]");
        }
    }
}
