
package org.example.app;

import lombok.extern.slf4j.Slf4j;
import org.example.mapper.PublicationMapper;
import org.example.parser.HabrParser;
import org.example.parser.JsoupHabrParser;
import org.example.repository.AuthorRepository;
import org.example.repository.CategoryRepository;
import org.example.repository.PublicationRepository;
import org.example.service.HabrSyncService;
import org.h2.tools.Server;
import org.hibernate.SessionFactory;

import java.util.concurrent.ScheduledExecutorService;

@Slf4j
public class HabrApplication {
    public void run() {
        log.info("Запуск приложения");

        Server webServer = new H2ServerInitializer().start();

        SessionFactory sessionFactory = new HibernateInitializer().initialize();

        HabrSyncService syncService = getSyncService(sessionFactory);

        HabrParser habrParser = new JsoupHabrParser();
        log.info("Используется парсер: {}", habrParser.getClass().getSimpleName());

        ScheduledExecutorService scheduler =
                new SyncScheduler().start(habrParser, syncService);

        new ShutdownHandler().register(scheduler, sessionFactory, webServer);
    }

    private static HabrSyncService getSyncService(SessionFactory sessionFactory) {
        AuthorRepository authorRepository = new AuthorRepository(sessionFactory);
        CategoryRepository categoryRepository = new CategoryRepository(sessionFactory);
        PublicationRepository publicationRepository = new PublicationRepository(sessionFactory);
        PublicationMapper publicationMapper = new PublicationMapper();

        return new HabrSyncService(
                sessionFactory,
                authorRepository,
                categoryRepository,
                publicationRepository,
                publicationMapper
        );
    }
}
