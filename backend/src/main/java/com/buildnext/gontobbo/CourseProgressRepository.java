package com.buildnext.gontobbo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseProgressRepository extends JpaRepository<CourseProgress, Long> {

    List<CourseProgress> findByStudentIdOrderByIdAsc(Long studentId);

    Optional<CourseProgress> findByStudentIdAndSkillIgnoreCase(Long studentId, String skill);
}
