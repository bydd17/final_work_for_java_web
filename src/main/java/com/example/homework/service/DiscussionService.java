package com.example.homework.service;

import com.example.homework.common.BusinessException;
import com.example.homework.common.DtoSupport;
import com.example.homework.domain.Assignment;
import com.example.homework.domain.Discussion;
import com.example.homework.domain.User;
import com.example.homework.domain.enums.Role;
import com.example.homework.repository.AssignmentRepository;
import com.example.homework.repository.DiscussionRepository;
import com.example.homework.security.UserContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DiscussionService {

    private final DiscussionRepository discussionRepository;
    private final AssignmentRepository assignmentRepository;
    private final NotificationService notificationService;

    public DiscussionService(DiscussionRepository discussionRepository,
                             AssignmentRepository assignmentRepository,
                             NotificationService notificationService) {
        this.discussionRepository = discussionRepository;
        this.assignmentRepository = assignmentRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long assignmentId) {
        return discussionRepository.findByAssignmentIdOrderByCreatedAtAsc(assignmentId).stream()
                .map(d -> DtoSupport.map(
                        "id", d.getId(),
                        "content", d.getContent(),
                        "parentId", d.getParentId(),
                        "userName", d.getUser().getName(),
                        "roleLabel", d.getUser().getRole().label(),
                        "role", d.getUser().getRole().name(),
                        "avatar", d.getUser().getName() == null || d.getUser().getName().isEmpty()
                                ? "?" : d.getUser().getName().substring(0, 1),
                        "createdAt", DtoSupport.fmt(d.getCreatedAt()),
                        "mine", d.getUser().getId().equals(UserContext.currentUserId())))
                .toList();
    }

    @Transactional
    public void post(Long assignmentId, String content, Long parentId) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("讨论内容不能为空");
        }
        User current = UserContext.currentUser();
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException("作业不存在"));
        Discussion discussion = new Discussion();
        discussion.setAssignment(assignment);
        discussion.setUser(current);
        discussion.setContent(content.trim());
        discussion.setParentId(parentId);
        discussion.setCreatedAt(LocalDateTime.now());
        discussionRepository.save(discussion);

        if (current.getRole() == Role.STUDENT) {
            notificationService.send(assignment.getTeachingClass().getTeacher().getId(),
                    "新的作业提问",
                    current.getName() + " 在「" + assignment.getTitle() + "」中提出了问题",
                    "SYSTEM", "/assignments/" + assignment.getId());
        } else if (parentId != null) {
            discussionRepository.findById(parentId)
                    .filter(parent -> parent.getAssignment().getId().equals(assignment.getId()))
                    .ifPresent(parent -> {
                if (!parent.getUser().getId().equals(current.getId())) {
                    notificationService.send(parent.getUser().getId(), current.getRole().label() + "已回复你的提问",
                            assignment.getTitle() + "：" + content.trim(),
                            "SYSTEM", "/assignments/" + assignment.getId());
                }
            });
        }
    }

    @Transactional
    public void delete(Long id) {
        User current = UserContext.currentUser();
        Discussion discussion = discussionRepository.findById(id)
                .orElseThrow(() -> new BusinessException("讨论不存在"));
        if (current.getRole() != Role.ADMIN && !discussion.getUser().getId().equals(current.getId())) {
            throw new BusinessException(403, "只能删除自己的发言");
        }
        discussionRepository.delete(discussion);
    }
}
