
package org.example.parser;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto;
import org.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import org.example.dto.ParsedPublicationDto.ParsedCategoryDto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class JsoupHabrParser implements HabrParser {
    private static final String PAGE_URL = "https://habr.com/ru/all/page%d";
    private static final int START_PAGE = 1;
    private static final int END_PAGE = 50;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd, HH:mm");

    private final AuthorParser authorParser;
    private final Map<String, ParsedAuthorDto> authorCache = new HashMap<>();

    public JsoupHabrParser() {
        this(new AuthorParser());
    }

    public JsoupHabrParser(AuthorParser authorParser) {
        this.authorParser = authorParser;
    }

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        authorCache.clear();
        List<ParsedPublicationDto> articles = new ArrayList<>();

        for (int page = START_PAGE; page <= END_PAGE; page++) {
            String url = PAGE_URL.formatted(page);
            log.info("Обработка страницы {}", url);

            try {
                Document document = Jsoup.connect(url).timeout(30000).get();
                articles.addAll(parsePage(document));
            }

            catch (IOException e) {
                log.error("Не удалось загрузить страницу {}", url, e);
            }
        }

        return articles;
    }

    public List<ParsedPublicationDto> parsePage(Document document) {
        List<ParsedPublicationDto> articles = new ArrayList<>();
        Elements snippets = document.select(".article-snippet");

        if (snippets.isEmpty()) {
            log.warn("На странице {} не найдено публикаций, возможно изменилась вёрстка",
                    document.location());
        }

        for (Element snippet : snippets) {
            Element titleElement = snippet.selectFirst(".tm-title__link");
            String url = titleElement == null ? "" : titleElement.absUrl("href");

            try {
                if (url.isBlank()) {
                    log.warn("Публикация пропущена: не найдена ссылка на статью");
                    continue;
                }

                articles.add(parseSnippet(snippet, titleElement.text(), url));
            }

            catch (NullPointerException | NumberFormatException | DateTimeParseException e) {
                log.warn("Публикация пропущена ({}): не удалось разобрать элемент", url, e);
            }
        }

        log.info("Разобрано публикаций: {} из {}", articles.size(), snippets.size());
        return articles;
    }

    private ParsedPublicationDto parseSnippet(Element snippet, String title, String url) {
        String nickname = snippet.selectFirst(".tm-user-info__username").text();
        String date = snippet.selectFirst(".tm-article-datetime-published time").attr("title");
        String readingTime = snippet.selectFirst(".tm-article-reading-time__label").text().split(" ")[0];
        String views = snippet.selectFirst(".tm-icon-counter__value").attr("title");
        String preview = snippet.selectFirst(".article-formatted-body").text();

        Element image = snippet.selectFirst(".lead-image");
        String imageUrl = image == null || image.attr("src").isBlank()
                ? null
                : image.attr("src");

        ParsedAuthorDto author = authorCache.computeIfAbsent(
                nickname, authorParser::loadAuthor
        );

        List<ParsedCategoryDto> categories = snippet.select(".tm-publication-hub__link").stream()
                .map(this::parseCategory)
                .toList();

        return new ParsedPublicationDto(
                title,
                LocalDateTime.parse(date, DATE_FORMAT),
                Integer.parseInt(readingTime),
                Integer.parseInt(views),
                preview,
                imageUrl,
                url,
                author,
                categories
        );
    }

    private ParsedCategoryDto parseCategory(Element link) {
        String slug = link.attr("href")
                .replaceFirst("^.*/(?:hubs|companies)/([^/]+).*$", "$1");

        String title = link.text().replace("*", "").strip();

        return new ParsedCategoryDto(slug, title);
    }
}
