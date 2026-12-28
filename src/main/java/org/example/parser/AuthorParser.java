package org.example.parser;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.math.BigDecimal;

@Slf4j
public class AuthorParser {
    private static final String PROFILE_URL = "https://habr.com/ru/users/%s/";

    private final ProfileLoader profileLoader;

    public AuthorParser() {
        this(url -> Jsoup.connect(url).timeout(30000).get());
    }

    public AuthorParser(ProfileLoader profileLoader) {
        this.profileLoader = profileLoader;
    }

    public ParsedAuthorDto loadAuthor(String nickname) {
        String url = PROFILE_URL.formatted(nickname);
        log.debug("Загрузка профиля: {}", url);

        try {
            Document page = profileLoader.load(url);

            BigDecimal rating = parseNumber(findStat(page, "Рейтинг"));
            BigDecimal followers = parseNumber(findStat(page, "Подписчики"));

            if (rating == null || followers == null) {
                log.warn("В профиле {} найдены не все данные", nickname);
            }

            Element nameElement = page.selectFirst("div.title > span.name");
            String name = nameElement == null || nameElement.text().isBlank()
                    ? nickname
                    : nameElement.text();

            log.debug("Профиль {}: элемент имени {}, name = {}",
                    nickname, nameElement == null ? "не найден" : "найден", name);

            return new ParsedAuthorDto(
                    nickname,
                    name,
                    rating,
                    followers == null ? null : followers.intValue()
            );
        }

        catch (IOException | NumberFormatException e) {
            log.warn("Не удалось получить данные профиля {}", nickname, e);
            return new ParsedAuthorDto(nickname, nickname, null, null);
        }
    }

    private String findStat(Document page, String label) {
        for (Element stat : page.select(".stats .stat")) {
            Element labelElement = stat.selectFirst(".label");
            Element counter = stat.selectFirst(".counter");

            if (labelElement != null && counter != null && labelElement.text().equals(label)) {
                return counter.text();
            }
        }

        return null;
    }

    private BigDecimal parseNumber(String text) {
        if (text == null) {
            return null;
        }

        String value = text.replaceAll("[\\s\\u00A0+]", "")
                .replace(',', '.')
                .replace('−', '-')
                .toUpperCase();

        int multiplier = 1;

        if (value.endsWith("K") || value.endsWith("К")) {
            multiplier = 1000;
        }

        else if (value.endsWith("M") || value.endsWith("М")) {
            multiplier = 1000000;
        }

        if (multiplier != 1) {
            value = value.substring(0, value.length() - 1);
        }

        return new BigDecimal(value).multiply(BigDecimal.valueOf(multiplier));
    }

    @FunctionalInterface
    public interface ProfileLoader {
        Document load(String url) throws IOException;
    }
}
