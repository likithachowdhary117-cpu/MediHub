package com.meplus.notification.repository;

import com.meplus.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByTargetRoleAndReadFalseOrderByCreatedAtDesc(String role);
    List<Notification> findByTargetUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);
    List<Notification> findAllByOrderByCreatedAtDesc();
}
