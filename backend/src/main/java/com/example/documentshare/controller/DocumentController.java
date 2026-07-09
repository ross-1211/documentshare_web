package com.example.documentshare.controller;

import com.example.documentshare.model.Category;
import com.example.documentshare.model.DocumentResource;
import com.example.documentshare.model.Report;
import com.example.documentshare.model.Review;
import com.example.documentshare.service.DocumentShareService;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
public class DocumentController {
    private final DocumentShareService service;

    public DocumentController(DocumentShareService service) {
        this.service = service;
    }

    @GetMapping("/documents")
    public List<DocumentResource> documents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean recommended
    ) {
        return service.documents(keyword, category, recommended);
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return service.categories();
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentResource upload(
            @RequestParam String title,
            @RequestParam String category,
            @RequestParam String author,
            @RequestParam String summary,
            @RequestParam MultipartFile file
    ) throws IOException {
        return service.upload(title, category, author, summary, file);
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable long id) {
        return service.download(id)
                .map(file -> fileResponse(file, true))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/documents/{id}/preview")
    public ResponseEntity<ByteArrayResource> preview(@PathVariable long id) {
        return service.preview(id)
                .map(file -> fileResponse(file, false))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/reviews")
    public Review review(@Valid @org.springframework.web.bind.annotation.RequestBody Review review) {
        return service.review(review);
    }

    @PostMapping("/reports")
    public Report report(@Valid @org.springframework.web.bind.annotation.RequestBody Report report) {
        return service.report(report);
    }

    private ResponseEntity<ByteArrayResource> fileResponse(DocumentShareService.StoredDocument file, boolean attachment) {
        MediaType mediaType = MediaType.parseMediaType(file.contentType() == null ? "application/octet-stream" : file.contentType());
        ContentDisposition disposition = (attachment ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new ByteArrayResource(file.content()));
    }
}
