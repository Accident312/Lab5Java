package ru.habr.hibernate.example.integration;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.*;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Publication;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.*;
import ru.habr.hibernate.example.service.EntityProcessor;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class HabrSyncIntegrationTest {

    private SessionFactory sessionFactory;
    private HabrSyncService syncService;
    private PublicationRepository pubRepo;
    private AuthorRepository authorRepo;
    private CategoryRepository catRepo;

    @BeforeAll
    void init() {
        sessionFactory = new Configuration().configure("hibernate.cfg.xml").buildSessionFactory();

        PublicationMapper mapper = new PublicationMapper();
        AuthorRepository authRepo = new AuthorRepository(sessionFactory);
        CategoryRepository categoryRepo = new CategoryRepository(sessionFactory);
        EntityProcessor processor = new EntityProcessor(authRepo, categoryRepo, mapper);

        pubRepo = new PublicationRepository(sessionFactory);
        authorRepo = authRepo;
        catRepo = categoryRepo;

        syncService = new HabrSyncService(sessionFactory, pubRepo, processor);
    }

    @AfterAll
    void cleanup() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    /**
     * Вспомогательный метод для выполнения операций в транзакции.
     * Решает проблему "not valid without an active transaction".
     */
    private <T> T executeInTransaction(Function<Session, T> action) {
        Session session = sessionFactory.getCurrentSession();
        Transaction tx = session.beginTransaction();
        try {
            T result = action.apply(session);
            tx.commit();
            return result;
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        }
    }

    @Test
    void testInitialSave_noDuplicates() {
        var dto = createTestDto("author1", "cat1");
        syncService.saveOrUpdateArticles(List.of(dto));

        executeInTransaction(session -> {
            assertEquals(1, authorRepo.findAll().size());
            assertEquals(1, catRepo.findAll().size());
            assertEquals(1, pubRepo.findAll().size());

            Publication pub = pubRepo.findAll().get(0);
            assertNotNull(pub.getAuthor());
            assertFalse(pub.getCategories().isEmpty());
            return null;
        });
    }

    @Test
    void testRepeatedSync_updatesDataNoDuplicates() {
        var dto1 = createTestDto("author1", "cat1");
        syncService.saveOrUpdateArticles(List.of(dto1));

        long initialPubCount = executeInTransaction(s -> (long) pubRepo.findAll().size());
        long initialAuthCount = executeInTransaction(s -> (long) authorRepo.findAll().size());

        var dto2 = new ParsedPublicationDto(
                dto1.title(), dto1.publishedAt(), 10, 9999,
                dto1.previewText(), dto1.imageUrl(), dto1.fullTextUrl(),
                new ParsedPublicationDto.ParsedAuthorDto("author1", "Updated Name", BigDecimal.TEN, 500),
                dto1.categories()
        );

        syncService.saveOrUpdateArticles(List.of(dto2));

        executeInTransaction(session -> {
            assertEquals(initialPubCount, pubRepo.findAll().size());
            assertEquals(initialAuthCount, authorRepo.findAll().size());

            Author updatedAuthor = authorRepo.findByNickname("author1").orElseThrow();
            assertTrue(BigDecimal.TEN.compareTo(updatedAuthor.getRating()) == 0);
            assertEquals("Updated Name", updatedAuthor.getName());
            return null;
        });
    }

    @Test
    void testTransactionRollback_onInvalidData() {
        String longNick = "a".repeat(100);
        var badDto = new ParsedPublicationDto(
                "Bad Article", LocalDateTime.now(), 1, 1, "text", "img", "http://bad.com",
                new ParsedPublicationDto.ParsedAuthorDto(longNick, "Name", BigDecimal.ZERO, 0),
                List.of(new ParsedPublicationDto.ParsedCategoryDto("slug_bad", "Title"))
        );

        assertDoesNotThrow(() -> syncService.saveOrUpdateArticles(List.of(badDto)),
                "Сервис не должен падать при ошибке в одной статье");

        executeInTransaction(session -> {
            assertTrue(authorRepo.findByNickname(longNick).isEmpty(),
                    "Автор с невалидным никнеймом не должен быть сохранен");
            assertTrue(catRepo.findBySlug("slug_bad").isEmpty(),
                    "Категория из неудачной транзакции не должна быть сохранена");
            return null;
        });
    }

    @Test
    void testEntityEqualsAndHashCode_inHashSet() {
        Category cat1 = new Category();
        cat1.setSlug("java");
        cat1.setTitle("Java");

        Category cat2 = new Category();
        cat2.setSlug("java");
        cat2.setTitle("Java Programming");

        Set<Category> set = new java.util.HashSet<>();
        set.add(cat1);
        set.add(cat2);

        assertEquals(1, set.size(), "Категории с одинаковым slug должны считаться равными до сохранения");


        executeInTransaction(session -> {
            catRepo.save(cat1);
            assertNotNull(cat1.getId());
            return null;
        });

        set.add(cat1);
        assertEquals(1, set.size(), "Сохраненная сущность не должна дублироваться в сете");
    }

    private ParsedPublicationDto createTestDto(String nick, String catSlug) {
        return new ParsedPublicationDto(
                "Test Article " + System.currentTimeMillis(),
                LocalDateTime.now(), 5, 100, "Preview", "img.jpg",
                "http://habr.com/post/" + System.currentTimeMillis() + "/",
                new ParsedPublicationDto.ParsedAuthorDto(nick, "Name", BigDecimal.valueOf(4.5), 100),
                List.of(new ParsedPublicationDto.ParsedCategoryDto(catSlug, "Category Title"))
        );
    }
}