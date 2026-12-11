package com.vtesdecks.jpa.repositories;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PatreonReminderCandidatesTest {
    @Test
    void selectsOnlyExpiredPatreonLinksForUsersWithoutTheSupporterRole() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        try {
            jdbc.execute("CREATE TABLE user_notification (id INT PRIMARY KEY, `user` INT,"
                    + " type VARCHAR(20), link VARCHAR(255), creation_date TIMESTAMP)");
            jdbc.execute("CREATE TABLE role (id INT PRIMARY KEY, name VARCHAR(250))");
            jdbc.execute("CREATE TABLE user_role (user_id INT, role_id INT)");
            jdbc.update("INSERT INTO role VALUES (1, 'supporter'), (2, 'admin')");
            jdbc.update("INSERT INTO user_role VALUES (102, 1), (102, 2), (103, 2)");
            jdbc.update("""
                    INSERT INTO user_notification VALUES
                      (1, 101, 'LINK', 'https://www.patreon.com/bePatron', '2026-01-01 00:00:00'),
                      (2, 102, 'LINK', 'https://www.patreon.com/bePatron', '2026-01-01 00:00:00'),
                      (3, 103, 'LINK', 'https://www.patreon.com/bePatron', '2026-01-01 00:00:00'),
                      (4, 101, 'LINK', 'https://www.patreon.com/bePatron', '2026-06-11 00:00:00'),
                      (5, 101, 'LINK', 'https://vtesdecks.com/', '2026-01-01 00:00:00'),
                      (6, 101, 'ACHIEVEMENT', 'https://www.patreon.com/bePatron', '2026-01-01 00:00:00'),
                      (7, 101, 'LINK', 'https://www.patreon.com/bePatron', '2026-07-01 00:00:00')
                    """);

            String query = UserNotificationRepository.class
                    .getMethod("findPatreonRemindersForNonSupporters", LocalDateTime.class)
                    .getAnnotation(Query.class).value();
            NamedParameterJdbcTemplate namedJdbc = new NamedParameterJdbcTemplate(dataSource);
            var params = Map.of("threshold", LocalDateTime.of(2026, 6, 11, 0, 0));
            assertEquals(List.of(1, 3), namedJdbc.query(query, params, (row, index) -> row.getInt("id"))
                    .stream().sorted().toList());
        } finally {
            jdbc.execute("SHUTDOWN");
        }
    }
}
