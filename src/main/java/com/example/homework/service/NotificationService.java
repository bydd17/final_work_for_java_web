package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.Notification;
import com.example.homework.domain.User;
import com.example.homework.repository.NotificationRepository;
import com.example.homework.repository.UserRepository;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void send(Long userId, String title, String content, String type, String link) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setLink(link);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public void broadcast(List<Long> userIds, String title, String content, String type, String link) {
        userIds.forEach(id -> send(id, title, content, type, link));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list() {
        Long userId = UserContext.currentUserId();
        List<Map<String, Object>> items = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(n -> DtoSupport.map(
                        "id", n.getId(),
                        "title", n.getTitle(),
                        "content", n.getContent(),
                        "type", n.getType(),
                        "read", n.getReadFlag(),
                        "link", n.getLink(),
                        "createdAt", DtoSupport.fmt(n.getCreatedAt())))
                .toList();
        return Map.of("items", items, "unread", notificationRepository.countByUserIdAndReadFlagFalse(userId));
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepository.countByUserIdAndReadFlagFalse(UserContext.currentUserId());
    }

    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(UserContext.currentUserId());
    }

    @Transactional
    public void markRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new BusinessException("消息不存在"));
        if (!notification.getUser().getId().equals(UserContext.currentUserId())) {
            throw new BusinessException(403, "无权操作该消息");
        }
        notification.setReadFlag(true);
        notificationRepository.save(notification);
    }
}
