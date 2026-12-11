package com.vtesdecks.jpa.repositories;

import com.vtesdecks.jpa.entity.UserNotificationEntity;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface UserNotificationRepository extends JpaRepository<UserNotificationEntity, Integer> {

    List<UserNotificationEntity> findByReferenceId(String referenceId);

    @Query(value = "SELECT COUNT(1) FROM user_notification WHERE user = :user AND `read` IS FALSE", nativeQuery = true)
    int countUnreadByUser(Integer user);

    List<UserNotificationEntity> findByUserOrderByCreationDateDescIdDesc(Integer user, Pageable pageable);

    @Modifying
    @Transactional
    @Query(value = "UPDATE user_notification SET `read` = true WHERE user = :user", nativeQuery = true)
    void updateReadAllByUser(Integer user);

    @Modifying
    @Transactional
    void deleteByReferenceId(String referenceId);

    @Query(value = """
            SELECT n.*
            FROM user_notification n
            WHERE n.type = 'LINK'
              AND n.link LIKE '%patreon%'
              AND n.creation_date < :threshold
              AND NOT EXISTS (
                  SELECT 1
                  FROM user_role ur
                  JOIN role r ON r.id = ur.role_id
                  WHERE ur.user_id = n.`user` AND r.name = 'supporter'
              )
            """, nativeQuery = true)
    List<UserNotificationEntity> findPatreonRemindersForNonSupporters(LocalDateTime threshold);
}
