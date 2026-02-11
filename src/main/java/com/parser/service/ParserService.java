package com.parser.service;

import com.parser.model.Product;
import com.parser.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParserService {

    private final WebParserService webParserService;
    private final ProductRepository productRepository;
    @Qualifier("parserExecutorService")
    private final ExecutorService executorService;

    // Потокобезопасная очередь для URL
    private final BlockingQueue<String> urlQueue = new LinkedBlockingQueue<>();
    
    // Потокобезопасный кэш для отслеживания обработанных URL
    private final ConcurrentHashMap<String, Boolean> processedUrls = new ConcurrentHashMap<>();
    
    // Счетчик активных задач
    private final AtomicInteger activeTasks = new AtomicInteger(0);

    public void addUrlToQueue(String url) {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalArgumentException("URL не может быть пустым");
        }

        String normalizedUrl = url.trim();
        
        // Проверяем, не обрабатывался ли уже этот URL
        if (processedUrls.containsKey(normalizedUrl)) {
            log.info("URL уже был обработан: {}", normalizedUrl);
            return;
        }

        // Добавляем в очередь
        if (urlQueue.offer(normalizedUrl)) {
            log.info("URL добавлен в очередь: {}", normalizedUrl);
        } else {
            log.warn("Очередь переполнена, URL не добавлен: {}", normalizedUrl);
        }
    }

    public void processQueue() {
        int queueSize = urlQueue.size();
        log.info("Начало обработки очереди. Размер очереди: {}", queueSize);

        while (!urlQueue.isEmpty() && activeTasks.get() < 10) {
            String url = urlQueue.poll();
            if (url != null && !processedUrls.containsKey(url)) {
                processUrl(url);
            }
        }

        log.info("Обработка очереди завершена. Активных задач: {}", activeTasks.get());
    }

    private void processUrl(String url) {
        activeTasks.incrementAndGet();
        processedUrls.put(url, true);

        executorService.submit(() -> {
            try {
                log.info("Начало парсинга URL: {}", url);
                
                Mono<Product> productMono = webParserService.parseProduct(url);
                Product product = productMono.block();

                if (product != null && product.getTitle() != null && !product.getTitle().equals("Ошибка загрузки")) {
                    // Проверяем, существует ли уже товар с таким URL
                    productRepository.findByUrl(url).ifPresentOrElse(
                            existing -> {
                                // Обновляем существующий товар
                                existing.setTitle(product.getTitle());
                                existing.setDescription(product.getDescription());
                                existing.setPrice(product.getPrice());
                                existing.setPublicationDate(product.getPublicationDate());
                                productRepository.save(existing);
                                log.info("Товар обновлен: {}", url);
                            },
                            () -> {
                                // Сохраняем новый товар
                                productRepository.save(product);
                                log.info("Товар сохранен: {}", url);
                            }
                    );
                } else {
                    log.warn("Не удалось получить данные для URL: {}", url);
                }
            } catch (Exception e) {
                log.error("Ошибка при обработке URL: {}", url, e);
            } finally {
                activeTasks.decrementAndGet();
            }
        });
    }

    public int getQueueSize() {
        return urlQueue.size();
    }

    public int getActiveTasksCount() {
        return activeTasks.get();
    }

    public void clearProcessedUrls() {
        processedUrls.clear();
        log.info("Кэш обработанных URL очищен");
    }
}
