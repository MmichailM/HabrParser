
package org.example.app;

import lombok.extern.slf4j.Slf4j;
import org.h2.tools.Server;
import org.hibernate.SessionFactory;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ShutdownHandler {
    public void register(ScheduledExecutorService scheduler,
                         SessionFactory sessionFactory,
                         Server webServer) {

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Остановка приложения, закрытие соединений...");

            scheduler.shutdown();

            try {
                if (!scheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                    log.warn("Задача не завершилась за 10 секунд, принудительная остановка");
                    scheduler.shutdownNow();
                }
            }

            catch (InterruptedException e) {
                log.warn("Ожидание остановки планировщика прервано", e);
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }

            if (sessionFactory != null && !sessionFactory.isClosed()) {
                sessionFactory.close();
            }

            webServer.stop();

            log.info("Ресурсы успешно освобождены");
        }));
    }
}
