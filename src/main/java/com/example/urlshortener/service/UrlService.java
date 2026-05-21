package com.example.urlshortener.service;

import com.example.urlshortener.entity.UrlMapping;
import com.example.urlshortener.repository.UrlRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class UrlService {

    private final UrlRepository urlRepository;
    private final Random random = new Random();
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;
    private static final Pattern TITLE_TAG = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @Autowired
    public UrlService(UrlRepository urlRepository) {
        this.urlRepository = urlRepository;
    }

    public List<UrlMapping> getAllUrls() {
        return urlRepository.findAllByOrderByCreatedAtDesc();
    }

    public UrlMapping shortenUrl(String longUrl, String customCode) {
        // 1. Normalize and validate URL
        String normalizedUrl = normalizeUrl(longUrl);
        validateUrl(normalizedUrl);

        String shortCode;
        if (customCode != null && !customCode.trim().isEmpty()) {
            shortCode = customCode.trim();
            // Validate custom code characters
            if (!shortCode.matches("^[a-zA-Z0-9-_]+$")) {
                throw new IllegalArgumentException("Custom code can only contain letters, numbers, hyphens, and underscores.");
            }
            if (urlRepository.existsByShortCode(shortCode)) {
                throw new IllegalArgumentException("Custom code '" + shortCode + "' is already in use.");
            }
        } else {
            shortCode = generateUniqueShortCode();
        }

        // 2. Fetch page title in a resilient way
        String title = fetchPageTitle(normalizedUrl);

        // 3. Save mapping
        UrlMapping mapping = new UrlMapping(normalizedUrl, shortCode, title);
        return urlRepository.save(mapping);
    }

    public UrlMapping getAndTrackUrl(String shortCode) {
        UrlMapping mapping = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new IllegalArgumentException("URL not found for short code: " + shortCode));
        
        mapping.setClicks(mapping.getClicks() + 1);
        return urlRepository.save(mapping);
    }

    public void deleteUrl(String shortCode) {
        UrlMapping mapping = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new IllegalArgumentException("URL not found for short code: " + shortCode));
        urlRepository.delete(mapping);
    }

    private String normalizeUrl(String url) {
        url = url.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("ftp://")) {
            url = "https://" + url;
        }
        return url;
    }

    private void validateUrl(String urlString) {
        try {
            URI uri = new URI(urlString);
            if (uri.getHost() == null) {
                throw new IllegalArgumentException("Invalid URL format: host is missing.");
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid URL format: " + e.getMessage());
        }
    }

    private String generateUniqueShortCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (urlRepository.existsByShortCode(code));
        return code;
    }

    private String fetchPageTitle(String urlString) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(2))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(urlString))
                    .timeout(Duration.ofSeconds(2))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                Matcher matcher = TITLE_TAG.matcher(response.body());
                if (matcher.find()) {
                    String title = matcher.group(1).trim();
                    // Clean up entity references if any
                    title = title.replaceAll("&amp;", "&")
                                 .replaceAll("&lt;", "<")
                                 .replaceAll("&gt;", ">")
                                 .replaceAll("&quot;", "\"")
                                 .replaceAll("&#39;", "'");
                    if (title.length() > 100) {
                        title = title.substring(0, 97) + "...";
                    }
                    return title;
                }
            }
        } catch (Exception e) {
            // Log error and fall back
            System.err.println("Failed to fetch title for " + urlString + ": " + e.getMessage());
        }

        // Fallback: extract domain name
        try {
            URI uri = new URI(urlString);
            String host = uri.getHost();
            if (host != null) {
                if (host.startsWith("www.")) {
                    return host.substring(4);
                }
                return host;
            }
        } catch (Exception e) {
            // Ignore
        }

        return "Webpage";
    }
}
