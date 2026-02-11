package com.parser.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ParseRequest {

    @NotBlank(message = "URL не может быть пустым")
    @NotNull(message = "URL обязателен")
    private String url;
}
