package com.example.demo.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    /**
     * Uploads any file (image, PDF, document) to Cloudinary into the specified folder.
     *
     * @param file the MultipartFile to upload
     * @param folder target folder path in Cloudinary
     * @return Map containing secureUrl, publicId, and url
     * @throws IOException if file reading or upload fails
     */
    public Map<String, String> uploadFile(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }

        Map<?, ?> uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "folder", folder,
                "resource_type", "auto"
        ));

        Map<String, String> result = new HashMap<>();
        result.put("secureUrl", (String) uploadResult.get("secure_url"));
        result.put("publicId", (String) uploadResult.get("public_id"));
        result.put("url", (String) uploadResult.get("url"));
        result.put("format", (String) uploadResult.get("format"));
        result.put("resourceType", (String) uploadResult.get("resource_type"));
        return result;
    }

    /**
     * Uploads damage image to Cloudinary.
     */
    public Map<String, String> uploadDamageImage(MultipartFile file) throws IOException {
        return uploadFile(file, "claimverify/damage_images");
    }

    /**
     * Uploads police statement document/image to Cloudinary.
     */
    public Map<String, String> uploadPoliceStatement(MultipartFile file) throws IOException {
        return uploadFile(file, "claimverify/police_statements");
    }

    /**
     * Backward-compatible upload image method.
     */
    public Map<String, String> uploadImage(MultipartFile file) throws IOException {
        return uploadDamageImage(file);
    }

    /**
     * Deletes a file from Cloudinary using its public ID.
     */
    public Map<?, ?> deleteImage(String publicId) throws IOException {
        return cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
    }
}
