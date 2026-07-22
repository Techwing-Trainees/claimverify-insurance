package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Data;

@Data
@Embeddable
public class SubmittedDocument {
    private String name;
    private String size;
    private String url;
    private String publicId;

    @Column(columnDefinition = "TEXT")
    private String content;

    public SubmittedDocument() {
    }

    public SubmittedDocument(String name, String size) {
        this.name = name;
        this.size = size;
    }

    public SubmittedDocument(String name, String size, String content) {
        this.name = name;
        this.size = size;
        this.content = content;
    }

    public SubmittedDocument(String name, String size, String url, String publicId) {
        this.name = name;
        this.size = size;
        this.url = url;
        this.publicId = publicId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getPublicId() {
        return publicId;
    }

    public void setPublicId(String publicId) {
        this.publicId = publicId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
