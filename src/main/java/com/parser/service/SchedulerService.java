package com.parser.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {

    private final ParserService parserService;

    @Value("${parser.schedule.enabled:true}")
    private boolean scheduleEnabled;

    @Scheduled(initialDelayString = "${parser.schedule.initial-delay:60000}", 
               fixedRateString = "${parser.schedule.fixed-rate:3600000}")
    public void scheduledParsing() {
        if (!scheduleEnabled) {
            log.debug("Автоматический парсинг отключен");
            return;
        }

        log.info("Запуск автоматического парсинга по расписанию");
        try {
            parserService.processQueue();
        } catch (Exception e) {
            log.error("Ошибка при выполнении автоматического парсинга", e);
        }
    }
}
