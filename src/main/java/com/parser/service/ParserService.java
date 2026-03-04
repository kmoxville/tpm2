package com.parser.service;

import com.parser.model.Product;
import com.parser.repository.ProductRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ParserService {

    private static final Logger log = LoggerFactory.getLogger(ParserService.class);

    private final WebParserService webParserService;
    private final ProductRepository productRepository;
    private final ExecutorService executorService;
    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    @org.springframework.beans.factory.annotation.Autowired
    public ParserService(WebParserService webParserService,
                         ProductRepository productRepository,
                         @Qualifier("parserExecutorService") ExecutorService executorService,
                         MeterRegistry meterRegistry,
                         Tracer tracer) {
        this.webParserService = webParserService;
        this.productRepository = productRepository;
        this.executorService = executorService;
        this.meterRegistry = meterRegistry;
        this.tracer = tracer;
    }

    private volatile Timer parsingTimer;
    private volatile Counter parseSuccessCounter;
    private volatile Counter parseFailureCounter;
    private volatile Counter recordsSavedCounter;

    private Timer getParsingTimer() {
        if (parsingTimer == null) {
            parsingTimer = Timer.builder("parser.parse.duration")
                    .description("Время выполнения парсинга одного URL")
                    .register(meterRegistry);
        }
        return parsingTimer;
    }

    private Counter getParseSuccessCounter() {
        if (parseSuccessCounter == null) {
            parseSuccessCounter = Counter.builder("parser.parse.success")
                    .description("Количество успешных парсингов")
                    .register(meterRegistry);
        }
        return parseSuccessCounter;
    }

    private Counter getParseFailureCounter() {
        if (parseFailureCounter == null) {
            parseFailureCounter = Counter.builder("parser.parse.failure")
                    .description("Количество ошибочных парсингов")
                    .register(meterRegistry);
        }
        return parseFailureCounter;
    }

    private Counter getRecordsSavedCounter() {
        if (recordsSavedCounter == null) {
            recordsSavedCounter = Counter.builder("parser.records.saved")
                    .description("Количество записей, сохранённых в БД")
                    .register(meterRegistry);
        }
        return recordsSavedCounter;
    }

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
            var span = tracer.nextSpan().name("parser.job").start();
            try (Tracer.SpanInScope ws = tracer.withSpan(span)) {
                log.info("Начало парсинга URL: {}", url);
                getParsingTimer().record(() -> {
                    Mono<Product> productMono = webParserService.parseProduct(url);
                    Product product = productMono.block();

                    if (product != null && product.getTitle() != null && !product.getTitle().equals("Ошибка загрузки")) {
                        getParseSuccessCounter().increment();
                        var saveSpan = tracer.nextSpan().name("parser.save").start();
                        try (Tracer.SpanInScope saveWs = tracer.withSpan(saveSpan)) {
                            productRepository.findByUrl(url).ifPresentOrElse(
                                    existing -> {
                                        existing.setTitle(product.getTitle());
                                        existing.setDescription(product.getDescription());
                                        existing.setPrice(product.getPrice());
                                        existing.setPublicationDate(product.getPublicationDate());
                                        productRepository.save(existing);
                                        getRecordsSavedCounter().increment();
                                        log.info("Товар обновлен: {}", url);
                                    },
                                    () -> {
                                        productRepository.save(product);
                                        getRecordsSavedCounter().increment();
                                        log.info("Товар сохранен: {}", url);
                                    }
                            );
                        } finally {
                            saveSpan.end();
                        }
                    } else {
                        getParseFailureCounter().increment();
                        log.warn("Не удалось получить данные для URL: {}", url);
                    }
                });
            } catch (Exception e) {
                getParseFailureCounter().increment();
                log.error("Ошибка при обработке URL: {}", url, e);
            } finally {
                span.end();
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
