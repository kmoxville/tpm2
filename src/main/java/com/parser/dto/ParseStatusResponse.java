package com.parser.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParseStatusResponse {
    private int queueSize;
    private int activeTasks;
    private String status;
}
