package com.example.documentshare.service;

import com.example.documentshare.entity.AnnouncementEntity;
import com.example.documentshare.entity.CategoryEntity;
import com.example.documentshare.entity.DocumentEntity;
import com.example.documentshare.entity.ReportEntity;
import com.example.documentshare.entity.ReviewEntity;
import com.example.documentshare.entity.UserAccountEntity;
import com.example.documentshare.model.Announcement;
import com.example.documentshare.model.Category;
import com.example.documentshare.model.DocumentResource;
import com.example.documentshare.model.Report;
import com.example.documentshare.model.Review;
import com.example.documentshare.model.Role;
import com.example.documentshare.model.StatsOverview;
import com.example.documentshare.model.UserAccount;
import com.example.documentshare.repository.AnnouncementRepository;
import com.example.documentshare.repository.CategoryRepository;
import com.example.documentshare.repository.DocumentRepository;
import com.example.documentshare.repository.ReportRepository;
import com.example.documentshare.repository.ReviewRepository;
import com.example.documentshare.repository.UserAccountRepository;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class DocumentShareService {
    private final UserAccountRepository userRepository;
    private final AnnouncementRepository announcementRepository;
    private final CategoryRepository categoryRepository;
    private final DocumentRepository documentRepository;
    private final ReviewRepository reviewRepository;
    private final ReportRepository reportRepository;

    public DocumentShareService(
            UserAccountRepository userRepository,
            AnnouncementRepository announcementRepository,
            CategoryRepository categoryRepository,
            DocumentRepository documentRepository,
            ReviewRepository reviewRepository,
            ReportRepository reportRepository
    ) {
        this.userRepository = userRepository;
        this.announcementRepository = announcementRepository;
        this.categoryRepository = categoryRepository;
        this.documentRepository = documentRepository;
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
    }

    @PostConstruct
    @Transactional
    public void seedData() {
        if (userRepository.count() == 0) {
            saveUser("admin", Role.ADMIN, true);
            saveUser("alice", Role.USER, true);
            saveUser("bob", Role.USER, false);
            saveUser("editor", Role.ADMIN, true);
        }

        if (categoryRepository.count() == 0) {
            saveCategory("教学课件", "课程 PPT、课堂讲义、复习资料");
            saveCategory("项目模板", "计划书、合同、需求文档模板");
            saveCategory("技术文档", "开发规范、接口说明、部署手册");
            saveCategory("论文资料", "论文范文、参考文献、写作指南");
        }

        if (announcementRepository.count() == 0) {
            saveAnnouncement("平台资料审核规范更新", "上传资料需要补充摘要、分类和来源说明。", LocalDate.now().minusDays(1), true);
            saveAnnouncement("下载服务正常开放", "系统会持续记录下载次数，并保留用户上传的原始文件。", LocalDate.now().minusDays(4), false);
        }

        if (documentRepository.count() == 0) {
            saveSeedDocument("Spring Boot 项目开发手册", "技术文档", "管理员", "包含接口分层、配置和部署说明。", "spring-boot-guide.txt", "PDF", 328, 4.8, "优质", true);
            saveSeedDocument("Vue 前端组件设计规范", "技术文档", "设计组", "整理常用布局、表单和状态组件。", "vue-component-guide.txt", "DOCX", 246, 4.7, "优质", true);
            saveSeedDocument("毕业论文格式模板", "论文资料", "教务处", "适用于本科论文排版和目录生成。", "thesis-template.txt", "DOCX", 1042, 4.9, "优质", true);
            saveSeedDocument("软件项目需求说明书", "项目模板", "产品组", "包含用例、流程、非功能需求章节。", "requirement-template.txt", "DOC", 537, 4.5, "合格", false);
            saveSeedDocument("数据结构复习提纲", "教学课件", "王老师", "覆盖线性表、树、图和排序算法。", "data-structure-notes.txt", "PPT", 789, 4.6, "合格", true);
        }
    }

    public List<UserAccount> users() {
        return userRepository.findAll().stream()
                .map(user -> new UserAccount(user.getId(), user.getUsername(), user.getRole(), user.isEnabled()))
                .toList();
    }

    public List<Announcement> announcements() {
        return announcementRepository.findAll().stream()
                .sorted(Comparator.comparing(AnnouncementEntity::isPinned).reversed()
                        .thenComparing(AnnouncementEntity::getPublishedAt).reversed())
                .map(item -> new Announcement(item.getId(), item.getTitle(), item.getContent(), item.getPublishedAt(), item.isPinned()))
                .toList();
    }

    public List<Category> categories() {
        return categoryRepository.findAll().stream()
                .map(item -> new Category(item.getId(), item.getName(), item.getDescription(), (int) documentRepository.countByCategory(item.getName())))
                .toList();
    }

    public List<DocumentResource> documents(String keyword, String category, Boolean recommended) {
        String normalizedKeyword = Optional.ofNullable(keyword).orElse("").toLowerCase(Locale.ROOT);
        String normalizedCategory = Optional.ofNullable(category).orElse("");
        return documentRepository.findAll().stream()
                .filter(doc -> normalizedKeyword.isBlank()
                        || contains(doc.getTitle(), normalizedKeyword)
                        || contains(doc.getSummary(), normalizedKeyword)
                        || contains(doc.getFileType(), normalizedKeyword)
                        || contains(doc.getFileName(), normalizedKeyword))
                .filter(doc -> normalizedCategory.isBlank() || doc.getCategory().equals(normalizedCategory))
                .filter(doc -> recommended == null || doc.isRecommended() == recommended)
                .sorted(Comparator.comparing(DocumentEntity::isRecommended).reversed()
                        .thenComparing(DocumentEntity::getDownloads).reversed()
                        .thenComparing(DocumentEntity::getUploadedAt).reversed())
                .map(this::toResource)
                .toList();
    }

    @Transactional
    public DocumentResource upload(String title, String category, String author, String summary, MultipartFile file) throws IOException {
        String originalName = Optional.ofNullable(file.getOriginalFilename()).filter(name -> !name.isBlank()).orElse("document.bin");
        DocumentEntity document = new DocumentEntity();
        document.setTitle(title);
        document.setCategory(category);
        document.setAuthor(author);
        document.setSummary(summary);
        document.setFileName(originalName);
        document.setFileType(detectFileType(originalName));
        document.setContentType(Optional.ofNullable(file.getContentType()).orElse("application/octet-stream"));
        document.setSizeKb(Math.max(1, Math.round(file.getSize() / 1024.0)));
        document.setDownloads(0);
        document.setRating(0);
        document.setReviewCount(0);
        document.setQuality("待审核");
        document.setRecommended(false);
        document.setUploadedAt(LocalDateTime.now());
        document.setContent(file.getBytes());
        return toResource(documentRepository.save(document));
    }

    @Transactional
    public Optional<StoredDocument> download(long id) {
        return documentRepository.findById(id).map(doc -> {
            doc.setDownloads(doc.getDownloads() + 1);
            DocumentEntity saved = documentRepository.save(doc);
            return new StoredDocument(saved.getFileName(), saved.getContentType(), saved.getContent());
        });
    }

    public Optional<StoredDocument> preview(long id) {
        return documentRepository.findById(id)
                .map(doc -> new StoredDocument(doc.getFileName(), doc.getContentType(), doc.getContent()));
    }

    @Transactional
    public Review review(Review review) {
        DocumentEntity document = documentRepository.findById(review.documentId())
                .orElseThrow(() -> new IllegalArgumentException("文档不存在"));
        ReviewEntity entity = new ReviewEntity();
        entity.setDocumentId(review.documentId());
        entity.setRating(review.rating());
        entity.setComment(review.comment());
        entity.setCreatedAt(LocalDateTime.now());
        reviewRepository.save(entity);

        int newCount = document.getReviewCount() + 1;
        double newRating = ((document.getRating() * document.getReviewCount()) + review.rating()) / newCount;
        document.setReviewCount(newCount);
        document.setRating(Math.round(newRating * 10) / 10.0);
        documentRepository.save(document);
        return review;
    }

    public Report report(Report report) {
        ReportEntity entity = new ReportEntity();
        entity.setDocumentId(report.documentId());
        entity.setReason(report.reason());
        entity.setCreatedAt(LocalDateTime.now());
        reportRepository.save(entity);
        return report;
    }

    public StatsOverview stats() {
        List<DocumentEntity> documents = documentRepository.findAll();
        int totalDownloads = documents.stream().mapToInt(DocumentEntity::getDownloads).sum();
        double averageRating = documents.stream()
                .filter(doc -> doc.getRating() > 0)
                .mapToDouble(DocumentEntity::getRating)
                .average()
                .orElse(0);
        return new StatsOverview(
                (int) userRepository.count(),
                (int) documentRepository.count(),
                (int) categoryRepository.count(),
                totalDownloads,
                Math.round(averageRating * 10) / 10.0
        );
    }

    public List<Report> reports() {
        return reportRepository.findAll().stream()
                .sorted(Comparator.comparing(ReportEntity::getCreatedAt).reversed())
                .map(item -> new Report(item.getDocumentId(), item.getReason()))
                .toList();
    }

    @Transactional
    public boolean deleteDocument(long id) {
        if (!documentRepository.existsById(id)) {
            return false;
        }
        reviewRepository.deleteByDocumentId(id);
        reportRepository.deleteByDocumentId(id);
        documentRepository.deleteById(id);
        return true;
    }

    @Transactional
    public boolean deleteUser(long id) {
        if (!userRepository.existsById(id)) {
            return false;
        }
        userRepository.deleteById(id);
        return true;
    }

    @Transactional
    public boolean deleteCategory(long id) {
        Optional<CategoryEntity> category = categoryRepository.findById(id);
        if (category.isEmpty() || documentRepository.countByCategory(category.get().getName()) > 0) {
            return false;
        }
        categoryRepository.deleteById(id);
        return true;
    }

    private DocumentResource toResource(DocumentEntity doc) {
        return new DocumentResource(
                doc.getId(),
                doc.getTitle(),
                doc.getCategory(),
                doc.getAuthor(),
                doc.getSummary(),
                doc.getFileName(),
                doc.getContentType(),
                doc.getFileType(),
                doc.getSizeKb(),
                doc.getDownloads(),
                doc.getRating(),
                doc.getQuality(),
                doc.isRecommended(),
                doc.getUploadedAt()
        );
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private String detectFileType(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot >= 0 ? fileName.substring(dot + 1).toUpperCase(Locale.ROOT) : "FILE";
    }

    private void saveUser(String username, Role role, boolean enabled) {
        UserAccountEntity user = new UserAccountEntity();
        user.setUsername(username);
        user.setRole(role);
        user.setEnabled(enabled);
        userRepository.save(user);
    }

    private void saveCategory(String name, String description) {
        CategoryEntity category = new CategoryEntity();
        category.setName(name);
        category.setDescription(description);
        categoryRepository.save(category);
    }

    private void saveAnnouncement(String title, String content, LocalDate publishedAt, boolean pinned) {
        AnnouncementEntity announcement = new AnnouncementEntity();
        announcement.setTitle(title);
        announcement.setContent(content);
        announcement.setPublishedAt(publishedAt);
        announcement.setPinned(pinned);
        announcementRepository.save(announcement);
    }

    private void saveSeedDocument(String title, String category, String author, String summary, String fileName,
                                  String fileType, int downloads, double rating, String quality, boolean recommended) {
        DocumentEntity document = new DocumentEntity();
        document.setTitle(title);
        document.setCategory(category);
        document.setAuthor(author);
        document.setSummary(summary);
        document.setFileName(fileName);
        document.setFileType(fileType);
        document.setContentType("text/plain;charset=UTF-8");
        document.setSizeKb(1);
        document.setDownloads(downloads);
        document.setRating(rating);
        document.setReviewCount(1);
        document.setQuality(quality);
        document.setRecommended(recommended);
        document.setUploadedAt(LocalDateTime.now().minusDays(Math.max(1, downloads % 10)));
        document.setContent((title + "\n\n" + summary + "\n\n这是系统初始化写入数据库的示例文档内容。").getBytes(StandardCharsets.UTF_8));
        documentRepository.save(document);
    }

    public record StoredDocument(String fileName, String contentType, byte[] content) {
    }
}
