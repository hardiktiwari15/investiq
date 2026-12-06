package com.investiq.service;

import com.investiq.dto.Dto.NotificationView;
import com.investiq.entity.Notification;
import com.investiq.exception.ResourceNotFoundException;
import com.investiq.repository.NotificationRepository;
import com.investiq.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final UserRepository users;

    public NotificationService(NotificationRepository repo, UserRepository users) { this.repo = repo; this.users = users; }

    public List<NotificationView> list(Long userId) {
        return repo.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 50)).stream()
                .map(n -> new NotificationView(n.getId(), n.getType(), n.getMessage(), n.isReadFlag(), n.getCreatedAt())).toList();
    }

    public long unread(Long userId) { return repo.countByUserIdAndReadFlagFalse(userId); }

    /** Creates a notification; when refKey is given it is created only once per user. Returns true if created. */
    public boolean create(Long userId, String type, String message, String refKey) {
        if (refKey != null && repo.existsByUserIdAndRefKey(userId, refKey)) return false;
        Notification n = new Notification();
        n.setUser(users.getReferenceById(userId));
        n.setType(type);
        n.setMessage(message.length() > 500 ? message.substring(0, 500) : message);
        n.setRefKey(refKey);
        repo.save(n);
        return true;
    }

    @Transactional
    public void markRead(Long userId, Long id) {
        Notification n = repo.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        n.setReadFlag(true);
        repo.save(n);
    }

    @Transactional
    public void markAllRead(Long userId) {
        repo.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 500)).forEach(n -> { n.setReadFlag(true); repo.save(n); });
    }
}
