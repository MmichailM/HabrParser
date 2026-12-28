package org.example.repository;

import org.example.entity.Category;
import org.hibernate.SessionFactory;

import java.util.List;
import java.util.Optional;

public class CategoryRepository extends BaseRepository<Category, Long> {

    public CategoryRepository(SessionFactory sessionFactory) {
        super(sessionFactory, Category.class);
    }

    public Optional<Category> findBySlug(String slug) {
        return getSession().createQuery(
                        "FROM Category c WHERE c.slug = :slug",
                        Category.class)
                .setParameter("slug", slug)
                .uniqueResultOptional();
    }

    public List<Category> findAllWithPublications() {
        return getSession().createQuery(
                        "SELECT DISTINCT c FROM Category c " +
                                "LEFT JOIN FETCH c.publications",
                        Category.class)
                .getResultList();
    }
}