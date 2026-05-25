package com.meplus.notification.service;

import com.meplus.notification.model.Notification;
import com.meplus.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public Notification createAndBroadcast(String type, String title, String message, String targetRole) {
        Notification notification = Notification.builder()
                .type(type).title(title).message(message)
                .targetRole(targetRole).read(false)
                .createdAt(LocalDateTime.now()).build();
        notification = notificationRepository.save(notification);

        // Push via WebSocket
        messagingTemplate.convertAndSend("/topic/notifications/" + targetRole.toLowerCase(), notification);
        return notification;
    }

    public List<Notification> getUnreadForRole(String role) {
        return notificationRepository.findByTargetRoleAndReadFalseOrderByCreatedAtDesc(role);
    }

    public void markAsRead(Long id) {
        Notification n = notificationRepository.findById(id).orElseThrow();
        n.setRead(true);
        notificationRepository.save(n);
    }

    public List<Notification> getAll() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }
}
