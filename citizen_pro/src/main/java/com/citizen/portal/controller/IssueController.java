package com.citizen.portal.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.citizen.portal.model.Issue;
import com.citizen.portal.service.IssueService;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/issues")
@CrossOrigin(origins = "*")
public class IssueController {

    private final IssueService service;

    // folder where images stored
    private static final String UPLOAD_DIR = "uploads";

    public IssueController(IssueService service) {
        this.service = service;
    }

    // ---------------- CITIZEN: CREATE ISSUE ----------------
    @PostMapping("/add")
    public ResponseEntity<Issue> addIssue(@RequestBody Issue issue) {
        Issue saved = service.addIssue(issue);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    // ---------------- CITIZEN: UPLOAD IMAGE ----------------
    @PostMapping("/{issueId}/upload")
    public ResponseEntity<?> uploadImage(
            @PathVariable int issueId,
            @RequestParam("file") MultipartFile file) {

        try {

            // validate issue
            Issue issue = service.getIssueById(issueId);
            if (issue == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Issue not found");
            }

            // validate file
            if (file.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body("File is empty");
            }

            // sanitize filename
            String originalName = Paths.get(file.getOriginalFilename())
                    .getFileName().toString()
                    .replaceAll("\\s+", "_");

            String fileName = UUID.randomUUID() + "_" + originalName;

            Path uploadPath = Paths.get(UPLOAD_DIR).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            Path filePath = uploadPath.resolve(fileName);

            // save file
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // VERY IMPORTANT → store FULL URL
            String fileUrl = "http://localhost:8080/uploads/" + fileName;
            issue.setImageUrl(fileUrl);

            Issue updated = service.updateIssue(issue);

            return ResponseEntity.ok(updated);

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to upload image: " + e.getMessage());
        }
    }

    // ---------------- WORKER: AVAILABLE ISSUES ----------------
    @GetMapping("/available")
    public ResponseEntity<List<Issue>> getAvailableIssues() {
        return ResponseEntity.ok(service.getAvailableIssues());
    }

    // ---------------- WORKER: AVAILABLE + USER DETAILS ----------------
    @GetMapping("/available/details")
    public ResponseEntity<List<Map<String, Object>>> getAvailableIssuesWithCitizenDetails() {
        return ResponseEntity.ok(service.getAvailableIssuesWithCitizenDetails());
    }

    // ---------------- CITIZEN: MY ISSUES ----------------
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Issue>> getIssuesByUser(@PathVariable int userId) {
        return ResponseEntity.ok(service.getIssuesByUser(userId));
    }
}
