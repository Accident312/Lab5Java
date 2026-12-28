package ru.habr.hibernate.example.service;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Publication;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;
import ru.habr.hibernate.example.repository.PublicationRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HabrSyncServiceTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;

    @Mock private AuthorRepository authorRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private PublicationRepository publicationRepository;

    @Mock private EntityProcessor entityProcessor;

    @Spy private PublicationMapper mapper = new PublicationMapper();

    private HabrSyncService syncService;

    private ParsedPublicationDto dto;
    private Author mockAuthor;
    private Category mockCategory;
    private Publication mockPublication;

    @BeforeEach
    void setUp() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.beginTransaction()).thenReturn(transaction);

        syncService = new HabrSyncService(
                sessionFactory,
                publicationRepository,
                entityProcessor
        );

        var authorDto = new ParsedPublicationDto.ParsedAuthorDto(
                "nick", "Name", BigDecimal.ZERO, 0);
        var catDto = new ParsedPublicationDto.ParsedCategoryDto("slug", "Title");

        dto = new ParsedPublicationDto(
                "Article", LocalDateTime.now(), 1, 1,
                "text", "img", "http://url.com", authorDto, List.of(catDto));

        mockAuthor = new Author();
        mockAuthor.setNickname("nick");

        mockCategory = new Category();
        mockCategory.setSlug("slug");

        mockPublication = new Publication();
        mockPublication.setTitle("Article");

        when(entityProcessor.processAuthor(any(ParsedPublicationDto.class))).thenReturn(mockAuthor);
        when(entityProcessor.processCategories(any(ParsedPublicationDto.class)))
                .thenReturn(Set.of(mockCategory));
    }

    @Test
    void testSaveNewEntities_commitsTransaction() {

        when(publicationRepository.findByFullTextUrl("http://url.com"))
                .thenReturn(Optional.empty());

        List<ParsedPublicationDto> articles = List.of(dto);


        syncService.saveOrUpdateArticles(articles);


        verify(entityProcessor).processAuthor(any(ParsedPublicationDto.class));
        verify(entityProcessor).processCategories(any(ParsedPublicationDto.class));


        verify(publicationRepository).save(any(Publication.class));


        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    void testUpdateExistingArticle_noDuplicatesCreated() {

        when(publicationRepository.findByFullTextUrl("http://url.com"))
                .thenReturn(Optional.of(mockPublication));

        List<ParsedPublicationDto> articles = List.of(dto);


        syncService.saveOrUpdateArticles(articles);


        verify(entityProcessor).processAuthor(any(ParsedPublicationDto.class));
        verify(entityProcessor).processCategories(any(ParsedPublicationDto.class));


        verify(publicationRepository, never()).save(any());


        verify(transaction).commit();
    }

    @Test
    void testRollbackOnError_whenSaveFails() {
        when(transaction.isActive()).thenReturn(true);
        when(publicationRepository.findByFullTextUrl("http://url.com"))
                .thenReturn(Optional.empty());

        doThrow(new RuntimeException("DB Error"))
                .when(publicationRepository).save(any(Publication.class));


        List<ParsedPublicationDto> articles = List.of(dto);

        syncService.saveOrUpdateArticles(articles);

        verify(transaction).rollback();
        verify(transaction, never()).commit();
    }
}