package ru.habr.hibernate.example.service;

import org.example.dto.ParsedPublicationDto;
import org.example.entity.Author;
import org.example.entity.Category;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HabrSyncServiceTest {
    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;

    @Mock private AuthorRepository authorRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private PublicationRepository publicationRepository;

    @Spy private PublicationMapper publicationMapper = new PublicationMapper();

    private HabrSyncService syncService;

    @BeforeEach
    void setUp() {
        when(sessionFactory.getCurrentSession()).thenReturn(session);
        when(session.beginTransaction()).thenReturn(transaction);
        syncService = new HabrSyncService(
                sessionFactory,
                authorRepository,
                categoryRepository,
                publicationRepository,
                publicationMapper
        );
    }

    @Test
    @DisplayName("Сервис: новые сущности сохраняются, транзакция фиксируется")
    void savesNewEntitiesAndCommitsTransaction() {
        ParsedPublicationDto dto = createDto(100, "https://habr.com/ru/articles/1/");

        when(authorRepository.findByNickname("test_author")).thenReturn(Optional.empty());
        when(authorRepository.save(any(Author.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(categoryRepository.findBySlug("java")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(publicationRepository.findByFullTextUrl(dto.fullTextUrl())).thenReturn(Optional.empty());

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(authorRepository).save(any(Author.class));
        verify(categoryRepository).save(any(Category.class));

        ArgumentCaptor<Publication> publicationCaptor = ArgumentCaptor.forClass(Publication.class);
        verify(publicationRepository).save(publicationCaptor.capture());

        assertEquals(dto.title(), publicationCaptor.getValue().getTitle());
        assertEquals(dto.viewsCount(), publicationCaptor.getValue().getViewsCount());

        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    @DisplayName("Сервис: существующая статья обновляется без создания дубликатов")
    void updatesExistingPublicationWithoutCreatingDuplicates() {
        ParsedPublicationDto dto = createDto(900, "https://habr.com/ru/articles/2/");

        Author author = new Author();
        author.setNickname("test_author");
        author.setName("Старое имя");

        Category category = new Category();
        category.setSlug("java");
        category.setTitle("Старое название");

        Publication publication = new Publication();
        publication.setId(77L);
        publication.setTitle("Старое название публикации");
        publication.setAuthor(author);
        publication.addCategory(category);
        publication.setInfo(new Info());

        when(authorRepository.findByNickname("test_author")).thenReturn(Optional.of(author));
        when(categoryRepository.findBySlug("java")).thenReturn(Optional.of(category));
        when(publicationRepository.findByFullTextUrl(dto.fullTextUrl()))
                .thenReturn(Optional.of(publication));

        syncService.saveOrUpdateArticles(List.of(dto));

        assertEquals(77L, publication.getId());
        assertEquals(dto.title(), publication.getTitle());
        assertEquals(900, publication.getViewsCount());
        assertEquals("Новое имя", author.getName());
        verify(authorRepository, never()).save(any());
        verify(categoryRepository, never()).save(any());
        verify(publicationRepository, never()).save(any());
        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    @Test
    @DisplayName("Сервис: при ошибке сохранения выполняется rollback")
    void rollsBackTransactionWhenSavingPublicationFails() {
        ParsedPublicationDto dto = createDto(100, "https://habr.com/ru/articles/3/");

        when(authorRepository.findByNickname("test_author")).thenReturn(Optional.empty());
        when(authorRepository.save(any(Author.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(categoryRepository.findBySlug("java")).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(publicationRepository.findByFullTextUrl(dto.fullTextUrl())).thenReturn(Optional.empty());
        when(transaction.isActive()).thenReturn(true);
        doThrow(new RuntimeException("Ошибка сохранения"))
                .when(publicationRepository).save(any(Publication.class));

        syncService.saveOrUpdateArticles(List.of(dto));

        verify(transaction).rollback();
        verify(transaction, never()).commit();
    }

    private ParsedPublicationDto createDto(int views, String url) {
        return new ParsedPublicationDto(
                "Тестовая публикация",
                LocalDateTime.of(2026, 12, 20, 10, 15),
                7,
                views,
                "Текст публикации",
                "https://habr.com/images/test.png",
                url,
                new ParsedPublicationDto.ParsedAuthorDto(
                        "test_author", "Новое имя", new BigDecimal("8.50"), 150),
                List.of(new ParsedPublicationDto.ParsedCategoryDto("java", "Java"))
        );
    }
}