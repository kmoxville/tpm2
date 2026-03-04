package com.parser.controller;

import com.parser.dto.ProductResponse;
import com.parser.model.Product;
import com.parser.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
public class ResultController {

    private static final Logger log = LoggerFactory.getLogger(ResultController.class);

    private final ProductRepository productRepository;

    @Autowired
    public ResultController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/answer")
    public ResponseEntity<?> getResults(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir) {

        try {
            Sort sort = createSort(sortBy, sortDir);
            Pageable pageable = PageRequest.of(page, size, sort);

            // Пагинация и сортировка в БД (без загрузки всех записей в память)
            Page<Product> productPage = productRepository.findAll(pageable);
            List<Product> pagedProducts = productPage.getContent();

            List<ProductResponse> responses = pagedProducts.stream()
                    .map(this::toResponse)
                    .collect(Collectors.toList());

            ResultPage resultPage = new ResultPage();
            resultPage.setContent(responses);
            resultPage.setTotalElements(productPage.getTotalElements());
            resultPage.setTotalPages(productPage.getTotalPages());
            resultPage.setCurrentPage(page);
            resultPage.setPageSize(size);

            return ResponseEntity.ok(resultPage);

        } catch (Exception e) {
            log.error("Ошибка при получении результатов", e);
            return ResponseEntity.internalServerError()
                    .body("Ошибка при получении результатов: " + e.getMessage());
        }
    }

    private Sort createSort(String sortBy, String sortDir) {
        if (sortBy == null || sortBy.isEmpty()) {
            return Sort.by(Sort.Direction.ASC, "id");
        }
        String property = "createdat".equalsIgnoreCase(sortBy) ? "createdAt" : sortBy;
        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(direction, property);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getTitle(),
                product.getDescription(),
                product.getPrice(),
                product.getUrl(),
                product.getPublicationDate(),
                product.getCreatedAt(),
                product.getSource()
        );
    }

    // Внутренний класс для ответа с пагинацией (геттеры/сеттеры явно — без зависимости от Lombok при mvn compile)
    private static class ResultPage {
        private List<ProductResponse> content;
        private long totalElements;
        private int totalPages;
        private int currentPage;
        private int pageSize;

        public List<ProductResponse> getContent() { return content; }
        public void setContent(List<ProductResponse> content) { this.content = content; }
        public long getTotalElements() { return totalElements; }
        public void setTotalElements(long totalElements) { this.totalElements = totalElements; }
        public int getTotalPages() { return totalPages; }
        public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
        public int getCurrentPage() { return currentPage; }
        public void setCurrentPage(int currentPage) { this.currentPage = currentPage; }
        public int getPageSize() { return pageSize; }
        public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    }
}
