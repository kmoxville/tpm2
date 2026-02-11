package com.parser.controller;

import com.parser.dto.ProductResponse;
import com.parser.model.Product;
import com.parser.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
@Slf4j
public class ResultController {

    private final ProductRepository productRepository;

    @GetMapping("/answer")
    public ResponseEntity<?> getResults(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false, defaultValue = "asc") String sortDir) {

        try {
            // Определяем сортировку
            Sort sort = createSort(sortBy, sortDir);
            Pageable pageable = PageRequest.of(page, size, sort);

            // Получаем все продукты из БД
            List<Product> allProducts = productRepository.findAll();

            // Используем parallelStream для сортировки и фильтрации
            List<Product> sortedProducts = allProducts.parallelStream()
                    .sorted((p1, p2) -> {
                        if (sortBy != null) {
                            switch (sortBy.toLowerCase()) {
                                case "price":
                                    if (p1.getPrice() == null && p2.getPrice() == null) return 0;
                                    if (p1.getPrice() == null) return 1;
                                    if (p2.getPrice() == null) return -1;
                                    int priceCompare = p1.getPrice().compareTo(p2.getPrice());
                                    return "desc".equalsIgnoreCase(sortDir) ? -priceCompare : priceCompare;
                                case "title":
                                    String t1 = p1.getTitle() != null ? p1.getTitle() : "";
                                    String t2 = p2.getTitle() != null ? p2.getTitle() : "";
                                    int titleCompare = t1.compareToIgnoreCase(t2);
                                    return "desc".equalsIgnoreCase(sortDir) ? -titleCompare : titleCompare;
                                case "createdat":
                                    int dateCompare = p1.getCreatedAt().compareTo(p2.getCreatedAt());
                                    return "desc".equalsIgnoreCase(sortDir) ? -dateCompare : dateCompare;
                                default:
                                    return 0;
                            }
                        }
                        return 0;
                    })
                    .collect(Collectors.toList());

            // Применяем пагинацию
            int start = page * size;
            int end = Math.min(start + size, sortedProducts.size());
            List<Product> pagedProducts = start < sortedProducts.size() 
                    ? sortedProducts.subList(start, end) 
                    : List.of();

            // Преобразуем в DTO
            List<ProductResponse> responses = pagedProducts.parallelStream()
                    .map(this::toResponse)
                    .collect(Collectors.toList());

            // Создаем объект ответа с метаданными
            ResultPage resultPage = new ResultPage();
            resultPage.setContent(responses);
            resultPage.setTotalElements(sortedProducts.size());
            resultPage.setTotalPages((int) Math.ceil((double) sortedProducts.size() / size));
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

        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) 
                ? Sort.Direction.DESC 
                : Sort.Direction.ASC;

        return Sort.by(direction, sortBy);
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

    // Внутренний класс для ответа с пагинацией
    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    private static class ResultPage {
        private List<ProductResponse> content;
        private long totalElements;
        private int totalPages;
        private int currentPage;
        private int pageSize;
    }
}
