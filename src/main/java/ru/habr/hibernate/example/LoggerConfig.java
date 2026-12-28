package ru.habr.hibernate.example;

import java.io.IOException;
import java.util.logging.*;

public class LoggerConfig {

    public static void init() {
        try {

            Logger rootLogger = Logger.getLogger("");

            FileHandler infoHandler = new FileHandler("info.log", true);
            infoHandler.setFormatter(new SimpleFormatter() {
                @Override
                public String format(LogRecord record) {
                    if (record.getLevel().intValue() >= Level.WARNING.intValue()) return "";
                    return String.format("[%s] %s: %s%n",
                            record.getLevel(), record.getLoggerName(), record.getMessage());
                }
            });
            infoHandler.setLevel(Level.INFO);


            FileHandler errorHandler = new FileHandler("error.log", true);
            errorHandler.setFormatter(new SimpleFormatter() {
                @Override
                public String format(LogRecord record) {
                    if (record.getLevel().intValue() < Level.WARNING.intValue()) return "";
                    return String.format("[%s] %s: %s - %s%n",
                            record.getLevel(), record.getLoggerName(), record.getMessage(),
                            record.getThrown() != null ? record.getThrown().getMessage() : "");
                }
            });
            errorHandler.setLevel(Level.WARNING);


            rootLogger.addHandler(infoHandler);
            rootLogger.addHandler(errorHandler);
            rootLogger.setLevel(Level.ALL);

        } catch (IOException e) {
            System.err.println("Ошибка настройки логов: " + e.getMessage());
        }
    }
    public static Logger getInfoLogger(Class<?> clazz) {
        return Logger.getLogger(clazz.getName() + ".info");
    }

    public static Logger getErrorLogger(Class<?> clazz) {
        return Logger.getLogger(clazz.getName() + ".error");
    }
}