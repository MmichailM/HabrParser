package org.example.app;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto;
import org.example.parser.HabrParser;
import org.example.service.HabrSyncService;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class SyncScheduler {
    public ScheduledExecutorService start(HabrParser habrParser, HabrSyncService syncService) {
        return start(habrParser, syncService, 20, TimeUnit.MINUTES);
    }

    public ScheduledExecutorService start(HabrParser habrParser,
                                          HabrSyncService syncService,
                                          long interval,
                                          TimeUnit unit) {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

        Runnable syncTask = () -> {
            try {
                List<ParsedPublicationDto> parsedArticles = habrParser.parseArticles();

                if (!parsedArticles.isEmpty()) {
                    syncService.saveOrUpdateArticles(parsedArticles);
                }
                else {
                    log.info("Новых данных не получено");
                }
            }

            catch (Exception exception) {
                log.error("Ошибка во время выполнения задачи по расписанию", exception);
            }
        };

        scheduler.scheduleWithFixedDelay(syncTask, 0, interval, unit);

        log.info("Синхронизация запланирована с интервалом {} {}", interval, unit);

        return scheduler;
    }
}