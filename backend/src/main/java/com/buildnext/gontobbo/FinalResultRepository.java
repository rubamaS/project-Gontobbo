package com.buildnext.gontobbo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinalResultRepository extends JpaRepository<FinalResult, Long> {

    List<FinalResult> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<FinalResult> findByPassedTrueOrderByOverallPercentDesc();
}
