
package org.example.app;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public class HibernateInitializer {
    public SessionFactory initialize() {
        return new Configuration()
                .configure()
                .buildSessionFactory();
    }
}
