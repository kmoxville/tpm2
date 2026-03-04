package com.parser.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductResponse {
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private String url;
    private LocalDateTime publicationDate;
    private LocalDateTime createdAt;
    private String source;

    public ProductResponse() {}

    public ProductResponse(Long id, String title, String description, BigDecimal price, String url,
                           LocalDateTime publicationDate, LocalDateTime createdAt, String source) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.price = price;
        this.url = url;
        this.publicationDate = publicationDate;
        this.createdAt = createdAt;
        this.source = source;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public LocalDateTime getPublicationDate() { return publicationDate; }
    public void setPublicationDate(LocalDateTime publicationDate) { this.publicationDate = publicationDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
