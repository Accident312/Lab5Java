package ru.habr.hibernate.example.parser;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;


public class MockHabrParser implements HabrParser {

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        var author = new ParsedPublicationDto.ParsedAuthorDto(
                "mock_user",
                "Тестовый Автор",
                new BigDecimal("4.50"),
                500
        );

        var categories = List.of(
                new ParsedPublicationDto.ParsedCategoryDto("java", "Java"),
                new ParsedPublicationDto.ParsedCategoryDto("devops", "DevOps")
        );

        return List.of(
                new ParsedPublicationDto(
                        "[MOCK] Тестовая статья о Hibernate ORM",
                        LocalDateTime.now(),
                        10,           // время чтения (мин)
                        2500,         // просмотры
                        "Это тестовое превью статьи для проверки синхронизации...",
                        "https://habr.com/img/mock.jpg",
                        "https://habr.com/ru/post/test-mock/",
                        author,
                        categories
                )
        );
    }
}