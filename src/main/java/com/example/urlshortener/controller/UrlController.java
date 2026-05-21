package com.example.urlshortener.controller;

import com.example.urlshortener.dto.ShortenRequest;
import com.example.urlshortener.dto.UrlResponse;
import com.example.urlshortener.entity.UrlMapping;
import com.example.urlshortener.service.UrlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class UrlController {

    private final UrlService urlService;

    @Autowired
    public UrlController(UrlService urlService) {
        this.urlService = urlService;
    }

    /**
     * Handles short URL redirection to original destination.
     */
    @GetMapping("/{shortCode:[a-zA-Z0-9-_]+}")
    public ResponseEntity<?> redirectToLongUrl(@PathVariable String shortCode) {
        // Prevent matching console, error, or api endpoints
        if (shortCode.equalsIgnoreCase("h2-console") || shortCode.equalsIgnoreCase("error") || shortCode.equalsIgnoreCase("api")) {
            return ResponseEntity.notFound().build();
        }
        
        try {
            UrlMapping mapping = urlService.getAndTrackUrl(shortCode);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(mapping.getLongUrl()))
                    .build();
        } catch (IllegalArgumentException e) {
            // If short code is not found, redirect to homepage with an error flag
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/?error=notfound"))
                    .build();
        }
    }

    /**
     * API to create a shortened URL.
     */
    @PostMapping("/api/shorten")
    public ResponseEntity<?> shortenUrl(@Valid @RequestBody ShortenRequest request, HttpServletRequest servletRequest) {
        try {
            UrlMapping mapping = urlService.shortenUrl(request.getLongUrl(), request.getCustomCode());
            String baseUrl = getBaseUrl(servletRequest);
            
            UrlResponse response = new UrlResponse(
                    mapping.getLongUrl(),
                    baseUrl + "/" + mapping.getShortCode(),
                    mapping.getShortCode(),
                    mapping.getCreatedAt(),
                    mapping.getClicks(),
                    mapping.getTitle()
            );
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * API to list all shortened URLs.
     */
    @GetMapping("/api/urls")
    public ResponseEntity<List<UrlResponse>> getAllUrls(HttpServletRequest servletRequest) {
        String baseUrl = getBaseUrl(servletRequest);
        List<UrlResponse> responses = urlService.getAllUrls().stream()
                .map(mapping -> new UrlResponse(
                        mapping.getLongUrl(),
                        baseUrl + "/" + mapping.getShortCode(),
                        mapping.getShortCode(),
                        mapping.getCreatedAt(),
                        mapping.getClicks(),
                        mapping.getTitle()
                ))
                .toList();
        return ResponseEntity.ok(responses);
    }

    /**
     * API to delete a shortened URL mapping.
     */
    @DeleteMapping("/api/urls/{shortCode}")
    public ResponseEntity<?> deleteUrl(@PathVariable String shortCode) {
        try {
            urlService.deleteUrl(shortCode);
            return ResponseEntity.ok(Map.of("message", "URL deleted successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private String getBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        
        StringBuilder url = new StringBuilder();
        url.append(scheme).append("://").append(serverName);
        
        if (("http".equals(scheme) && serverPort != 80) || ("https".equals(scheme) && serverPort != 443)) {
            url.append(":").append(serverPort);
        }
        
        return url.toString();
    }
}
