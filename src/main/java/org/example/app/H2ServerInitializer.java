package org.example.app;

import lombok.extern.slf4j.Slf4j;
import org.h2.tools.Server;

import java.sql.SQLException;

@Slf4j
public class H2ServerInitializer {
    public Server start() {
        try {
            Server webServer = Server.createWebServer(
                    "-web",
                    "-webAllowOthers",
                    "-webPort", "8082"
            ).start();

            log.info("H2 консоль доступна по адресу: {}", webServer.getURL());
            return webServer;
        }

        catch (SQLException e) {
            log.error("Не удалось запустить H2 консоль", e);
            throw new RuntimeException(e);
        }
    }
}
