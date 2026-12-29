package ru.habr.hibernate.example.mapper;

import org.example.dto.ParsedPublicationDto;
import org.example.entity.Author;
import org.example.entity.Category;
import org.example.entity.Info;
import org.example.entity.Publication;
import org.example.mapper.PublicationMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PublicationMapperTest {
    private final PublicationMapper mapper = new PublicationMapper();

    @Test
    @DisplayName("Маппер: создание Publication с двусторонними связями")
    void toPublicationEntityCreatesPublicationWithBidirectionalRelations() {
        Author author = new Author();
        author.setNickname("test_author");
        author.setName("Тестовый автор");

        Category category = new Category();
        category.setSlug("java");
        category.setTitle("Java");

        ParsedPublicationDto dto = createDto(
                "Новая публикация",
                1250,
                "https://habr.com/ru/articles/1/",
                new ParsedPublicationDto.ParsedAuthorDto(
                        "test_author", "Тестовый автор", new BigDecimal("8.50"), 100),
                Set.of(new ParsedPublicationDto.ParsedCategoryDto("java", "Java"))
        );

        Publication publication = mapper.toPublicationEntity(dto, author, Set.of(category));

        assertEquals(dto.title(), publication.getTitle());
        assertEquals(dto.viewsCount(), publication.getViewsCount());
        assertSame(author, publication.getAuthor());
        assertTrue(author.getPublications().contains(publication));
        assertTrue(publication.getCategories().contains(category));
        assertTrue(category.getPublications().contains(publication));
        assertNotNull(publication.getInfo());
        assertSame(publication, publication.getInfo().getPublication());
        assertEquals(dto.imageUrl(), publication.getInfo().getImageUrl());
        assertEquals(dto.fullTextUrl(), publication.getInfo().getFullTextUrl());
    }

    @Test
    @DisplayName("Маппер: обновление статьи без потери первичного ключа")
    void updatePublicationEntityChangesFieldsWithoutLosingId() {
        Author oldAuthor = new Author();
        oldAuthor.setNickname("old_author");
        oldAuthor.setName("Старый автор");

        Author newAuthor = new Author();
        newAuthor.setNickname("new_author");
        newAuthor.setName("Новый автор");

        Category oldCategory = new Category();
        oldCategory.setSlug("old");
        oldCategory.setTitle("Старая категория");

        Category newCategory = new Category();
        newCategory.setSlug("java");
        newCategory.setTitle("Java");

        Publication publication = new Publication();
        publication.setId(42L);
        publication.setTitle("Старое название");
        publication.setAuthor(oldAuthor);
        publication.addCategory(oldCategory);
        Info info = new Info();
        publication.setInfo(info);

        ParsedPublicationDto dto = createDto(
                "Обновлённая публикация",
                2500,
                "https://habr.com/ru/articles/42/",
                new ParsedPublicationDto.ParsedAuthorDto(
                        "new_author", "Новый автор", new BigDecimal("9.10"), 250),
                Set.of(new ParsedPublicationDto.ParsedCategoryDto("java", "Java"))
        );

        mapper.updatePublicationEntity(publication, dto, newAuthor, Set.of(newCategory));

        assertEquals(42L, publication.getId());
        assertEquals("Обновлённая публикация", publication.getTitle());
        assertEquals(2500, publication.getViewsCount());
        assertSame(newAuthor, publication.getAuthor());
        assertTrue(newAuthor.getPublications().contains(publication));
        assertTrue(publication.getCategories().contains(newCategory));
        assertTrue(newCategory.getPublications().contains(publication));
        assertSame(info, publication.getInfo());
        assertSame(publication, info.getPublication());
        assertEquals(dto.fullTextUrl(), info.getFullTextUrl());
    }

    private ParsedPublicationDto createDto(
            String title,
            int views,
            String url,
            ParsedPublicationDto.ParsedAuthorDto author,
            Set<ParsedPublicationDto.ParsedCategoryDto> categories
    ) {
        return new ParsedPublicationDto(
                title,
                LocalDateTime.of(2026, 12, 20, 10, 15),
                7,
                views,
                "Текст публикации",
                "https://habr.com/images/test.png",
                url,
                author,
                categories.stream().toList()
        );
    }
}