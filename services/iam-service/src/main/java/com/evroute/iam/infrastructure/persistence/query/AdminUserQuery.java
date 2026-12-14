package com.evroute.iam.infrastructure.persistence.query;

import com.evroute.iam.common.model.PageMetadata;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AdminUserSearchCriteria;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AdminUserQuery {

    private static final String BASE_COUNT_SQL = "SELECT COUNT(*) FROM users u";
    private static final String BASE_SELECT_SQL = """
            SELECT
                u.id,
                u.email,
                u.password_hash,
                u.full_name,
                u.phone_number,
                u.role,
                u.status,
                u.last_login_at,
                u.created_at,
                u.updated_at
            FROM users u
            """;
    private static final String ORDER_AND_PAGE_SQL = " ORDER BY u.created_at DESC, u.id ASC LIMIT :limit OFFSET :offset";

    private static final RowMapper<UserAccount> USER_ROW_MAPPER = AdminUserQuery::mapUserRow;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public PageResult<UserAccount> search(AdminUserSearchCriteria criteria) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String whereClause = buildWhereClause(criteria, params);

        Long totalCount = jdbcTemplate.queryForObject(BASE_COUNT_SQL + whereClause, params, Long.class);
        long totalElements = totalCount != null ? totalCount : 0L;
        PageMetadata metadata = PageMetadata.of(criteria.page(), criteria.size(), totalElements);

        if (totalElements == 0L || criteria.offset() >= totalElements) {
            return new PageResult<>(List.of(), metadata);
        }

        params.addValue("limit", criteria.size());
        params.addValue("offset", criteria.offset());

        List<UserAccount> items = jdbcTemplate.query(
                BASE_SELECT_SQL + whereClause + ORDER_AND_PAGE_SQL,
                params,
                USER_ROW_MAPPER
        );

        return new PageResult<>(items, metadata);
    }

    private static String buildWhereClause(AdminUserSearchCriteria criteria, MapSqlParameterSource params) {
        List<String> predicates = new ArrayList<>();

        if (criteria.keyword() != null) {
            String escaped = escapeLikePattern(criteria.keyword().toLowerCase(Locale.ROOT));
            params.addValue("keywordPattern", "%" + escaped + "%");
            predicates.add("(LOWER(u.email) LIKE :keywordPattern ESCAPE '\\' OR LOWER(u.full_name) LIKE :keywordPattern ESCAPE '\\')");
        }

        if (criteria.role() != null) {
            params.addValue("role", criteria.role().name());
            predicates.add("u.role = :role");
        }

        if (criteria.status() != null) {
            params.addValue("status", criteria.status().name());
            predicates.add("u.status = :status");
        }

        if (predicates.isEmpty()) {
            return "";
        }

        return " WHERE " + String.join(" AND ", predicates);
    }

    private static String escapeLikePattern(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static UserAccount mapUserRow(ResultSet rs, int rowNum) throws SQLException {
        return new UserAccount(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("full_name"),
                rs.getString("phone_number"),
                UserRole.valueOf(rs.getString("role")),
                UserStatus.valueOf(rs.getString("status")),
                toInstant(rs.getTimestamp("last_login_at")),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp != null ? timestamp.toInstant() : null;
    }
}
