package ru.habr.hibernate.example;

import org.hibernate.SessionFactory;
import org.junit.jupiter.api.*;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.repository.*;
import ru.habr.hibernate.example.service.EntityProcessor;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SchedulerTest {

    private ApplicationRunner runner;
    private SessionFactory sessionFactory;

    @BeforeAll
    void init() {
        sessionFactory = new org.hibernate.cfg.Configuration()
                .configure("hibernate.cfg.xml")
                .buildSessionFactory();
    }

    @AfterAll
    void cleanup() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    @Test
    void testSchedulerPeriodicity() throws InterruptedException {
        AtomicInteger count = new AtomicInteger(0);

        HabrParser countingParser = () -> {
            count.incrementAndGet();
            return List.of();
        };

        runner = createRunner(countingParser); // Интервал 1 секунда
        runner.start();

        Thread.sleep(3500);

        assertTrue(count.get() >= 3);

    }

    /**
     * Тест 2: Живучесть при сбоях.
     * Первый вызов падает, второй проходит.
     */
    @Test
    void testSchedulerResilienceOnError() throws InterruptedException {
        AtomicInteger successCount = new AtomicInteger(0);

        HabrParser flakyParser = () -> {
            if (successCount.get() == 0) {
                successCount.incrementAndGet();
                throw new RuntimeException("Simulated Parser Error");
            }
            successCount.incrementAndGet();
            return List.of();
        };

        runner = createRunner(flakyParser);
        runner.start();

        Thread.sleep(3500);


        assertTrue(successCount.get() >= 2);

    }
    
    private ApplicationRunner createRunner(HabrParser parser) {
        var mapper = new PublicationMapper();
        var authRepo = new AuthorRepository(sessionFactory);
        var catRepo = new CategoryRepository(sessionFactory);
        var proc = new EntityProcessor(authRepo, catRepo, mapper);
        var pubRepo = new PublicationRepository(sessionFactory);
        var syncService = new HabrSyncService(sessionFactory, pubRepo, proc);

        return new ApplicationRunner(sessionFactory, syncService, parser);
    }
}