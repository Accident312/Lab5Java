package ru.habr.hibernate.example.service;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import ru.habr.hibernate.example.LoggerConfig;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.PublicationRepository;

import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

public class HabrSyncService {
    private final Logger infoLogger = LoggerConfig.getInfoLogger(HabrSyncService.class);
    private final Logger errorLogger = LoggerConfig.getErrorLogger(HabrSyncService.class);

    private final SessionFactory sessionFactory;
    private final PublicationRepository publicationRepository;
    private final EntityProcessor entityProcessor;
    private final PublicationMapper mapper;

    public HabrSyncService(SessionFactory sessionFactory,
                           PublicationRepository publicationRepository,
                           EntityProcessor entityProcessor) {
        this.sessionFactory = sessionFactory;
        this.publicationRepository = publicationRepository;
        this.entityProcessor = entityProcessor;
        this.mapper = new PublicationMapper();
    }

    public void saveOrUpdateArticles(List<ParsedPublicationDto> articles) {
        if (articles == null || articles.isEmpty()) {
            infoLogger.info("Нет данных для синхронизации.");
            return;
        }

        int success = 0, fail = 0;
        for (ParsedPublicationDto dto : articles) {
            try {
                saveOrUpdateSingleArticle(dto);
                success++;
            } catch (Exception e) {
                fail++;
                errorLogger.severe("Ошибка при обработке статьи [" + dto.fullTextUrl() + "]: " + e.getMessage());
            }
        }
        infoLogger.info("Итог синхронизации: Успешно=" + success + ", Ошибок=" + fail);
    }

    private void saveOrUpdateSingleArticle(ParsedPublicationDto dto) {
        Session session = sessionFactory.getCurrentSession();
        Transaction transaction = session.beginTransaction();

        try {
            Author author = entityProcessor.processAuthor(dto);
            Set<Category> categories = entityProcessor.processCategories(dto);

            publicationRepository.findByFullTextUrl(dto.fullTextUrl())
                    .ifPresentOrElse(
                            existing -> {
                                mapper.updatePublicationEntity(existing, dto, author, categories);
                                infoLogger.fine("Обновлена статья: " + dto.title());
                            },
                            () -> {
                                var newPub = mapper.toPublicationEntity(dto, author, categories);
                                publicationRepository.save(newPub);
                                infoLogger.fine("Сохранена новая статья: " + dto.title());
                            }
                    );

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            errorLogger.severe("Транзакция отменена для [" + dto.fullTextUrl() + "]: " + e.getMessage());
            throw e;
        }
    }
}