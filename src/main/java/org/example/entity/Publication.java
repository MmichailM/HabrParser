package org.example.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "publications")
@Getter
@Setter
@NoArgsConstructor
public class Publication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "reading_time")
    private Integer readingTime;

    @Column(name = "views_count")
    private Integer viewsCount;

    @Column(name = "preview_text", columnDefinition = "TEXT")
    private String previewText;

    @OneToOne(mappedBy = "publication", cascade = CascadeType.ALL, orphanRemoval = true)
    private Info info;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private Author author;

    @ManyToMany
    @JoinTable(
            name = "publication_categories",
            joinColumns = @JoinColumn(name = "publication_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    public void setInfo(Info info) {
        this.info = info;
        if (info != null) {
            info.setPublication(this);
        }
    }

    public void addCategory(Category category) {
        if (category == null) {
            return;
        }

        categories.add(category);
        category.getPublications().add(this);
    }

    public void removeCategory(Category category) {
        if (category == null) {
            return;
        }

        categories.remove(category);
        category.getPublications().remove(this);
    }

    public void setAuthor(Author author) {
        if (this.author == author) {
            return;
        }

        Author oldAuthor = this.author;
        this.author = author;

        if (oldAuthor != null) {
            oldAuthor.getPublications().remove(this);
        }

        if (author != null && !author.getPublications().contains(this)) {
            author.getPublications().add(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Publication that)) return false;
        return id != 0 && id == that.getId();
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}