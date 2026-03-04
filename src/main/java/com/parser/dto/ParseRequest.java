package com.parser.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ParseRequest {

    @NotBlank(message = "URL не может быть пустым")
    @NotNull(message = "URL обязателен")
    private String url;

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
}
