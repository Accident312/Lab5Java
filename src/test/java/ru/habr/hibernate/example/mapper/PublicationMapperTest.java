package ru.habr.hibernate.example.mapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PublicationMapperTest {

    private PublicationMapper mapper;
    private ParsedPublicationDto dto;
    private Author author;
    private Set<Category> categories;

    @BeforeEach
    void setUp() {
        mapper = new PublicationMapper();


        var authorDto = new ParsedPublicationDto.ParsedAuthorDto(
                "test_nick", "Test Name", BigDecimal.valueOf(4.5), 100);

        var catDto = new ParsedPublicationDto.ParsedCategoryDto("java", "Java");

        dto = new ParsedPublicationDto(
                "Test Title", LocalDateTime.now(), 5, 1000,
                "Preview text", "http://img.jpg", "http://full.url",
                authorDto, List.of(catDto));

        author = new Author();
        author.setId(1L);
        author.setNickname("test_nick");

        Category category = new Category();
        category.setId(1L);
        category.setSlug("java");
        categories = Set.of(category);
    }

    @Test
    void testToPublicationEntity_createsCorrectBidirectionalLinks() {

        Publication publication = mapper.toPublicationEntity(dto, author, categories);

        assertNotNull(publication);
        assertEquals("Test Title", publication.getTitle());
        assertSame(author, publication.getAuthor());
        assertTrue(publication.getCategories().contains(categories.iterator().next()));

        Info info = publication.getInfo();
        assertNotNull(info);
        assertEquals("http://full.url", info.getFullTextUrl());
        assertSame(publication, info.getPublication());
    }

    @Test
    void testUpdatePublicationEntity_preservesPrimaryKeyAndUpdatesFields() {
        Publication existingPub = new Publication();
        existingPub.setId(999L);
        existingPub.setTitle("Old Title");

        Info oldInfo = new Info();
        oldInfo.setId(888L);
        oldInfo.setFullTextUrl("http://old.url");
        existingPub.setInfo(oldInfo);

        mapper.updatePublicationEntity(existingPub, dto, author, categories);

        assertEquals(999L, existingPub.getId());
        assertEquals("Test Title", existingPub.getTitle());
        assertEquals("http://full.url", existingPub.getInfo().getFullTextUrl());
        assertEquals(5, existingPub.getReadingTime());
        assertTrue(existingPub.getCategories().stream()
                .anyMatch(c -> "java".equals(c.getSlug())));
    }
}