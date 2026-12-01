package com.andycknight.joblog.tag;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long>
{
    Optional<Tag> findById(long id);
    Optional<Tag> findByIdAndUserId(long id, long userId);
    List<Tag> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Tag> findByUserIdOrderByNameAsc(Long userId);
    List<Tag> findByIdInAndUserId(List<Long> ids, Long userId);
}