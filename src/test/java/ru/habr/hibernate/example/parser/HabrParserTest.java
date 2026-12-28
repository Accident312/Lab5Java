package ru.habr.hibernate.example.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HabrParserTest {

    private HabrParser parser;
    private String htmlContent1;
    private String htmlContent2;

    @BeforeEach
    void setUp() throws IOException {


        Path path1 = Path.of("site1.html");

        htmlContent1 = Files.readString(path1);

    }

    @Test
    void testParseArticle_ValidHtml_ReturnsCorrectDto() {
        parser = new TestHabrParser(htmlContent1);
        List<ParsedPublicationDto> articles = parser.parseArticles();

        assertNotNull(articles);
        assertFalse(articles.isEmpty());

        ParsedPublicationDto article = articles.get(0);
        assertNotNull(article.title());
        assertNotNull(article.author());
        assertNotNull(article.publishedAt());
        assertFalse(article.categories().isEmpty());
    }

    @Test
    void testFirstArticle_ExactDataValidation() {
        parser = new TestHabrParser(htmlContent1);
        List<ParsedPublicationDto> articles = parser.parseArticles();
        assertFalse(articles.isEmpty(), "Парсер должен найти статьи в скачанном HTML");


        ParsedPublicationDto article = articles.get(0);


        assertEquals("Рак митохондрии и BDNF", article.title());


        assertEquals("X_ray_ml", article.author().nickname());


        assertEquals(6, article.readingTime());

        assertEquals(362, article.viewsCount());


        assertTrue(article.fullTextUrl().contains("/ru/articles/1125826/"));

        assertEquals(5, article.categories().size());

        List<String> slugs = article.categories().stream()
                .map(ParsedPublicationDto.ParsedCategoryDto::slug)
                .toList();

        assertTrue(slugs.contains("https://habr.com/ru/hubs/health"));
        assertTrue(slugs.contains("https://habr.com/ru/hubs/python"));
        assertTrue(slugs.contains("https://habr.com/ru/hubs/biology"));
        assertTrue(slugs.contains("https://habr.com/ru/hubs/Chemistry"));
        assertTrue(slugs.contains("https://habr.com/ru/hubs/biotech"));


        assertNotNull(article.previewText());
        assertTrue(article.previewText().contains("BDNF"));
        assertTrue(article.previewText().contains("93,2%"));
    }

}