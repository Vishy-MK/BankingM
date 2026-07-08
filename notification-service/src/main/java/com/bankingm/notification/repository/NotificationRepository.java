package com.bankingm.notification.repository;

import com.bankingm.notification.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByAccountNumberOrderByCreatedAtDesc(String accountNumber);
}
