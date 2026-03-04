package com.parser.service;

import com.parser.model.Product;
import io.micrometer.tracing.Tracer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class WebParserService {

    private static final Logger log = LoggerFactory.getLogger(WebParserService.class);

    private final WebClient webClient;
    private final Tracer tracer;

    @Autowired
    public WebParserService(WebClient webClient, Tracer tracer) {
        this.webClient = webClient;
        this.tracer = tracer;
    }

    public Mono<Product> parseProduct(String url) {
        return webClient.get()
                .uri(url)
                .exchangeToMono(response -> {
                    var status = response.statusCode();
                    log.info("Ответ для {}: статус {}", url, status);

                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(String.class)
                                .doOnNext(html -> {
                                    log.info("Ответ для {}: получено {} символов", url, html.length());
                                    log.debug("Ответ для {}: длина={} символов, превью: {}",
                                            url, html.length(),
                                            html.length() > 400 ? html.substring(0, 400) + "..." : html);
                                })
                                .map(html -> {
                                    var span = tracer.nextSpan().name("parser.parse.html").start();
                                    try (Tracer.SpanInScope ws = tracer.withSpan(span)) {
                                        return parseHtml(html, url);
                                    } finally {
                                        span.end();
                                    }
                                });
                    } else {
                        return response.bodyToMono(String.class)
                                .doOnNext(body -> {
                                    String preview = body.length() > 500 ? body.substring(0, 500) + "..." : body;
                                    log.error("Ошибка для {}: статус {}, тело (превью): {}", url, status, preview);
                                    log.debug("Ответ при ошибке для {}: тело (первые 500 символов): {}", url, preview);
                                })
                                .map(body -> {
                                    var span = tracer.nextSpan().name("parser.parse.error").start();
                                    try (Tracer.SpanInScope ws = tracer.withSpan(span)) {
                                        return createErrorProduct(url);
                                    } finally {
                                        span.end();
                                    }
                                });
                    }
                })
                .doOnError(error -> log.error("Ошибка при парсинге URL: {}", url, error))
                .onErrorReturn(createErrorProduct(url));
    }

    private Product parseHtml(String html, String url) {
        Document doc = Jsoup.parse(html);
        String source = detectSource(url);

        Product product = new Product();
        product.setUrl(url);
        product.setSource(source);

        try {
            switch (source) {
                case "booksToScrape":
                    parseBooksToScrape(doc, product);
                    break;
                case "ozon":
                    parseOzon(doc, product);
                    break;
                default:
                    parseGeneric(doc, product);
            }
        } catch (Exception e) {
            log.error("Ошибка при парсинге HTML для URL: {}", url, e);
            product.setTitle("Ошибка парсинга");
            product.setDescription("Не удалось извлечь данные");
        }

        return product;
    }

    private void parseBooksToScrape(Document doc, Product product) {
        // Заголовок (страница товара books.toscrape.com)
        Element titleElement = doc.selectFirst(".product_main h1, h1");
        if (titleElement != null) {
            product.setTitle(titleElement.text().trim());
        } else {
            product.setTitle("Книга");
        }

        // Описание (блок после Product description)
        Element descElement = doc.selectFirst("#product_description ~ p, .product_description p");
        if (descElement != null) {
            String description = descElement.text().trim();
            if (description.length() > 2000) {
                description = description.substring(0, 1997) + "...";
            }
            product.setDescription(description);
        }

        // Цена (.price_color содержит £51.77)
        Element priceElement = doc.selectFirst(".price_color");
        if (priceElement != null) {
            String priceText = priceElement.text().replaceAll("[^\\d.]", "");
            if (!priceText.isEmpty()) {
                try {
                    product.setPrice(new BigDecimal(priceText));
                } catch (NumberFormatException e) {
                    log.warn("Не удалось распарсить цену: {}", priceElement.text());
                }
            }
        }

        product.setPublicationDate(LocalDateTime.now());
    }

    private void parseOzon(Document doc, Product product) {
        // Заголовок товара
        Element titleElement = doc.selectFirst("h1[data-widget='webProductHeading'], .tsHeadline, h1");
        if (titleElement != null) {
            product.setTitle(titleElement.text().trim());
        } else {
            product.setTitle("Товар Ozon");
        }

        // Описание
        Element descElement = doc.selectFirst("[data-widget='webProductDescription'], .product-description, .tsBodyL");
        if (descElement != null) {
            String description = descElement.text().trim();
            if (description.length() > 2000) {
                description = description.substring(0, 1997) + "...";
            }
            product.setDescription(description);
        }

        // Цена
        Element priceElement = doc.selectFirst("[data-widget='webPrice'], .tsHeadline, .price");
        if (priceElement != null) {
            String priceText = priceElement.text().replaceAll("[^\\d,]", "").replace(",", ".");
            try {
                BigDecimal price = new BigDecimal(priceText);
                product.setPrice(price);
            } catch (NumberFormatException e) {
                log.warn("Не удалось распарсить цену: {}", priceText);
            }
        }

        product.setPublicationDate(LocalDateTime.now());
    }

    private void parseGeneric(Document doc, Product product) {
        // Универсальный парсинг
        Element titleElement = doc.selectFirst("h1, title");
        if (titleElement != null) {
            product.setTitle(titleElement.text().trim());
        } else {
            product.setTitle("Товар");
        }

        Element descElement = doc.selectFirst("meta[name=description], .description, p");
        if (descElement != null) {
            String description = descElement.text().trim();
            if (description.length() > 2000) {
                description = description.substring(0, 1997) + "...";
            }
            product.setDescription(description);
        }

        // Попытка найти цену в тексте
        Pattern pricePattern = Pattern.compile("(\\d+[,\\.]?\\d*)\\s*(руб|₽|RUB)");
        Matcher matcher = pricePattern.matcher(doc.text());
        if (matcher.find()) {
            try {
                String priceText = matcher.group(1).replace(",", ".");
                BigDecimal price = new BigDecimal(priceText);
                product.setPrice(price);
            } catch (NumberFormatException e) {
                log.warn("Не удалось распарсить цену из текста");
            }
        }

        product.setPublicationDate(LocalDateTime.now());
    }

    private String detectSource(String url) {
        if (url != null && url.contains("books.toscrape.com")) {
            return "booksToScrape";
        }
        if (url != null && url.contains("ozon")) {
            return "ozon";
        }
        return "unknown";
    }

    private Product createErrorProduct(String url) {
        Product product = new Product();
        product.setUrl(url);
        product.setTitle("Ошибка загрузки");
        product.setDescription("Не удалось загрузить страницу");
        product.setSource("error");
        product.setPublicationDate(LocalDateTime.now());
        return product;
    }
}
