package org.example.parser;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto;
import org.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import org.example.dto.ParsedPublicationDto.ParsedCategoryDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
public class MockHabrParser implements HabrParser {
    private int runNumber = 0;

    @Override
    public List<ParsedPublicationDto> parseArticles() {
        runNumber++;
        log.info("MockHabrParser: формирование тестовых данных, запуск №{}", runNumber);

        ParsedAuthorDto ivan = new ParsedAuthorDto(
                "ivan_dev", "Иван Петров", new BigDecimal("7.50"), 120 + runNumber);
        ParsedAuthorDto anna = new ParsedAuthorDto(
                "anna_code", "Анна Смирнова", new BigDecimal("9.10"), 450 + runNumber);

        ParsedCategoryDto java = new ParsedCategoryDto("java", "Java");
        ParsedCategoryDto databases = new ParsedCategoryDto("databases", "Базы данных");
        ParsedCategoryDto programming = new ParsedCategoryDto("programming", "Программирование");

        List<ParsedPublicationDto> articles = List.of(
                new ParsedPublicationDto(
                        "Знакомство с Hibernate",
                        LocalDateTime.of(2026, 12, 20, 10, 15),
                        7,
                        1000 + runNumber * 10,
                        "Разбираем основы ORM на простых примерах.",
                        "https://example.com/images/hibernate.png",
                        "https://example.com/articles/1",
                        ivan,
                        List.of(java, databases)),
                new ParsedPublicationDto(
                        "Встроенная база H2 для учебных проектов",
                        LocalDateTime.of(2026, 12, 22, 18, 40),
                        5,
                        500 + runNumber * 5,
                        "Как поднять БД в памяти и посмотреть её содержимое.",
                        null,
                        "https://example.com/articles/2",
                        anna,
                        List.of(databases)),

                new ParsedPublicationDto(
                        "Как писать equals и hashCode для сущностей",
                        LocalDateTime.of(2026, 12, 25, 9, 0),
                        10,
                        2000 + runNumber * 20,
                        "Типичные ошибки и способы их избежать.",
                        "https://example.com/images/equals.png",
                        "https://example.com/articles/3",
                        ivan,
                        List.of(java, programming)),

                new ParsedPublicationDto(
                        null,
                        LocalDateTime.of(2026, 12, 26, 12, 0),
                        3,
                        10,
                        "Статья без заголовка.",
                        null,
                        "https://example.com/articles/broken",
                        anna,
                        List.of(programming))
        );

        log.info("MockHabrParser: подготовлено статей: {}", articles.size());
        return articles;
    }
}