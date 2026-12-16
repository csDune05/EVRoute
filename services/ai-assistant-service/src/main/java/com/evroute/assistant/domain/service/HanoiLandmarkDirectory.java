package com.evroute.assistant.domain.service;

import com.evroute.assistant.common.model.GeoPoint;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public class HanoiLandmarkDirectory {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    public record Landmark(String name, String district, GeoPoint location, List<String> aliases) {
    }

    private static final List<Landmark> LANDMARKS = List.of(
            landmark("Hồ Hoàn Kiếm", "Hoàn Kiếm", 21.028511, 105.854165, "ho guom", "hoan kiem", "bo ho"),
            landmark("Quận Ba Đình", "Ba Đình", 21.035800, 105.826000, "ba dinh", "lang bac", "quang truong ba dinh"),
            landmark("Quận Đống Đa", "Đống Đa", 21.018100, 105.827000, "dong da", "thai ha", "chua boc", "o cho dua"),
            landmark("Quận Hai Bà Trưng", "Hai Bà Trưng", 21.005800, 105.857600, "hai ba trung", "bach mai", "pho hue"),
            landmark("Quận Cầu Giấy", "Cầu Giấy", 21.033333, 105.794444, "cau giay", "dich vong", "tran thai tong", "xuan thuy"),
            landmark("Quận Thanh Xuân", "Thanh Xuân", 20.993800, 105.809900, "thanh xuan", "nga tu so", "nguyen trai"),
            landmark("Quận Tây Hồ", "Tây Hồ", 21.068000, 105.822000, "tay ho", "ho tay", "lac long quan", "vo chi cong"),
            landmark("Quận Hoàng Mai", "Hoàng Mai", 20.975600, 105.853100, "hoang mai", "linh dam", "giai phong"),
            landmark("Quận Long Biên", "Long Biên", 21.036500, 105.895000, "long bien", "aeon mall long bien", "co linh"),
            landmark("Quận Hà Đông", "Hà Đông", 20.971800, 105.778800, "ha dong", "van quan", "aeon mall ha dong"),
            landmark("Quận Nam Từ Liêm", "Nam Từ Liêm", 21.016900, 105.764700, "nam tu liem", "my dinh", "svdd my dinh", "me tri"),
            landmark("Quận Bắc Từ Liêm", "Bắc Từ Liêm", 21.069400, 105.758600, "bac tu liem", "co nhue", "pham van dong"),
            landmark("Huyện Sóc Sơn", "Sóc Sơn", 21.257200, 105.848900, "soc son", "den giong"),
            landmark("Sân bay Nội Bài", "Sóc Sơn", 21.218715, 105.804171, "noi bai", "san bay noi bai", "san bay ha noi"),
            landmark("Huyện Đông Anh", "Đông Anh", 21.137600, 105.846600, "dong anh", "cau nhat tan"),
            landmark("Huyện Gia Lâm", "Gia Lâm", 21.023500, 105.941000, "gia lam", "trau quy", "vinhomes ocean park", "ocean park"),
            landmark("Huyện Thanh Trì", "Thanh Trì", 20.941100, 105.848500, "thanh tri", "van dien"),
            landmark("Huyện Hoài Đức", "Hoài Đức", 21.025800, 105.714500, "hoai duc", "an khanh"),
            landmark("Huyện Đan Phượng", "Đan Phượng", 21.088200, 105.672500, "dan phuong"),
            landmark("Thị xã Sơn Tây", "Sơn Tây", 21.139100, 105.505600, "son tay"),
            landmark("Huyện Thạch Thất / Hòa Lạc", "Thạch Thất", 21.013500, 105.526200, "hoa lac", "thach that", "fpt hoa lac", "khu cong nghe cao hoa lac"),
            landmark("Sân vận động Mỹ Đình", "Nam Từ Liêm", 21.020545, 105.763950, "san van dong my dinh", "my dinh stadium"),
            landmark("Bến xe Mỹ Đình", "Nam Từ Liêm", 21.028580, 105.778220, "ben xe my dinh"),
            landmark("Bến xe Giáp Bát", "Hoàng Mai", 20.980400, 105.841400, "ben xe giap bat", "giap bat"),
            landmark("Bến xe Nước Ngầm", "Hoàng Mai", 20.964700, 105.841600, "ben xe nuoc ngam", "nuoc ngam"),
            landmark("Ga Hà Nội", "Hoàn Kiếm", 21.024300, 105.841200, "ga ha noi"),
            landmark("Vincom Royal City", "Thanh Xuân", 21.003100, 105.815500, "royal city", "vincom royal city"),
            landmark("Vinhomes Times City", "Hai Bà Trưng", 20.995300, 105.868500, "times city", "vincom times city"),
            landmark("Vinhomes Smart City", "Nam Từ Liêm", 21.005200, 105.741800, "smart city", "vinhomes smart city"),
            landmark("Keangnam Landmark 72", "Nam Từ Liêm", 21.016800, 105.784000, "keangnam", "landmark 72"),
            landmark("Lotte Center Liễu Giai", "Ba Đình", 21.031900, 105.812600, "lotte lieu giai", "lotte center"),
            landmark("Lotte Mall Tây Hồ", "Tây Hồ", 21.076200, 105.813000, "lotte mall tay ho", "lotte tay ho"),
            landmark("Đại học Bách khoa Hà Nội", "Hai Bà Trưng", 21.005000, 105.843100, "bach khoa", "hust", "dai hoc bach khoa"),
            landmark("Đại học Quốc gia Hà Nội", "Cầu Giấy", 21.037800, 105.782500, "dhqg", "dai hoc quoc gia", "vnu"),
            landmark("Khu đô thị Ecopark", "Gia Lâm", 20.958500, 105.932500, "ecopark"),
            landmark("Công viên Cầu Giấy", "Cầu Giấy", 21.027300, 105.790700, "cong vien cau giay")
    );

    public Optional<Landmark> findBestMatch(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        String normalizedQuery = normalize(query);

        for (Landmark item : LANDMARKS) {
            if (normalize(item.name()).equals(normalizedQuery)) {
                return Optional.of(item);
            }
            for (String alias : item.aliases()) {
                if (alias.equals(normalizedQuery)) {
                    return Optional.of(item);
                }
            }
        }

        Landmark bestCandidate = null;
        int bestScore = 0;
        for (Landmark item : LANDMARKS) {
            int score = scoreMatch(normalizedQuery, item);
            if (score > bestScore) {
                bestScore = score;
                bestCandidate = item;
            }
        }

        return bestScore >= 2 ? Optional.ofNullable(bestCandidate) : Optional.empty();
    }

    public List<Landmark> searchMatches(String query, int limit) {
        if (query == null || query.isBlank() || limit <= 0) {
            return List.of();
        }
        String normalizedQuery = normalize(query);

        return LANDMARKS.stream()
                .filter(item -> scoreMatch(normalizedQuery, item) >= 2)
                .sorted((a, b) -> Integer.compare(
                        scoreMatch(normalizedQuery, b),
                        scoreMatch(normalizedQuery, a)
                ))
                .limit(limit)
                .toList();
    }

    private static int scoreMatch(String normalizedQuery, Landmark item) {
        String normalizedName = normalize(item.name());
        if (normalizedName.equals(normalizedQuery)) {
            return 100;
        }
        if (normalizedName.contains(normalizedQuery) || normalizedQuery.contains(normalizedName)) {
            return 60;
        }
        int best = 0;
        for (String alias : item.aliases()) {
            if (alias.equals(normalizedQuery)) {
                return 90;
            }
            if (normalizedQuery.contains(alias)) {
                best = Math.max(best, 40 + alias.length());
            } else if (alias.contains(normalizedQuery) && normalizedQuery.length() >= 3) {
                best = Math.max(best, 25 + normalizedQuery.length());
            }
        }
        return best;
    }

    static String normalize(String raw) {
        String decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD);
        String stripped = COMBINING_MARKS.matcher(decomposed)
                .replaceAll("")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return stripped;
    }

    private static Landmark landmark(
            String name,
            String district,
            double latitude,
            double longitude,
            String... aliases
    ) {
        return new Landmark(name, district, new GeoPoint(latitude, longitude), List.of(aliases));
    }
}
