package com.example.documentshare.controller;

import com.example.documentshare.model.Announcement;
import com.example.documentshare.model.Category;
import com.example.documentshare.model.Report;
import com.example.documentshare.model.StatsOverview;
import com.example.documentshare.model.UserAccount;
import com.example.documentshare.service.DocumentShareService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final DocumentShareService service;

    public AdminController(DocumentShareService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public List<UserAccount> users() {
        return service.users();
    }

    @GetMapping("/announcements")
    public List<Announcement> announcements() {
        return service.announcements();
    }

    @GetMapping("/categories")
    public List<Category> categories() {
        return service.categories();
    }

    @GetMapping("/stats")
    public StatsOverview stats() {
        return service.stats();
    }

    @GetMapping("/reports")
    public List<Report> reports() {
        return service.reports();
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable long id) {
        return service.deleteDocument(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable long id) {
        return service.deleteUser(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable long id) {
        return service.deleteCategory(id) ? ResponseEntity.noContent().build() : ResponseEntity.badRequest().build();
    }
}
