package ru.habr.hibernate.example.integration;

import org.example.dto.ParsedPublicationDto;
import org.example.entity.Author;
import org.example.entity.Info;
import org.example.entity.Publication;
import org.example.mapper.PublicationMapper;
import org.example.repository.AuthorRepository;
import org.example.repository.CategoryRepository;
import org.example.repository.PublicationRepository;
import org.example.service.HabrSyncService;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HabrSyncIntegrationTest {

    private static SessionFactory sessionFactory;
    private static HabrSyncService syncService;

    @BeforeAll
    static void setUp() {
        sessionFactory = new Configuration()
                .configure("hibernate.cfg.xml")
                .buildSessionFactory();

        AuthorRepository authorRepository =
                new AuthorRepository(sessionFactory);

        CategoryRepository categoryRepository =
                new CategoryRepository(sessionFactory);

        PublicationRepository publicationRepository =
                new PublicationRepository(sessionFactory);

        PublicationMapper publicationMapper = new PublicationMapper();

        syncService = new HabrSyncService(
                sessionFactory,
                authorRepository,
                categoryRepository,
                publicationRepository,
                publicationMapper
        );
    }

    @BeforeEach
    void cleanDatabase() {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();

            session.createMutationQuery("delete from Info").executeUpdate();
            session.createMutationQuery("delete from Publication").executeUpdate();
            session.createMutationQuery("delete from Category").executeUpdate();
            session.createMutationQuery("delete from Author").executeUpdate();

            transaction.commit();
        }
    }

    @AfterAll
    static void tearDown() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @Test
    @DisplayName("Insert: статьи сохраняются без дублирования общих авторов и категорий")
    void doesNotCreateDuplicateAuthorsAndCategories() {
        ParsedPublicationDto first = createDto(
                "Первая статья",
                "https://habr.com/first",
                100,
                "shared-author",
                "java"
        );

        ParsedPublicationDto second = createDto(
                "Вторая статья",
                "https://habr.com/second",
                200,
                "shared-author",
                "java"
        );

        syncService.saveOrUpdateArticles(List.of(first, second));

        try (Session session = sessionFactory.openSession()) {
            Long authorsCount = session.createQuery(
                            "select count(a) from Author a where a.nickname = :nickname",
                            Long.class
                    ).setParameter("nickname", "shared-author")
                    .getSingleResult();

            Long categoriesCount = session.createQuery(
                            "select count(c) from Category c where c.slug = :slug",
                            Long.class
                    ).setParameter("slug", "java")
                    .getSingleResult();

            Long publicationsCount = session.createQuery(
                    "select count(p) from Publication p",
                    Long.class
            ).getSingleResult();

            assertEquals(1L, authorsCount);
            assertEquals(1L, categoriesCount);
            assertEquals(2L, publicationsCount);
        }
    }

    @Test
    @DisplayName("Update: повторная синхронизация обновляет просмотры и рейтинг без дубликатов")
    void updatesExistingPublication() {
        ParsedPublicationDto first = createDto(
                "Тестовая статья",
                "https://habr.com/update-test",
                100,
                "update-author",
                "update-category"
        );

        syncService.saveOrUpdateArticles(List.of(first));

        ParsedPublicationDto updated = new ParsedPublicationDto(
                "Тестовая статья",
                LocalDateTime.now(),
                10,
                900,
                "Обновлённый текст",
                "https://habr.com/new-image",
                "https://habr.com/update-test",
                new ParsedPublicationDto.ParsedAuthorDto(
                        "update-author",
                        "Тестовый автор",
                        new BigDecimal("4.90"),
                        500
                ),
                List.of(
                        new ParsedPublicationDto.ParsedCategoryDto(
                                "update-category",
                                "Java"
                        )
                )
        );

        syncService.saveOrUpdateArticles(List.of(updated));

        try (Session session = sessionFactory.openSession()) {
            Publication publication = session.createQuery(
                            "select p from Publication p " +
                                    "join fetch p.info " +
                                    "join fetch p.author " +
                                    "left join fetch p.categories " +
                                    "where p.info.fullTextUrl = :url",
                            Publication.class
                    ).setParameter("url", "https://habr.com/update-test")
                    .getSingleResult();

            assertEquals(900, publication.getViewsCount());
            assertEquals("Обновлённый текст", publication.getPreviewText());
            assertEquals(
                    0,
                    new BigDecimal("4.90").compareTo(
                            publication.getAuthor().getRating()
                    )
            );

            Long publicationsCount = session.createQuery(
                            "select count(p) from Publication p " +
                                    "where p.info.fullTextUrl = :url",
                            Long.class
                    ).setParameter("url", "https://habr.com/update-test")
                    .getSingleResult();

            assertEquals(1L, publicationsCount);
        }
    }

    @Test
    @DisplayName("Rollback: некорректные данные не оставляют осиротевших записей")
    void rollsBackTransactionWhenPublicationIsInvalid() {
        ParsedPublicationDto invalid = new ParsedPublicationDto(
                null,
                LocalDateTime.now(),
                10,
                100,
                "Текст",
                null,
                "https://habr.com/invalid",
                new ParsedPublicationDto.ParsedAuthorDto(
                        "invalid-author",
                        "Автор",
                        new BigDecimal("4.50"),
                        100
                ),
                List.of(
                        new ParsedPublicationDto.ParsedCategoryDto(
                                "invalid-category",
                                "Категория"
                        )
                )
        );

        syncService.saveOrUpdateArticles(List.of(invalid));

        try (Session session = sessionFactory.openSession()) {
            Long authorsCount = session.createQuery(
                            "select count(a) from Author a " +
                                    "where a.nickname = :nickname",
                            Long.class
                    ).setParameter("nickname", "invalid-author")
                    .getSingleResult();

            Long categoriesCount = session.createQuery(
                            "select count(c) from Category c " +
                                    "where c.slug = :slug",
                            Long.class
                    ).setParameter("slug", "invalid-category")
                    .getSingleResult();

            Long publicationsCount = session.createQuery(
                    "select count(p) from Publication p",
                    Long.class)
                    .getSingleResult();

            assertEquals(0L, authorsCount);
            assertEquals(0L, categoriesCount);
            assertEquals(0L, publicationsCount);
        }
    }

    private ParsedPublicationDto createDto(
            String title,
            String url,
            int views,
            String authorNickname,
            String categorySlug
    ) {
        return new ParsedPublicationDto(
                title,
                LocalDateTime.now(),
                10,
                views,
                "Текст статьи",
                "https://habr.com/image.jpg",
                url,
                new ParsedPublicationDto.ParsedAuthorDto(
                        authorNickname,
                        "Тестовый автор",
                        new BigDecimal("4.50"),
                        100
                ),
                List.of(
                        new ParsedPublicationDto.ParsedCategoryDto(
                                categorySlug,
                                "Java"
                        )
                )
        );
    }
}
