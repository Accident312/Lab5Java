package ru.habr.hibernate.example;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.parser.RealHabrParser;
import ru.habr.hibernate.example.repository.*;
import ru.habr.hibernate.example.service.EntityProcessor;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.util.logging.Logger;

public class Main {
    public static void main(String[] args) {
        LoggerConfig.init();

        Logger logger = LoggerConfig.getInfoLogger(Main.class);
        logger.info("Запуск приложения HabrSync");

        SessionFactory sessionFactory = new Configuration().configure().buildSessionFactory();

        AuthorRepository authorRepo = new AuthorRepository(sessionFactory);
        CategoryRepository catRepo = new CategoryRepository(sessionFactory);
        PublicationRepository pubRepo = new PublicationRepository(sessionFactory);
        PublicationMapper mapper = new PublicationMapper();

        EntityProcessor processor = new EntityProcessor(authorRepo, catRepo, mapper);
        HabrSyncService syncService = new HabrSyncService(sessionFactory, pubRepo, processor);

        RealHabrParser parser = new RealHabrParser();

        ApplicationRunner runner = new ApplicationRunner(sessionFactory, syncService, parser);
        runner.start();
    }
}