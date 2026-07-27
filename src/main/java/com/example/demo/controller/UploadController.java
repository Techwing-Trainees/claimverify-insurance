package com.example.demo.controller;

import com.example.demo.service.CloudinaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/upload")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
@RequiredArgsConstructor
public class UploadController {

    private final CloudinaryService cloudinaryService;

    /**
     * Upload damage image to Cloudinary.
     */
    @PostMapping("/image")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        return handleFileUpload(file, "damage_image");
    }

    /**
     * Upload damage image specifically.
     */
    @PostMapping("/damage-image")
    public ResponseEntity<?> uploadDamageImage(@RequestParam("file") MultipartFile file) {
        return handleFileUpload(file, "damage_image");
    }

    /**
     * Upload police statement document/image to Cloudinary.
     */
    @PostMapping("/police-statement")
    public ResponseEntity<?> uploadPoliceStatement(@RequestParam("file") MultipartFile file) {
        return handleFileUpload(file, "police_statement");
    }

    /**
     * Generic document upload endpoint with customizable target folder.
     */
    @PostMapping("/document")
    public ResponseEntity<?> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "claimverify/documents") String folder) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please select a valid file to upload."));
        }
        try {
            Map<String, String> uploadResult = cloudinaryService.uploadFile(file, folder);
            return ResponseEntity.ok(uploadResult);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to upload document to Cloudinary: " + e.getMessage()));
        }
    }

    /**
     * Delete an asset from Cloudinary by publicId.
     */
    @DeleteMapping("/image")
    public ResponseEntity<?> deleteImage(@RequestParam("publicId") String publicId) {
        try {
            Map<?, ?> result = cloudinaryService.deleteImage(publicId);
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to delete file from Cloudinary: " + e.getMessage()));
        }
    }

    private ResponseEntity<?> handleFileUpload(MultipartFile file, String uploadType) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please select a valid file to upload."));
        }
        try {
            Map<String, String> uploadResult;
            if ("police_statement".equals(uploadType)) {
                uploadResult = cloudinaryService.uploadPoliceStatement(file);
            } else {
                uploadResult = cloudinaryService.uploadDamageImage(file);
            }
            return ResponseEntity.ok(uploadResult);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to upload file to Cloudinary: " + e.getMessage()));
        }
    }
}
