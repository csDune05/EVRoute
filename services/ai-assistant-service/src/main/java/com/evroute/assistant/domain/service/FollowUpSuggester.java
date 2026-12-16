package com.evroute.assistant.domain.service;

import com.evroute.assistant.domain.model.ToolTrace;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FollowUpSuggester {

    public List<String> suggest(List<ToolTrace> toolTraces) {
        Set<String> suggestions = new LinkedHashSet<>();

        for (ToolTrace trace : toolTraces) {
            if (!trace.succeeded()) {
                continue;
            }
            switch (trace.toolName()) {
                case "find_best_charging_station" -> {
                    suggestions.add("Ưu tiên trạm có giá sạc rẻ nhất");
                    suggestions.add("Chỉ lọc trạm sạc nhanh DC từ 60 kW trở lên");
                    suggestions.add("Xem chi tiết trạm xếp hạng #1");
                }
                case "plan_ev_battery_trip" -> {
                    suggestions.add("Đổi sang tuyến đến nhanh nhất");
                    suggestions.add("Thử lại với mức pin hiện tại 20%");
                    suggestions.add("Xem chi tiết trạm dừng sạc đầu tiên");
                }
                case "route_point_to_point" -> {
                    suggestions.add("Tìm trạm sạc tối ưu gần điểm đến");
                    suggestions.add("Tính lại tuyến đường cho xe máy điện");
                }
                case "search_stations", "find_nearby_stations" -> {
                    suggestions.add("Tìm trạm tối ưu nhất theo thời gian di chuyển");
                    suggestions.add("Chỉ lọc các trạm đang mở cửa");
                }
                case "get_station_detail_and_availability" -> {
                    suggestions.add("Chỉ đường tới trạm này từ vị trí của tôi");
                    suggestions.add("Tìm trạm sạc khác gần khu vực này");
                }
                default -> {
                    // no specific follow-up
                }
            }
        }

        if (suggestions.isEmpty()) {
            suggestions.add("Tìm trạm sạc nhanh ô tô gần tôi đang mở cửa");
            suggestions.add("Lập hành trình từ Hoàn Kiếm đi Sóc Sơn bằng VF e34 còn 20% pin");
        }

        return suggestions.stream().limit(3).toList();
    }
}

