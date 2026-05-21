package com.example.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ShortenRequest {

    @NotBlank(message = "URL cannot be blank")
    @Size(max = 2048, message = "URL is too long")
    private String longUrl;

    @Size(max = 50, message = "Custom code must be under 50 characters")
    private String customCode;

    public ShortenRequest() {
    }

    public ShortenRequest(String longUrl, String customCode) {
        this.longUrl = longUrl;
        this.customCode = customCode;
    }

    public String getLongUrl() {
        return longUrl;
    }

    public void setLongUrl(String longUrl) {
        this.longUrl = longUrl;
    }

    public String getCustomCode() {
        return customCode;
    }

    public void setCustomCode(String customCode) {
        this.customCode = customCode;
    }
}
