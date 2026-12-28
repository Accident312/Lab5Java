package ru.habr.hibernate.example;

import org.h2.tools.Server;
import org.hibernate.SessionFactory;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class ApplicationRunner {
    private final Logger infoLogger = LoggerConfig.getInfoLogger(ApplicationRunner.class);
    private final Logger errorLogger = LoggerConfig.getErrorLogger(ApplicationRunner.class);

    private final SessionFactory sessionFactory;
    private final HabrSyncService syncService;
    private final HabrParser parser;
    private ScheduledExecutorService scheduler;
    private Server webServer;

    public ApplicationRunner(SessionFactory sessionFactory,
                             HabrSyncService syncService,
                             HabrParser parser) {
        this.sessionFactory = sessionFactory;
        this.syncService = syncService;
        this.parser = parser;
    }

    public void start() {
        startH2Console();
        startScheduler();
        registerShutdownHook();
        infoLogger.info("Приложение успешно запущено");
    }

    private void startH2Console() {
        try {
            webServer = Server.createWebServer("-web", "-webAllowOthers", "-webPort", "8082").start();
            infoLogger.info("H2 Console доступна: " + webServer.getURL());
        } catch (SQLException e) {
            errorLogger.severe("Не удалось запустить H2 Console: " + e.getMessage());
        }
    }

    private void startScheduler() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        Runnable task = () -> {
            try {
                infoLogger.info("[" + LocalDateTime.now() + "] Начало цикла синхронизации...");
                var articles = parser.parseArticles();

                if (!articles.isEmpty()) {
                    syncService.saveOrUpdateArticles(articles);
                    infoLogger.info("[" + LocalDateTime.now() + "] Синхронизировано статей: " + articles.size());
                } else {
                    infoLogger.info("[" + LocalDateTime.now() + "] Новых данных не получено.");
                }
            } catch (Exception e) {
                errorLogger.severe("Ошибка в задаче синхронизации: " + e.getMessage());
                e.printStackTrace();
            }
        };

        scheduler.scheduleWithFixedDelay(task, 0, 10, TimeUnit.SECONDS);
        infoLogger.info("Планировщик запущен. Используется: " + parser.getClass().getSimpleName());
    }

    private void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            infoLogger.info("Получен сигнал остановки...");

            if (scheduler != null) {
                scheduler.shutdown();
                try {
                    if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                        scheduler.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    scheduler.shutdownNow();
                    Thread.currentThread().interrupt();
                }
            }

            if (sessionFactory != null && !sessionFactory.isClosed()) {
                sessionFactory.close();
            }

            if (webServer != null) {
                webServer.stop();
            }

            infoLogger.info("Ресурсы освобождены. Приложение остановлено.");
        }));
    }
}