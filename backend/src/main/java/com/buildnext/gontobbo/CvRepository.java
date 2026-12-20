package com.buildnext.gontobbo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CvRepository extends JpaRepository<Cv, Long> {

    List<Cv> findByStudentIdOrderByCreatedAtDesc(Long studentId);
}
