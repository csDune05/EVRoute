package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record StationWriteSpec(
        String name,
        String address,
        GeoPoint location,
        Integer administrativeAreaId,
        UUID dataSourceId,
        String timezone,
        String phoneNumber,
        String imageUrl,
        StationStatus status,
        Boolean bookable,
        Instant lastVerifiedAt,
        String note,
        List<DailyOpeningHours> openingHours,
        List<StationServiceWriteSpec> services
) {

    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 255;
    private static final int MIN_ADDRESS_LENGTH = 5;
    private static final int MAX_ADDRESS_LENGTH = 500;
    private static final int MAX_TIMEZONE_LENGTH = 50;
    private static final int MAX_PHONE_LENGTH = 30;
    private static final int MAX_NOTE_LENGTH = 1000;

    public StationWriteSpec {
        name = normalizeOptional(name);
        address = normalizeOptional(address);
        timezone = normalizeOptional(timezone);
        if (timezone == null) {
            timezone = GeoConstants.DEFAULT_TIMEZONE;
        }
        phoneNumber = normalizeOptional(phoneNumber);
        imageUrl = normalizeOptional(imageUrl);
        note = normalizeOptional(note);
        openingHours = openingHours == null ? List.of() : List.copyOf(openingHours);
        services = services == null ? List.of() : List.copyOf(services);

        List<FieldViolation> violations = new ArrayList<>();

        validateCoreFields(name, address, location, administrativeAreaId, timezone, phoneNumber, status, note,
                violations);
        validateOpeningHours(openingHours, violations);
        if (services.isEmpty()) {
            violations.add(new FieldViolation("services", "phải có ít nhất một dịch vụ"));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }

        validateUniqueOperatorServicePairs(services);
    }

    private static void validateCoreFields(
            String name,
            String address,
            GeoPoint location,
            Integer administrativeAreaId,
            String timezone,
            String phoneNumber,
            StationStatus status,
            String note,
            List<FieldViolation> violations
    ) {
        if (name == null || name.length() < MIN_NAME_LENGTH || name.length() > MAX_NAME_LENGTH) {
            violations.add(new FieldViolation("name", "phải có độ dài từ 2 đến 255 ký tự"));
        }
        if (address == null || address.length() < MIN_ADDRESS_LENGTH || address.length() > MAX_ADDRESS_LENGTH) {
            violations.add(new FieldViolation("address", "phải có độ dài từ 5 đến 500 ký tự"));
        }
        if (status == null) {
            violations.add(new FieldViolation("status", "không được để trống"));
        } else if (status == StationStatus.ACTIVE && location == null) {
            violations.add(new FieldViolation(
                    "location",
                    "trạm ở trạng thái ACTIVE bắt buộc phải có tọa độ hợp lệ"
            ));
        }

        if (administrativeAreaId != null && administrativeAreaId < 1) {
            violations.add(new FieldViolation("administrativeAreaId", "phải lớn hơn hoặc bằng 1"));
        }
        if (timezone.length() > MAX_TIMEZONE_LENGTH || !isValidTimezone(timezone)) {
            violations.add(new FieldViolation("timezone", "múi giờ IANA không hợp lệ"));
        }
        if (phoneNumber != null && phoneNumber.length() > MAX_PHONE_LENGTH) {
            violations.add(new FieldViolation("phoneNumber", "không được vượt quá 30 ký tự"));
        }
        if (note != null && note.length() > MAX_NOTE_LENGTH) {
            violations.add(new FieldViolation("note", "không được vượt quá 1000 ký tự"));
        }
    }

    private static void validateOpeningHours(
            List<DailyOpeningHours> openingHours,
            List<FieldViolation> violations
    ) {
        Set<DayOfWeekCode> seenDays = new HashSet<>();
        for (DailyOpeningHours daily : openingHours) {
            if (daily == null) {
                violations.add(new FieldViolation("openingHours", "phần tử lịch hoạt động không được null"));
                continue;
            }

            if (!seenDays.add(daily.dayOfWeek())) {
                violations.add(new FieldViolation(
                        "openingHours",
                        "trùng ngày hoạt động " + daily.dayOfWeek()
                ));
            }

            Set<Integer> seenPeriods = new HashSet<>();
            for (OpeningPeriod period : daily.periods()) {
                if (!seenPeriods.add(period.periodNumber())) {
                    violations.add(new FieldViolation(
                            "openingHours",
                            "trùng periodNumber " + period.periodNumber() + " trong ngày " + daily.dayOfWeek()
                    ));
                }
            }
        }
    }

    private static void validateUniqueOperatorServicePairs(List<StationServiceWriteSpec> services) {
        Set<OperatorServiceKey> seen = new HashSet<>();
        for (StationServiceWriteSpec service : services) {
            OperatorServiceKey key = new OperatorServiceKey(service.operatorId(), service.serviceType());
            if (!seen.add(key)) {
                throw new DomainException(
                        ChargingErrorCode.RESOURCE_CONFLICT,
                        "Trạm không được chứa hai dịch vụ trùng nhà vận hành và loại dịch vụ."
                );
            }
        }
    }

    private static boolean isValidTimezone(String timezone) {
        try {
            ZoneId.of(timezone);
            return true;
        } catch (DateTimeException ex) {
            return false;
        }
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record OperatorServiceKey(UUID operatorId, StationServiceType serviceType) {
    }
}
