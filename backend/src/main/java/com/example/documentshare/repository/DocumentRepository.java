package com.example.documentshare.repository;

import com.example.documentshare.entity.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<DocumentEntity, Long> {
    long countByCategory(String category);
}
