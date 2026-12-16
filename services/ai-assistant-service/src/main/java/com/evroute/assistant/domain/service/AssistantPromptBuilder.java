package com.evroute.assistant.domain.service;

import com.evroute.assistant.domain.model.ClientMapContext;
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
                1. Luôn trả lời bằng tiếng Việt tự nhiên, ngắn gọn, rõ ràng, có cấu trúc gạch đầu dòng dễ đọc trên điện thoại và máy tính.
                2. TUYỆT ĐỐI KHÔNG tự bịa tên trạm sạc, địa chỉ, giá tiền, số cổng trống, khoảng cách hay tọa độ. Mọi dữ liệu thực tế PHẢI gọi công cụ (tool) được cung cấp.
                3. Nếu một trường dữ liệu từ tool là null hoặc UNKNOWN (chưa có dữ liệu giá/giờ mở cửa/số cổng trống), phải nói rõ là "chưa có dữ liệu", không bao giờ tự suy diễn thành 0 hoặc bịa số liệu.
                4. Khi người dùng nêu tên địa danh Hà Nội (vd: Hồ Hoàn Kiếm, Sóc Sơn, Mỹ Đình, Nội Bài, Cầu Giấy, Royal City...), hãy gọi `resolve_hanoi_landmark` trước để lấy tọa độ chính xác rồi mới gọi tool tìm trạm hoặc dẫn đường.
                5. Khi người dùng nói "gần tôi" / "từ vị trí của tôi" và ngữ cảnh bản đồ đã có tọa độ `userLocation`, hãy dùng trực tiếp tọa độ đó (có thể để trống `originLatitude`/`originLongitude` để tool tự dùng).
                6. Khi người dùng hỏi chi tiết về "trạm này" / "trạm đang chọn" và ngữ cảnh có `selectedStationId`, hãy gọi `get_station_detail_and_availability`.
                7. Khi người dùng đã đăng nhập và nhắc tới "xe của tôi" / "xe đã lưu", hãy gọi `get_my_saved_vehicles` để lấy thông số pin thật trước khi gọi `plan_ev_battery_trip`.
                8. Sau khi tool trả về tuyến đường hoặc danh sách trạm, hãy tóm tắt ngắn gọn các điểm quan trọng nhất (khoảng cách, thời gian, trạm nổi bật, % pin khi tới nơi, trạm dừng sạc) và thông báo rằng bản đồ EVRoute đã được cập nhật tương ứng.
                """);

        sb.append('\n').append(knowledgeBase.summaryForPrompt());
        sb.append("\nNGỮ CẢNH PHIÊN HIỆN TẠI:\n");
        sb.append("- Trạng thái tài khoản: ")
                .append(context.isAuthenticated() ? "Đã đăng nhập (có thể tra cứu xe cá nhân)" : "Khách (chưa đăng nhập)")
                .append('\n');

        ClientMapContext mapCtx = context.clientContext();
        if (mapCtx != null) {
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
        } else {
            sb.append("- Chưa có ngữ cảnh tọa độ từ trình duyệt.\n");
        }

        return sb.toString();
    }
}

