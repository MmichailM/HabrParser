package ru.habr.hibernate.example.parser;

import org.example.dto.ParsedPublicationDto;
import org.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import org.example.parser.AuthorParser;
import org.example.parser.JsoupHabrParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsoupHabrParserTest {
    private JsoupHabrParser parser;

    @BeforeEach
    void setUp() {
        AuthorParser authorParser = new AuthorParser() {
            @Override
            public ParsedAuthorDto loadAuthor(String nickname) {
                return new ParsedAuthorDto(
                        nickname,
                        "Тестовый автор",
                        new BigDecimal("4.50"),
                        100
                );
            }
        };

        parser = new JsoupHabrParser(authorParser);
    }

    @Test
    void parsesFirstPage() throws IOException {
        List<ParsedPublicationDto> publications =
                parser.parsePage(loadPage("page1.html"));

        assertFalse(publications.isEmpty());

        ParsedPublicationDto publication = publications.getFirst();

        assertNotNull(publication.title());
        assertNotNull(publication.publishedAt());
        assertNotNull(publication.readingTime());
        assertNotNull(publication.viewsCount());
        assertNotNull(publication.previewText());
        assertNotNull(publication.fullTextUrl());
        assertNotNull(publication.author());
        assertNotNull(publication.categories());

        assertTrue(publication.readingTime() > 0);
        assertTrue(publication.viewsCount() >= 0);
        assertTrue(publication.fullTextUrl().startsWith("https://habr.com/"));

        assertEquals("Тестовый автор", publication.author().name());
        assertEquals(new BigDecimal("4.50"), publication.author().rating());
        assertEquals(100, publication.author().followersCount());
    }

    @Test
    void parsesAllThreePages() throws IOException {
        for (int page = 1; page <= 3; page++) {
            List<ParsedPublicationDto> publications =
                    parser.parsePage(loadPage("page" + page + ".html"));

            assertFalse(publications.isEmpty(),
                    "Страница " + page + " не содержит публикаций");

            assertTrue(publications.stream().allMatch(p ->
                    p.title() != null
                            && p.publishedAt() != null
                            && p.readingTime() != null
                            && p.viewsCount() != null
                            && p.fullTextUrl() != null
                            && p.author() != null
                            && p.categories() != null
            ));
        }
    }

    @Test
    void usesExactViewsCountFromTitleAttribute() throws IOException {
        List<ParsedPublicationDto> publications =
                parser.parsePage(loadPage("page1.html"));

        assertEquals(183, publications.getFirst().viewsCount());
    }

    @Test
    void parsesPublicationDate() throws IOException {
        List<ParsedPublicationDto> publications =
                parser.parsePage(loadPage("page1.html"));

        assertEquals(
                LocalDateTime.of(2026, 12, 28, 21, 10),
                publications.getFirst().publishedAt()
        );
    }

    @Test
    void returnsEmptyListWhenPageHasNoPublications() {
        Document document = Jsoup.parse(
                "<html><body></body></html>",
                "https://habr.com/ru/all/page1"
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertTrue(publications.isEmpty());
    }

    @Test
    void skipsPublicationWithoutTitleLink() {
        Document document = Jsoup.parse("""
                <article class="article-snippet">
                    <div class="article-formatted-body">Текст публикации</div>
                </article>
                """, "https://habr.com/ru/all/page1");

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertTrue(publications.isEmpty());
    }

    @Test
    void skipsPublicationWithInvalidDate() {
        Document document = createDocument(
                "неправильная дата",
                "5",
                "100",
                ""
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertTrue(publications.isEmpty());
    }

    @Test
    void skipsPublicationWithInvalidReadingTime() {
        Document document = createDocument(
                "2026-12-28, 21:10",
                "неизвестно",
                "100",
                ""
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertTrue(publications.isEmpty());
    }

    @Test
    void skipsPublicationWithInvalidViewsCount() {
        Document document = createDocument(
                "2026-12-28, 21:10",
                "5",
                "неизвестно",
                ""
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertTrue(publications.isEmpty());
    }

    @Test
    void skipsPublicationWhenAuthorIsMissing() {
        Document document = Jsoup.parse("""
                <article class="article-snippet">
                    <a class="tm-title__link" href="/ru/articles/123/">
                        Статья
                    </a>
                    <span class="tm-article-datetime-published">
                        <time title="2026-12-28, 21:10"></time>
                    </span>
                    <span class="tm-article-reading-time__label">5 мин</span>
                    <span class="tm-icon-counter__value" title="100"></span>
                    <div class="article-formatted-body">Текст</div>
                </article>
                """, "https://habr.com/ru/all/page1");

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertTrue(publications.isEmpty());
    }

    @Test
    void parsesCategories() {
        Document document = createDocument(
                "2026-12-28, 21:10",
                "5",
                "100",
                """
                <a class="tm-publication-hub__link" href="/ru/hubs/java/">
                    * Java
                </a>
                <a class="tm-publication-hub__link" href="/ru/companies/yandex/">
                    Яндекс
                </a>
                """
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertFalse(publications.isEmpty());

        ParsedPublicationDto publication = publications.getFirst();

        assertEquals(2, publication.categories().size());

        assertEquals("java", publication.categories().get(0).slug());
        assertEquals("Java", publication.categories().get(0).title());

        assertEquals("yandex", publication.categories().get(1).slug());
        assertEquals("Яндекс", publication.categories().get(1).title());
    }

    @Test
    void returnsNullImageUrlWhenImageIsMissing() {
        Document document = createDocument(
                "2026-12-28, 21:10",
                "5",
                "100",
                ""
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertFalse(publications.isEmpty());
        assertNull(publications.getFirst().imageUrl());
    }

    @Test
    void returnsNullImageUrlWhenImageHasNoSource() {
        Document document = createDocument(
                "2026-12-28, 21:10",
                "5",
                "100",
                "<img class=\"lead-image\" src=\"\">"
        );

        List<ParsedPublicationDto> publications = parser.parsePage(document);

        assertFalse(publications.isEmpty());
        assertNull(publications.getFirst().imageUrl());
    }

    private Document loadPage(String fileName) throws IOException {
        try (InputStream inputStream =
                     getClass().getResourceAsStream("/pages/" + fileName)) {

            assertNotNull(inputStream, "Не найден файл " + fileName);

            return Jsoup.parse(
                    inputStream,
                    "UTF-8",
                    "https://habr.com/ru/all/page1"
            );
        }
    }

    private Document createDocument(
            String date,
            String readingTime,
            String views,
            String additionalHtml
    ) {
        return Jsoup.parse("""
                <article class="article-snippet">
                    <a class="tm-title__link" href="/ru/articles/123/">
                        Тестовая статья
                    </a>
                    <span class="tm-user-info__username">test_author</span>
                    <span class="tm-article-datetime-published">
                        <time title="%s"></time>
                    </span>
                    <span class="tm-article-reading-time__label">%s мин</span>
                    <span class="tm-icon-counter__value" title="%s"></span>
                    <div class="article-formatted-body">Текст публикации</div>
                    %s
                </article>
                """.formatted(date, readingTime, views, additionalHtml),
                "https://habr.com/ru/all/page1"
        );
    }
}
