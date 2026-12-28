package ru.habr.hibernate.example.parser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import ru.habr.hibernate.example.LoggerConfig;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RealHabrParser implements HabrParser {
    private static final Logger infoLogger = LoggerConfig.getInfoLogger(RealHabrParser.class);
    private static final Logger errorLogger = LoggerConfig.getErrorLogger(RealHabrParser.class);

    private static final String HABR_URL = "https://habr.com/ru/feed/";

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        infoLogger.info("Начало парсинга страницы: " + HABR_URL);
        List<ParsedPublicationDto> articles = new ArrayList<>();

        try {
            Document document = Jsoup.connect(HABR_URL)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .timeout(10000)
                    .get();

            if (document == null) {
                errorLogger.warning("Получен пустой документ");
                return articles;
            }

            Elements cards = document.select(".tm-articles-list__item");
            infoLogger.info("Найдено статей на странице: " + cards.size());

            for (Element card : cards) {
                try {
                    Element titleEl = card.selectFirst("a.tm-title__link > span");
                    if (titleEl == null) continue;

                    String title = titleEl.text().trim();
                    Element linkEl = card.selectFirst("a.tm-title__link");
                    String fullTextUrl = linkEl != null ? linkEl.attr("abs:href") : "";

                    Element authorEl = card.selectFirst("a.tm-user-info__username");
                    Document authorDoc = Jsoup.connect(authorEl.attr("abs:href"))
                            .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                            .timeout(10000)
                            .get();

                    BigDecimal rating = BigDecimal.ZERO;
                    int followers = 0;
                    Elements stats = authorDoc.select("div.stats-container.horizontal.stats div.stat");
                    for (Element stat : stats) {
                        Element label = stat.selectFirst("div.label");
                        Element counter = stat.selectFirst("div.counter");

                        if (label != null && counter != null) {
                            String labelText = label.text().trim();
                            String valueText = counter.text().trim();

                            if ("Рейтинг".equals(labelText)) {
                                // Заменяем запятую на точку для BigDecimal и убираем лишние символы
                                String cleanRating = valueText.replaceAll("[^0-9.,]", "").replace(",", ".");
                                try {
                                    rating = new BigDecimal(cleanRating);
                                } catch (NumberFormatException e) {
                                    errorLogger.warning("Не удалось распарсить рейтинг: " + valueText);
                                }
                            } else if ("Подписчики".equals(labelText)) {
                                String cleanFollowers = valueText.replaceAll("[^0-9]", "");
                                try {
                                    followers = Integer.parseInt(cleanFollowers);
                                } catch (NumberFormatException e) {
                                    errorLogger.warning("Не удалось распарсить подписчиков: " + valueText);
                                }
                            }
                        }
                    }
                    ParsedPublicationDto.ParsedAuthorDto authorDto = null;
                    if (authorEl != null) {
                        authorDto = new ParsedPublicationDto.ParsedAuthorDto(
                                authorEl.text().trim(),
                                authorEl.text().trim(),
                                rating,
                                followers
                        );
                    }

                    LocalDateTime publishedAt = LocalDateTime.now();
                    Element timeEl = card.selectFirst("time");
                    if (timeEl != null) {
                        String rawTime = timeEl.attr("datetime");
                        if (rawTime != null && !rawTime.isEmpty()) {
                            try {
                                publishedAt = LocalDateTime.parse(rawTime.substring(0, 19));
                            } catch (Exception e) {
                                publishedAt = parseRelativeTime(timeEl.text());
                            }
                        }
                    }

                    int viewsCount = 0;
                    Element viewsEl = card.selectFirst(".tm-icon-counter__value");
                    if (viewsEl != null) {
                        try {
                            viewsCount = Integer.parseInt(viewsEl.text().replaceAll("[^0-9]", ""));
                        } catch (NumberFormatException ignored) {}
                    }

                    List<ParsedPublicationDto.ParsedCategoryDto> categories = new ArrayList<>();
                    Elements hubElements = card.select("a.tm-publication-hub__link");
                    for (Element hub : hubElements) {
                        String href = hub.attr("href");

                        String slug = href.replaceAll("^/", "").replaceAll("/$", "").split("\\?")[0];
                        String catTitle = hub.text().trim();

                        if (!slug.isEmpty() && !catTitle.isEmpty()) {
                            categories.add(new ParsedPublicationDto.ParsedCategoryDto(slug, catTitle));
                        }
                    }

                    String previewText = "";
                    Element previewEl = card.selectFirst(".article-formatted-body");
                    if (previewEl != null) previewText = previewEl.text().trim();

                    String imageUrl = "";
                    Element imageEl = card.selectFirst(".lead-image");
                    if (imageEl != null) imageUrl = imageEl.attr("abs:src");

                    int readingTime = 0;
                    Element readTimeEl = card.selectFirst(".tm-article-reading-time__label");
                    if (readTimeEl != null) {
                        Matcher m = Pattern.compile("(\\d+)").matcher(readTimeEl.text());
                        if (m.find()) readingTime = Integer.parseInt(m.group(1));
                    }

                    articles.add(new ParsedPublicationDto(
                            title, publishedAt, readingTime, viewsCount,
                            previewText, imageUrl, fullTextUrl, authorDto, categories
                    ));

                } catch (Exception e) {
                    errorLogger.severe("Ошибка при обработке карточки: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            errorLogger.severe("Ошибка подключения к Habr: " + e.getMessage());
        }

        infoLogger.info("Парсинг завершен. Успешно обработано: " + articles.size());
        return articles;
    }

    private LocalDateTime parseRelativeTime(String text) {
        LocalDateTime now = LocalDateTime.now();
        text = text.toLowerCase().trim();
        if (text.contains("только что")) return now;

        Pattern p = Pattern.compile("(\\d+)");
        Matcher m = p.matcher(text);

        if (text.contains("минут") && m.find()) return now.minusMinutes(Long.parseLong(m.group(1)));
        if (text.contains("час") && m.find()) return now.minusHours(Long.parseLong(m.group(1)));
        if (text.contains("вчера")) return now.minusDays(1);

        return now;
    }
}