package com.parser.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SchedulerService {

    private static final Logger log = LoggerFactory.getLogger(SchedulerService.class);

    private final ParserService parserService;

    @Autowired
    public SchedulerService(ParserService parserService) {
        this.parserService = parserService;
    }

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
