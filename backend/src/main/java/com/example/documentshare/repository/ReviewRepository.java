package com.example.documentshare.repository;

import com.example.documentshare.entity.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {
    void deleteByDocumentId(long documentId);
}
