package com.example.documentshare.repository;

import com.example.documentshare.entity.ReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<ReportEntity, Long> {
    void deleteByDocumentId(long documentId);
}
