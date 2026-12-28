package org.example.service;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto;
import org.example.entity.Author;
import org.example.entity.Category;
import org.example.mapper.PublicationMapper;
import org.example.repository.AuthorRepository;
import org.example.repository.CategoryRepository;
import org.example.repository.PublicationRepository;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;

import java.util.List;
import java.util.Set;

@Slf4j
public class HabrSyncService {
    private final SessionFactory sessionFactory;
    private final AuthorSyncService authorSyncService;
    private final CategorySyncService categorySyncService;
    private final PublicationSyncService publicationSyncService;

    public HabrSyncService(SessionFactory sessionFactory,
                           AuthorRepository authorRepository,
                           CategoryRepository categoryRepository,
                           PublicationRepository publicationRepository,
                           PublicationMapper publicationMapper) {
        this.sessionFactory = sessionFactory;
        this.authorSyncService = new AuthorSyncService(authorRepository, publicationMapper);
        this.categorySyncService = new CategorySyncService(categoryRepository, publicationMapper);
        this.publicationSyncService = new PublicationSyncService(publicationRepository, publicationMapper);
    }

    public void saveOrUpdateArticles(List<ParsedPublicationDto> parsedPublicationDtos) {
        log.info("Начата синхронизация, получено статей: {}", parsedPublicationDtos.size());

        long saved = parsedPublicationDtos.stream()
                .filter(this::saveOrUpdateSingleArticle)
                .count();

        log.info("Синхронизация завершена: успешно {}, с ошибками {}",
                saved, parsedPublicationDtos.size() - saved);
    }

    private boolean saveOrUpdateSingleArticle(ParsedPublicationDto dto) {
        Session session = sessionFactory.getCurrentSession();
        Transaction transaction = session.beginTransaction();

        try {
            Author author = authorSyncService.saveOrUpdate(dto.author());
            Set<Category> categories = categorySyncService.saveOrUpdate(dto.categories());

            publicationSyncService.saveOrUpdate(dto, author, categories);

            transaction.commit();
            return true;
        }

        catch (Exception exception) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            log.error("Ошибка при синхронизации статьи [{}]", dto.fullTextUrl(), exception);
            return false;
        }
    }
}