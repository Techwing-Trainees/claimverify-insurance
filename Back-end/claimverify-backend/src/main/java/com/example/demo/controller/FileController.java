package com.example.demo.controller;

import com.example.demo.entity.ClaimFile;
import com.example.demo.repository.ClaimFileRepository;
import com.example.demo.service.S3Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/files")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
public class FileController {

    @Autowired
    private S3Service s3Service;

    @Autowired
    private ClaimFileRepository claimFileRepository;

    @PostMapping("/upload/{claimId}")
    public ResponseEntity<ClaimFile> uploadFile(@PathVariable String claimId,
            @RequestParam("file") MultipartFile file) {
        try {
            String fileUrl = s3Service.uploadFile(file);

            ClaimFile claimFile = new ClaimFile();
            claimFile.setClaimId(claimId);
            claimFile.setFileName(file.getOriginalFilename());
            claimFile.setFileUrl(fileUrl);
            claimFile.setUploadedAt(LocalDateTime.now());

            ClaimFile savedFile = claimFileRepository.save(claimFile);

            return ResponseEntity.ok(savedFile);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/claim/{claimId}")
    public ResponseEntity<List<ClaimFile>> getFilesByClaimId(@PathVariable String claimId) {
        List<ClaimFile> files = claimFileRepository.findByClaimId(claimId);
        return ResponseEntity.ok(files);
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<?> downloadFileById(@PathVariable Long id) {
        return claimFileRepository.findById(id).map(file -> {
            if (file.getFileUrl() != null && !file.getFileUrl().isEmpty()) {
                return ResponseEntity.status(HttpStatus.FOUND)
                        .location(URI.create(file.getFileUrl()))
                        .build();
            }
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.add(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + file.getFileName() + "\"");
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(file);
        }).orElse(ResponseEntity.notFound().build());
    }
}
