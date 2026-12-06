package com.example.homework.repository;

import com.example.homework.domain.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findAllByOrderByPinnedDescCreatedAtDesc();
    List<Announcement> findByPublisherIdOrderByCreatedAtDesc(Long publisherId);
}
