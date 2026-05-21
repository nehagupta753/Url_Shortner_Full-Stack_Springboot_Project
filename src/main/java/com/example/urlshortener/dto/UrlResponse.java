package com.example.urlshortener.dto;

import java.time.LocalDateTime;

public class UrlResponse {

    private String longUrl;
    private String shortUrl;
    private String shortCode;
    private LocalDateTime createdAt;
    private Long clicks;
    private String title;

    public UrlResponse() {
    }

    public UrlResponse(String longUrl, String shortUrl, String shortCode, LocalDateTime createdAt, Long clicks, String title) {
        this.longUrl = longUrl;
        this.shortUrl = shortUrl;
        this.shortCode = shortCode;
        this.createdAt = createdAt;
        this.clicks = clicks;
        this.title = title;
    }

    // Getters and Setters
    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }

    public String getShortUrl() {
        return shortUrl;
    }

    public void setShortUrl(String shortUrl) {
        this.shortUrl = shortUrl;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Long getClicks() {
        return clicks;
    }

    public void setClicks(Long clicks) {
        this.clicks = clicks;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
