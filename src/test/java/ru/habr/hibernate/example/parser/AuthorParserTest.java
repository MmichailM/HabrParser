package ru.habr.hibernate.example.parser;

import org.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import org.example.parser.AuthorParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class AuthorParserTest {

    @Test
    void parsesAuthorProfile() {
        AuthorParser parser = new AuthorParser(url -> createProfile(
                "Иван Петров",
                "4,50",
                "1,2K"
        ));

        ParsedAuthorDto author = parser.loadAuthor("ivan");

        assertEquals("ivan", author.nickname());
        assertEquals("Иван Петров", author.name());
        assertEquals(new BigDecimal("4.50"), author.rating());
        assertEquals(1200, author.followersCount());
    }

    @Test
    void usesNicknameWhenNameIsMissing() {
        AuthorParser parser = new AuthorParser(url -> createProfile(
                "",
                "3.75",
                "250"
        ));

        ParsedAuthorDto author = parser.loadAuthor("ivan");

        assertEquals("ivan", author.name());
    }

    @Test
    void parsesMillionsInFollowersCount() {
        AuthorParser parser = new AuthorParser(url -> createProfile(
                "Иван Петров",
                "4.50",
                "1.5M"
        ));

        ParsedAuthorDto author = parser.loadAuthor("ivan");

        assertEquals(1_500_000, author.followersCount());
    }

    @Test
    void returnsNullStatisticsWhenTheyAreMissing() {
        AuthorParser parser = new AuthorParser(url -> Jsoup.parse(
                "<div class=\"title\"><span class=\"name\">Иван Петров</span></div>"
        ));

        ParsedAuthorDto author = parser.loadAuthor("ivan");

        assertEquals("Иван Петров", author.name());
        assertNull(author.rating());
        assertNull(author.followersCount());
    }

    @Test
    void returnsFallbackAuthorWhenProfileLoadingFails() {
        AuthorParser parser = new AuthorParser(url -> {
            throw new IOException("Ошибка загрузки");
        });

        ParsedAuthorDto author = parser.loadAuthor("ivan");

        assertEquals("ivan", author.nickname());
        assertEquals("ivan", author.name());
        assertNull(author.rating());
        assertNull(author.followersCount());
    }

    private Document createProfile(String name, String rating, String followers) {
        String html = """
                <div class="title">
                    <span class="name">%s</span>
                </div>
                <div class="stats">
                    <div class="stat">
                        <span class="label">Рейтинг</span>
                        <span class="counter">%s</span>
                    </div>
                    <div class="stat">
                        <span class="label">Подписчики</span>
                        <span class="counter">%s</span>
                    </div>
                </div>
                """.formatted(name, rating, followers);

        return Jsoup.parse(html);
    }
}
