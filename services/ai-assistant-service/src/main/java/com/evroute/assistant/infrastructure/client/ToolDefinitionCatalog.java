package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.domain.model.LlmToolDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ToolDefinitionCatalog {

    static final String TOOL_RESOLVE_HANOI_LANDMARK = "resolve_hanoi_landmark";
    static final String TOOL_SEARCH_STATIONS = "search_stations";
    static final String TOOL_FIND_NEARBY_STATIONS = "find_nearby_stations";
    static final String TOOL_FIND_STATIONS_NEAR_AMENITY = "find_stations_near_amenity";
    static final String TOOL_GET_STATION_DETAIL = "get_station_detail_and_availability";
    static final String TOOL_ROUTE_POINT_TO_POINT = "route_point_to_point";
    static final String TOOL_FIND_BEST_STATION = "find_best_charging_station";
    static final String TOOL_FIND_STATIONS_ALONG_ROUTE = "find_stations_along_route";
    static final String TOOL_PLAN_EV_TRIP = "plan_ev_battery_trip";
    static final String TOOL_PLAN_TRIP_VIA_STATION = "plan_trip_via_station";
    static final String TOOL_GET_MY_VEHICLES = "get_my_saved_vehicles";

    private ToolDefinitionCatalog() {
    }

    static List<LlmToolDefinition> buildDefinitions(boolean includeAuthenticatedTools) {
        List<LlmToolDefinition> defs = new ArrayList<>();
        defs.add(resolveLandmarkDef());
        defs.add(searchStationsDef());
        defs.add(findNearbyStationsDef());
        defs.add(findStationsNearAmenityDef());
        defs.add(getStationDetailDef());
        defs.add(routePointToPointDef());
        defs.add(findBestStationDef());
        defs.add(findStationsAlongRouteDef());
        defs.add(planEvTripDef());
        defs.add(planTripViaStationDef());
        if (includeAuthenticatedTools) {
            defs.add(getMyVehiclesDef());
        }
        return List.copyOf(defs);
    }

    private static LlmToolDefinition resolveLandmarkDef() {
        return new LlmToolDefinition(
                TOOL_RESOLVE_HANOI_LANDMARK,
                "Tra cứu tọa độ chuẩn WGS84 của địa danh, quận/huyện, sân bay, trung tâm thương mại tại Hà Nội.",
                objectSchema(
                        Map.of("placeName", stringProp("Tên địa danh Hà Nội (vd: Hồ Hoàn Kiếm, Sóc Sơn, Nội Bài, Mỹ Đình)")),
                        List.of("placeName")
                )
        );
    }

    private static LlmToolDefinition searchStationsDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("q", stringProp("Từ khóa tên trạm, đường phố hoặc quận/huyện"));
        props.put("serviceTypes", stringArrayProp(
                "Loại dịch vụ: CAR_CHARGING, MOTORBIKE_CHARGING, BATTERY_SWAP"
        ));
        props.put("currentTypes", stringArrayProp("Dòng điện: AC, DC"));
        props.put("minPowerKw", numberProp("Công suất tối thiểu (kW), ví dụ 60"));
        props.put("openNow", boolProp("Chỉ lọc các trạm đang mở cửa"));
        props.put("size", intProp("Số kết quả tối đa (1..10, mặc định 6)"));

        return new LlmToolDefinition(
                TOOL_SEARCH_STATIONS,
                "Tìm kiếm và lọc trạm sạc/đổi pin theo tên, địa chỉ, loại dịch vụ, công suất tối thiểu, giờ mở cửa.",
                objectSchema(props, List.of())
        );
    }

    private static LlmToolDefinition findNearbyStationsDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("latitude", numberProp("Vĩ độ điểm trung tâm (để trống nếu dùng vị trí người dùng)"));
        props.put("longitude", numberProp("Kinh độ điểm trung tâm (để trống nếu dùng vị trí người dùng)"));
        props.put("radiusMeters", intProp("Bán kính tìm kiếm tính bằng mét (mặc định 5000, tối đa 30000)"));
        props.put("serviceTypes", stringArrayProp("CAR_CHARGING, MOTORBIKE_CHARGING, BATTERY_SWAP"));
        props.put("currentTypes", stringArrayProp("AC, DC"));
        props.put("minPowerKw", numberProp("Công suất tối thiểu (kW)"));
        props.put("openNow", boolProp("Chỉ lấy trạm đang mở cửa"));
        props.put("size", intProp("Số trạm trả về (1..10, mặc định 6)"));

        return new LlmToolDefinition(
                TOOL_FIND_NEARBY_STATIONS,
                "Tìm các trạm sạc/đổi pin gần vị trí hiện tại hoặc một tọa độ cụ thể trong bán kính.",
                objectSchema(props, List.of())
        );
    }

    private static LlmToolDefinition findStationsNearAmenityDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("amenityCategory", stringProp(
                "Loại tiện ích gần trạm sạc: CAFE (quán cafe/cà phê), MALL (TTTM), RESTAURANT (ăn uống/nhà hàng), "
                        + "SUPERMARKET (siêu thị), HOSPITAL (bệnh viện), PARK (công viên), PARKING (bãi đỗ xe), UNIVERSITY (đại học)"
        ));
        props.put("latitude", numberProp("Vĩ độ điểm trung tâm tìm kiếm (để trống nếu dùng vị trí hiện tại)"));
        props.put("longitude", numberProp("Kinh độ điểm trung tâm tìm kiếm (để trống nếu dùng vị trí hiện tại)"));
        props.put("radiusMeters", intProp("Bán kính tìm trạm sạc tính bằng mét (mặc định 4000, tối đa 10000)"));
        props.put("maxWalkMeters", intProp("Khoảng cách đi bộ tối đa từ trạm sạc tới tiện ích (mặc định 350m, tối đa 1000m)"));
        props.put("serviceTypes", stringArrayProp("CAR_CHARGING, MOTORBIKE_CHARGING, BATTERY_SWAP"));
        props.put("currentTypes", stringArrayProp("AC, DC"));
        props.put("minPowerKw", numberProp("Công suất tối thiểu (kW)"));
        props.put("openNow", boolProp("Chỉ lấy trạm đang mở cửa"));
        props.put("limit", intProp("Số trạm trả về tối đa (1..8, mặc định 6)"));

        return new LlmToolDefinition(
                TOOL_FIND_STATIONS_NEAR_AMENITY,
                "Tìm các trạm sạc nằm gần tiện ích thực tế xung quanh như quán cafe, TTTM, nhà hàng, siêu thị, công viên "
                        + "và tô sáng trực tiếp các trạm này trên bản đồ.",
                objectSchema(props, List.of("amenityCategory"))
        );
    }

    private static LlmToolDefinition findStationsAlongRouteDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("originLatitude", numberProp("Vĩ độ điểm xuất phát (để trống nếu dùng tuyến đang mở hoặc vị trí hiện tại)"));
        props.put("originLongitude", numberProp("Kinh độ điểm xuất phát (để trống nếu dùng tuyến đang mở hoặc vị trí hiện tại)"));
        props.put("destinationLatitude", numberProp("Vĩ độ điểm đến (để trống nếu dùng tuyến đang mở)"));
        props.put("destinationLongitude", numberProp("Kinh độ điểm đến (để trống nếu dùng tuyến đang mở)"));
        props.put("vehicleProfile", stringProp("CAR hoặc MOTORCYCLE (mặc định theo tuyến đang mở hoặc CAR)"));
        props.put("routeObjective", stringProp("FASTEST hoặc SHORTEST"));
        props.put("corridorBufferMeters", intProp("Độ rộng hành lang dọc tuyến (mét, mặc định 2500, tối đa 15000)"));
        props.put("maxDetourMeters", intProp("Độ lệch quãng đường tối đa cho phép (mét, tùy chọn)"));
        props.put("serviceTypes", stringArrayProp("CAR_CHARGING, MOTORBIKE_CHARGING, BATTERY_SWAP"));
        props.put("currentTypes", stringArrayProp("AC, DC"));
        props.put("minPowerKw", numberProp("Công suất tối thiểu (kW)"));
        props.put("openNow", boolProp("Chỉ lấy trạm đang mở cửa (mặc định true)"));
        props.put("limit", intProp("Số trạm dọc tuyến trả về (1..10, mặc định 6)"));

        return new LlmToolDefinition(
                TOOL_FIND_STATIONS_ALONG_ROUTE,
                "Tìm các trạm sạc/đổi pin nằm dọc hành lang tuyến đường từ điểm xuất phát tới điểm đến kèm độ lệch quãng đường "
                        + "và thời gian thực tế bằng pgRouting, đồng thời tô sáng danh sách trạm trên bản đồ.",
                objectSchema(props, List.of())
        );
    }

    private static LlmToolDefinition planTripViaStationDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("viaStationIds", stringArrayProp(
                "Danh sách 1..5 UUID của các trạm trung gian muốn ghé theo đúng thứ tự (lấy từ danh sách trạm vừa gợi ý hoặc search_stations)"
        ));
        props.put("viaStationId", stringProp("UUID của 1 trạm trung gian muốn ghé (dùng khi chỉ ghé 1 trạm)"));
        props.put("stationIndex", intProp("Số thứ tự (1, 2, 3...) trong danh sách trạm vừa gợi ý gần nhất nếu người dùng nói 'trạm số 2'"));
        props.put("originLatitude", numberProp("Vĩ độ điểm xuất phát (để trống để lấy tuyến đang mở hoặc vị trí hiện tại)"));
        props.put("originLongitude", numberProp("Kinh độ điểm xuất phát (để trống để lấy tuyến đang mở hoặc vị trí hiện tại)"));
        props.put("originLabel", stringProp("Tên hiển thị điểm xuất phát"));
        props.put("destinationLatitude", numberProp("Vĩ độ điểm đến (để trống để lấy từ tuyến đang mở)"));
        props.put("destinationLongitude", numberProp("Kinh độ điểm đến (để trống để lấy từ tuyến đang mở)"));
        props.put("destinationLabel", stringProp("Tên hiển thị điểm đến"));
        props.put("vehicleProfile", stringProp("CAR hoặc MOTORCYCLE"));
        props.put("routeObjective", stringProp("FASTEST hoặc SHORTEST"));
        props.put("batteryCapacityKwh", numberProp("Dung lượng pin (kWh); để trống để lấy từ tuyến đang mở hoặc mặc định theo dòng xe"));
        props.put("currentSocPercent", numberProp("Phần trăm pin hiện tại (1..100); để trống để lấy từ tuyến đang mở"));
        props.put("minArrivalSocPercent", numberProp("Ngưỡng pin tối thiểu khi tới nơi (mặc định 15)"));
        props.put("targetChargeSocPercent", numberProp("Mức pin mục tiêu sau khi sạc tại trạm (mặc định 80)"));
        props.put("consumptionKwhPer100Km", numberProp("Mức tiêu hao kWh/100km; để trống để lấy từ tuyến đang mở"));
        props.put("maxVehicleChargePowerKw", numberProp("Công suất sạc tối đa xe nhận được (kW)"));

        return new LlmToolDefinition(
                TOOL_PLAN_TRIP_VIA_STATION,
                "Lập hành trình thực tế đi từ điểm xuất phát → qua trạm sạc chỉ định → điểm đích bằng pgRouting, "
                        + "kiểm tra rõ hành trình có KHẢ THI về % pin ở từng chặng hay không và vẽ đầy đủ các chặng lên bản đồ.",
                objectSchema(props, List.of())
        );
    }

    private static LlmToolDefinition getStationDetailDef() {
        return new LlmToolDefinition(
                TOOL_GET_STATION_DETAIL,
                "Lấy thông tin chi tiết một trạm sạc (địa chỉ, giá, cổng sạc, giờ mở cửa) và số cổng trống hiện tại.",
                objectSchema(
                        Map.of("stationId", stringProp("UUID của trạm sạc (để trống nếu hỏi về trạm đang chọn trên bản đồ)")),
                        List.of()
                )
        );
    }

    private static LlmToolDefinition routePointToPointDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("originLatitude", numberProp("Vĩ độ điểm xuất phát (để trống để lấy vị trí hiện tại)"));
        props.put("originLongitude", numberProp("Kinh độ điểm xuất phát (để trống để lấy vị trí hiện tại)"));
        props.put("originLabel", stringProp("Tên hiển thị điểm xuất phát"));
        props.put("destinationLatitude", numberProp("Vĩ độ điểm đến"));
        props.put("destinationLongitude", numberProp("Kinh độ điểm đến"));
        props.put("destinationLabel", stringProp("Tên hiển thị điểm đến"));
        props.put("vehicleProfile", stringProp("CAR hoặc MOTORCYCLE (mặc định CAR)"));
        props.put("objective", stringProp("FASTEST hoặc SHORTEST (mặc định FASTEST)"));

        return new LlmToolDefinition(
                TOOL_ROUTE_POINT_TO_POINT,
                "Tính tuyến đường thực tế trên đồ thị pgRouting giữa điểm xuất phát và điểm đến.",
                objectSchema(props, List.of("destinationLatitude", "destinationLongitude"))
        );
    }

    private static LlmToolDefinition findBestStationDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("originLatitude", numberProp("Vĩ độ điểm xuất phát (để trống để lấy vị trí hiện tại)"));
        props.put("originLongitude", numberProp("Kinh độ điểm xuất phát (để trống để lấy vị trí hiện tại)"));
        props.put("originLabel", stringProp("Tên hiển thị điểm xuất phát"));
        props.put("vehicleProfile", stringProp("CAR hoặc MOTORCYCLE (mặc định CAR)"));
        props.put("routeObjective", stringProp("FASTEST hoặc SHORTEST"));
        props.put("searchRadiusMeters", intProp("Bán kính tìm kiếm tính bằng mét (mặc định 10000)"));
        props.put("priorityPreset", stringProp(
                "BALANCED, NEAREST, FASTEST_ARRIVAL, CHEAPEST, HIGHEST_POWER, MOST_AVAILABLE"
        ));
        props.put("serviceTypes", stringArrayProp("CAR_CHARGING, MOTORBIKE_CHARGING, BATTERY_SWAP"));
        props.put("currentTypes", stringArrayProp("AC, DC"));
        props.put("minPowerKw", numberProp("Công suất tối thiểu (kW)"));
        props.put("openNow", boolProp("Chỉ lấy trạm đang mở cửa (mặc định true)"));
        props.put("requireKnownAvailability", boolProp("Chỉ lấy trạm có thông tin cổng trống"));
        props.put("limit", intProp("Số trạm xếp hạng trả về (1..5, mặc định 5)"));

        return new LlmToolDefinition(
                TOOL_FIND_BEST_STATION,
                "Tìm và xếp hạng Top trạm sạc tối ưu đa tiêu chí bằng pgRouting 1-to-Many (khoảng cách, thời gian, giá, công suất, chỗ trống).",
                objectSchema(props, List.of())
        );
    }

    private static LlmToolDefinition planEvTripDef() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("originLatitude", numberProp("Vĩ độ điểm xuất phát (để trống nếu dùng vị trí hiện tại)"));
        props.put("originLongitude", numberProp("Kinh độ điểm xuất phát (để trống nếu dùng vị trí hiện tại)"));
        props.put("originLabel", stringProp("Tên điểm xuất phát"));
        props.put("destinationLatitude", numberProp("Vĩ độ điểm đến"));
        props.put("destinationLongitude", numberProp("Kinh độ điểm đến"));
        props.put("destinationLabel", stringProp("Tên điểm đến"));
        props.put("vehicleProfile", stringProp("CAR hoặc MOTORCYCLE"));
        props.put("routeObjective", stringProp("FASTEST hoặc SHORTEST"));
        props.put("batteryCapacityKwh", numberProp("Dung lượng pin (kWh), ví dụ VF e34 = 41.9, VF 5 = 37.23, VF 8 = 87.7, Feliz S = 3.5"));
        props.put("currentSocPercent", numberProp("Phần trăm pin hiện tại (1..100)"));
        props.put("minArrivalSocPercent", numberProp("Ngưỡng pin tối thiểu khi tới nơi (mặc định 15)"));
        props.put("targetChargeSocPercent", numberProp("Mức pin mục tiêu sau khi sạc (mặc định 80)"));
        props.put("consumptionKwhPer100Km", numberProp("Mức tiêu hao kWh/100km, ví dụ VF e34 = 15.0, VF 5 = 12.5, Feliz S = 1.9"));
        props.put("maxVehicleChargePowerKw", numberProp("Công suất sạc tối đa xe nhận được (kW)"));
        props.put("priorityPreset", stringProp("BALANCED, NEAREST, FASTEST_ARRIVAL, CHEAPEST, HIGHEST_POWER, MOST_AVAILABLE"));

        return new LlmToolDefinition(
                TOOL_PLAN_EV_TRIP,
                "Lập kế hoạch hành trình xe điện có tính % pin hiện tại, dung lượng pin, tiêu hao và tự động chèn điểm dừng sạc trên tuyến.",
                objectSchema(props, List.of(
                        "destinationLatitude",
                        "destinationLongitude",
                        "batteryCapacityKwh",
                        "currentSocPercent",
                        "consumptionKwhPer100Km"
                ))
        );
    }

    private static LlmToolDefinition getMyVehiclesDef() {
        return new LlmToolDefinition(
                TOOL_GET_MY_VEHICLES,
                "Lấy danh sách xe điện cá nhân đã lưu của người dùng đang đăng nhập để biết dung lượng pin và mức tiêu hao.",
                objectSchema(Map.of(), List.of())
        );
    }

    private static Map<String, Object> objectSchema(Map<String, Object> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        if (!required.isEmpty()) {
            schema.put("required", required);
        }
        return schema;
    }

    private static Map<String, Object> stringProp(String description) {
        return Map.of("type", "string", "description", description);
    }

    private static Map<String, Object> numberProp(String description) {
        return Map.of("type", "number", "description", description);
    }

    private static Map<String, Object> intProp(String description) {
        return Map.of("type", "integer", "description", description);
    }

    private static Map<String, Object> boolProp(String description) {
        return Map.of("type", "boolean", "description", description);
    }

    private static Map<String, Object> stringArrayProp(String description) {
        return Map.of(
                "type", "array",
                "items", Map.of("type", "string"),
                "description", description
        );
    }
}

