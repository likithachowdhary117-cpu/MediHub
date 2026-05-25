package com.meplus.notification.service;

import com.meplus.notification.model.Notification;
import com.meplus.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    @Test
    void createAndBroadcastPersistsAndPublishesNotification() {
        NotificationRepository notificationRepository = mock(NotificationRepository.class);
        SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
        NotificationService service = new NotificationService(notificationRepository, messagingTemplate);

        when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            notification.setId(11L);
            return notification;
        });

        Notification notification = service.createAndBroadcast("LOW_STOCK", "Low Stock", "Only 2 left", "ADMIN");

        assertThat(notification.getId()).isEqualTo(11L);
        assertThat(notification.getTargetRole()).isEqualTo("ADMIN");
        verify(messagingTemplate).convertAndSend("/topic/notifications/admin", notification);
    }
}
