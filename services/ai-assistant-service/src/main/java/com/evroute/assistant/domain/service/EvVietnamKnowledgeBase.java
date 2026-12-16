package com.evroute.assistant.domain.service;

public class EvVietnamKnowledgeBase {

    private static final String KNOWLEDGE_SNIPPET = """
            Tham chiếu nhanh thông số xe điện phổ biến tại Việt Nam (chỉ dùng khi người dùng nêu tên xe mà không nhập thông số pin):
            - Ô tô điện (vehicleProfile = CAR):
              * VinFast VF 3: 18.64 kWh, ~9.0 kWh/100km, sạc tối đa ~30 kW (CCS2)
              * VinFast VF 5 Plus: 37.23 kWh, ~12.5 kWh/100km, sạc tối đa ~60 kW (CCS2)
              * VinFast VF e34: 41.9 kWh, ~15.0 kWh/100km, sạc tối đa ~60 kW (CCS2)
              * VinFast VF 6: 59.6 kWh, ~15.5 kWh/100km, sạc tối đa ~100 kW (CCS2)
              * VinFast VF 7: 75.3 kWh, ~17.5 kWh/100km, sạc tối đa ~120 kW (CCS2)
              * VinFast VF 8: 87.7 kWh, ~19.5 kWh/100km, sạc tối đa ~150 kW (CCS2)
              * VinFast VF 9: 123.0 kWh, ~23.5 kWh/100km, sạc tối đa ~160 kW (CCS2)
              * BYD Dolphin: 44.9 kWh, ~13.0 kWh/100km, sạc tối đa 60 kW (CCS2)
              * BYD Atto 3: 60.48 kWh, ~15.5 kWh/100km, sạc tối đa 88 kW (CCS2)
              * Hyundai Ioniq 5: 72.6 kWh, ~16.5 kWh/100km, sạc tối đa 220 kW (CCS2)
              * Wuling Mini EV: 13.4 kWh, ~8.5 kWh/100km, sạc AC 2.2 kW
            - Xe máy điện (vehicleProfile = MOTORCYCLE):
              * VinFast Feliz S / Klara S (2022) / Evo200 / Vento S / Theon S: 3.5 kWh LFP, ~1.8–2.1 kWh/100km, sạc ~1.0 kW
              * Dat Bike Quantum: 7.0 kWh, ~2.6 kWh/100km, sạc ~1.8 kW
              * Selex Camel / Yadea: ~2.0–3.0 kWh, ~1.9 kWh/100km (hỗ trợ trạm đổi pin BATTERY_SWAP với Selex)
            Chuẩn cổng sạc phổ biến tại Hà Nội: CCS2 (sạc nhanh DC ô tô), Type 2 (AC ô tô), ổ cắm/trụ sạc xe máy điện và tủ đổi pin (BATTERY_SWAP).
            """;

    public String summaryForPrompt() {
        return KNOWLEDGE_SNIPPET;
    }
}

