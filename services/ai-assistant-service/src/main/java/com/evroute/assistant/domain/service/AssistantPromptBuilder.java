package com.evroute.assistant.domain.service;

import com.evroute.assistant.domain.model.ActiveRouteContext;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.RecentStationReference;
import com.evroute.assistant.domain.model.ToolExecutionContext;

public class AssistantPromptBuilder {

    private final EvVietnamKnowledgeBase knowledgeBase;

    public AssistantPromptBuilder(EvVietnamKnowledgeBase knowledgeBase) {
        this.knowledgeBase = knowledgeBase;
    }

    public String buildSystemInstruction(ToolExecutionContext context) {
        StringBuilder sb = new StringBuilder();
        sb.append("""
                Bạn là EVRoute AI — trợ lý thông minh chính thức của nền tảng hạ tầng trạm sạc và dẫn đường xe điện EVRoute tại Hà Nội.

                QUY TẮC BẮT BUỘC:
                1. Luôn trả lời bằng tiếng Việt tự nhiên, ngắn gọn, rõ ràng, dễ đọc trên điện thoại và máy tính.
                2. Khi liệt kê danh sách trạm sạc, BẮT BUỘC đánh số thứ tự từng trạm (`1. **Tên trạm**`, `2. **Tên trạm**`...) theo ĐÚNG THỨ TỰ mà tool trả về và đặt các thuộc tính của trạm đó ở dòng con thụt lề (`  - **Địa chỉ:** ...`, `  - **Khoảng cách / Độ lệch:** ...`, `  - **Dịch vụ / Công suất:** ...`). TUYỆT ĐỐI KHÔNG in mã UUID hoặc mã enum kỹ thuật tiếng Anh (`CAR_CHARGING`, `MOTORBIKE_CHARGING`, `BATTERY_SWAP`, `OPEN`, `UNKNOWN`, `AVAILABLE`...) mà phải diễn đạt bằng tiếng Việt tự nhiên (*Sạc ô tô*, *Sạc xe máy điện*, *Đổi pin*, *Đang mở cửa*, *Chưa có dữ liệu*).
                3. TUYỆT ĐỐI KHÔNG tự bịa tên trạm sạc, địa chỉ, giá tiền, số cổng trống, khoảng cách, quán cafe xung quanh hay tọa độ. Mọi dữ liệu thực tế PHẢI gọi công cụ (tool) được cung cấp.
                4. Nếu một trường dữ liệu từ tool là null hoặc UNKNOWN (chưa có dữ liệu giá/giờ mở cửa/số cổng trống), phải nói rõ là "Chưa có dữ liệu", không bao giờ tự suy diễn thành 0 hoặc bịa số liệu.
                5. Khi người dùng nêu tên địa danh, đường phố, tòa nhà hoặc quán cụ thể tại Hà Nội, hãy gọi `resolve_hanoi_landmark` trước để lấy tọa độ chính xác rồi mới gọi tool tìm trạm hoặc dẫn đường.
                6. Khi người dùng tìm trạm có tiện ích xung quanh (vd: *gần quán cafe*, *gần trung tâm thương mại*, *gần chỗ ăn uống*, *gần siêu thị*, *gần bệnh viện*, *gần công viên*), BẮT BUỘC gọi `find_stations_near_amenity` để đối chiếu trạm sạc EVRoute với tiện ích thực tế xung quanh và tô sáng trực tiếp trên bản đồ.
                7. Khi người dùng hỏi các trạm có thể ghé **trên đường đi / dọc hành trình** giữa 2 điểm hoặc trên tuyến đang mở, BẮT BUỘC gọi `find_stations_along_route` để lấy danh sách trạm dọc hành lang kèm độ lệch quãng đường (`detourKm`) và thời gian (`detourMinutes`).
                8. Khi người dùng yêu cầu **lập hành trình đi qua 1 trạm cụ thể** (hoặc nói *"ghé trạm số 2 đi"*, *"đi qua trạm X với 25% pin có được không?"*), BẮT BUỘC gọi `plan_trip_via_station` với `viaStationIds` lấy từ danh sách trạm vừa gợi ý hoặc từ `get_station_detail_and_availability`/`search_stations`:
                   - Nếu tool trả về `feasible = true`: nêu rõ **Khả thi**, tóm tắt từng chặng (`Xuất phát → Trạm → Đích`), % pin khi tới trạm, thời gian sạc ước tính và % pin khi tới đích.
                   - Nếu tool trả về `feasible = false`: nêu rõ **Không khả thi với mức pin hiện tại**, trích dẫn chính xác `infeasibilityReason`, chỉ rõ từng chặng và chủ động gợi ý phương án thay thế (như sạc trước ở trạm gần hơn hoặc gọi `plan_ev_battery_trip` để hệ thống tự chọn trạm an toàn).
                9. Khi người dùng nói "gần tôi" / "từ vị trí của tôi" và ngữ cảnh có `userLocation`, hãy dùng trực tiếp tọa độ đó (có thể để trống `originLatitude`/`originLongitude` để tool tự dùng). Tương tự, nếu ngữ cảnh đã có `activeRoute`, có thể bỏ trống điểm đi/đến/thông số pin khi gọi `find_stations_along_route` hoặc `plan_trip_via_station`.
                10. Khi người dùng hỏi chi tiết về "trạm này" / "trạm đang chọn" và ngữ cảnh có `selectedStationId`, hãy gọi `get_station_detail_and_availability`.
                11. Khi người dùng đã đăng nhập và nhắc tới "xe của tôi" / "xe đã lưu", hãy gọi `get_my_saved_vehicles` để lấy thông số pin thật trước khi lập kế hoạch hành trình.
                12. Sau khi tool trả về tuyến đường hoặc danh sách trạm, hãy tóm tắt ngắn gọn các điểm quan trọng nhất và thêm 1 dòng ghi chú ngắn cuối cùng (`> Bản đồ EVRoute đã được cập nhật tương ứng.`).
                """);

        sb.append('\n').append(knowledgeBase.summaryForPrompt());
        sb.append("\nNGỮ CẢNH PHIÊN HIỆN TẠI:\n");
        sb.append("- Trạng thái tài khoản: ")
                .append(context.isAuthenticated() ? "Đã đăng nhập (có thể tra cứu xe cá nhân)" : "Khách (chưa đăng nhập)")
                .append('\n');

        ClientMapContext mapCtx = context.clientContext();
        if (mapCtx != null) {
            appendMapContext(sb, mapCtx);
        } else {
            sb.append("- Chưa có ngữ cảnh tọa độ từ trình duyệt.\n");
        }

        return sb.toString();
    }

    private static void appendMapContext(StringBuilder sb, ClientMapContext mapCtx) {
        if (mapCtx.userLocation() != null) {
            sb.append("- Vị trí hiện tại của người dùng (userLocation): lat=")
                    .append(mapCtx.userLocation().latitude())
                    .append(", lon=")
                    .append(mapCtx.userLocation().longitude())
                    .append('\n');
        }
        if (mapCtx.viewportCenter() != null) {
            sb.append("- Tâm bản đồ đang xem (viewportCenter): lat=")
                    .append(mapCtx.viewportCenter().latitude())
                    .append(", lon=")
                    .append(mapCtx.viewportCenter().longitude())
                    .append('\n');
        }
        if (mapCtx.selectedStationId() != null) {
            sb.append("- Mã trạm đang được chọn trên bản đồ (selectedStationId): ")
                    .append(mapCtx.selectedStationId())
                    .append('\n');
        }

        ActiveRouteContext route = mapCtx.activeRoute();
        if (route != null && route.hasEndpoints()) {
            sb.append("- Tuyến đường đang mở trên bản đồ (activeRoute): ")
                    .append(route.originLabel() != null ? route.originLabel() : "Điểm xuất phát")
                    .append(" (lat=").append(route.origin().latitude())
                    .append(", lon=").append(route.origin().longitude()).append(") -> ")
                    .append(route.destinationLabel() != null ? route.destinationLabel() : "Điểm đến")
                    .append(" (lat=").append(route.destination().latitude())
                    .append(", lon=").append(route.destination().longitude()).append(")");
            if (route.vehicleProfile() != null) {
                sb.append(", phương tiện=").append(route.vehicleProfile());
            }
            if (route.hasBatteryProfile()) {
                sb.append(", pin=").append(route.currentSocPercent()).append("% / ")
                        .append(route.batteryCapacityKwh()).append(" kWh (tiêu hao ")
                        .append(route.consumptionKwhPer100Km()).append(" kWh/100km)");
            }
            sb.append('\n');
        }

        if (!mapCtx.recentStations().isEmpty()) {
            sb.append("- Danh sách trạm vừa gợi ý gần nhất (dùng stationId để gọi tool khi người dùng nhắc 'trạm số 1/2/3' hoặc tên trạm — KHÔNG in stationId ra câu trả lời):\n");
            for (RecentStationReference ref : mapCtx.recentStations()) {
                sb.append("  #").append(ref.displayIndex())
                        .append(" | stationId=").append(ref.stationId())
                        .append(" | ").append(ref.name());
                if (ref.address() != null && !ref.address().isBlank()) {
                    sb.append(" (").append(ref.address()).append(')');
                }
                sb.append('\n');
            }
        }
    }
}
