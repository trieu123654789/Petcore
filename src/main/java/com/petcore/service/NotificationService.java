package com.petcore.service;

import com.petcore.entity.Notification;
import com.petcore.entity.User;
import com.petcore.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public List<Notification> getByUserId(Long userId) {
        return notificationRepository.findByUserUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Notification> getAll() {
        return notificationRepository.findAllByOrderByCreatedAtDesc();
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countUnreadByUserId(userId);
    }

    private final EmailService emailService;

    @Transactional
    public Notification create(User user, String title, String message, String type, String linkUrl) {
        Notification notif = new Notification();
        notif.setUser(user);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setType(type);
        notif.setLinkUrl(linkUrl);
        notif.setIsRead(false);
        Notification saved = notificationRepository.save(notif);
        if (user.getEmail() != null) {
            try {
                emailService.sendEmail(user.getEmail(), "PetCore: " + title, message);
            } catch (Exception ignored) {}
        }
        return saved;
    }

    @Transactional
    public boolean markAsRead(Long notificationId, Long userId) {
        var notif = notificationRepository.findById(notificationId);
        if (notif.isEmpty()) return false;
        Notification n = notif.get();
        if (userId != null && !n.getUser().getUserId().equals(userId)) return false;
        n.setIsRead(true);
        notificationRepository.save(n);
        return true;
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsReadByUserId(userId);
    }

    @Transactional
    public void delete(Long id) {
        notificationRepository.deleteById(id);
    }
}
