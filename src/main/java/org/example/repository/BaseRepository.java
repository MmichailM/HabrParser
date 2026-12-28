package org.example.repository;

import lombok.extern.slf4j.Slf4j;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

@Slf4j
public class BaseRepository<T, ID> {
    protected final SessionFactory sessionFactory;
    private final Class<T> entityClass;

    protected BaseRepository(SessionFactory sessionFactory, Class<T> entityClass) {
        this.sessionFactory = sessionFactory;
        this.entityClass = entityClass;
    }

    protected Session getSession() {
        return sessionFactory.getCurrentSession();
    }

    public T save(T entity) {
        log.debug("Сохранение сущности {}", entityClass.getSimpleName());
        getSession().persist(entity);
        return entity;
    }

    public T update(T entity) {
        log.debug("Обновление сущности {}", entityClass.getSimpleName());
        return getSession().merge(entity);
    }

    public Optional<T> findById(ID id) {
        return Optional.ofNullable(getSession().find(entityClass, id));
    }

    public List<T> findAll() {
        return getSession().createQuery("FROM " +
                        entityClass.getSimpleName(), entityClass)
                .getResultList();
    }

    public void delete(T entity) {
        log.debug("Удаление сущности {}", entityClass.getSimpleName());
        Session session = getSession();
        session.remove(session.contains(entity)
                ? entity
                : session.merge(entity));

    }
}