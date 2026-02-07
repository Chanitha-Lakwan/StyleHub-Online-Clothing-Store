package org.example.stylehub.usage;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class UsageService {

    private static final Logger LOG = LoggerFactory.getLogger(UsageService.class);
    private static final String USAGE_TABLE = "`usage`";
    private static final String USERS_TABLE = "`users`";

    private final JdbcTemplate jdbcTemplate;
    private boolean usageTableHasUserId;

    public UsageService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    void detectUsageTableColumns() {
        try {
            String columnCheckSql = """
                    SELECT COUNT(*)
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                    AND TABLE_NAME = 'usage'
                    AND COLUMN_NAME = 'user_id'
                    """;
            Integer count = jdbcTemplate.queryForObject(columnCheckSql, Integer.class);
            usageTableHasUserId = count != null && count > 0;
        } catch (Exception ignored) {
            usageTableHasUserId = false;
        }
    }

    public List<Map<String, Object>> fetchUsageRows() {
        try {
            if (usageTableHasUserId) {
                String sql = """
                        SELECT u.full_name AS userFullName,
                               u.email AS userEmail,
                               u.phone_number AS userPhoneNumber,
                               usage_entry.*
                        FROM %s usage_entry
                        LEFT JOIN %s u ON usage_entry.user_id = u.id
                        ORDER BY usage_entry.id DESC
                        """.formatted(USAGE_TABLE, USERS_TABLE);
                return jdbcTemplate.queryForList(sql);
            }
            String fallbackSql = "SELECT * FROM " + USAGE_TABLE + " ORDER BY id DESC";
            return jdbcTemplate.queryForList(fallbackSql);
        } catch (DataAccessException ex) {
            LOG.warn("Unable to fetch usage rows. Table might be missing or inaccessible.", ex);
            return Collections.emptyList();
        }
    }
}


