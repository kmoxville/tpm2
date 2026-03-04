package com.parser.controller;

import com.parser.dto.ParseRequest;
import com.parser.dto.ParseStatusResponse;
import com.parser.service.ParserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/parse")
public class ParserController {

    private static final Logger log = LoggerFactory.getLogger(ParserController.class);

    private final ParserService parserService;

    @Autowired
    public ParserController(ParserService parserService) {
        this.parserService = parserService;
    }

    @PostMapping
    public ResponseEntity<String> addUrl(@Valid @RequestBody ParseRequest request) {
        try {
            parserService.addUrlToQueue(request.getUrl());
            return ResponseEntity.ok("URL добавлен в очередь парсинга: " + request.getUrl());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        } catch (Exception e) {
            log.error("Ошибка при добавлении URL", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Внутренняя ошибка сервера");
        }
    }

    @PostMapping("/process")
    public ResponseEntity<String> processQueue() {
        try {
            parserService.processQueue();
            return ResponseEntity.ok("Обработка очереди запущена");
        } catch (Exception e) {
            log.error("Ошибка при обработке очереди", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Ошибка при обработке очереди");
        }
    }

    @GetMapping("/status")
    public ResponseEntity<ParseStatusResponse> getStatus() {
        int queueSize = parserService.getQueueSize();
        int activeTasks = parserService.getActiveTasksCount();
        
        String status = activeTasks > 0 ? "В процессе" : 
                       queueSize > 0 ? "В очереди" : "Готов";
        
        ParseStatusResponse response = new ParseStatusResponse(
                queueSize, 
                activeTasks, 
                status
        );
        
        return ResponseEntity.ok(response);
    }
}
