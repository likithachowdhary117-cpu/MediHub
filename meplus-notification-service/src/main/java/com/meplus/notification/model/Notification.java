package com.meplus.notification.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String type;       // LOW_STOCK, EXPIRY_ALERT, BATCH_DEPLETED, ORDER_UPDATE
    private String title;
    private String message;
    private String targetRole; // ADMIN, PHARMACIST, CUSTOMER
    private Long targetUserId;
    private boolean read = false;
    private LocalDateTime createdAt;
}
