package com.buildnext.gontobbo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    List<ExamResult> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}