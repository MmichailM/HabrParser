package org.example.mapper;

import org.example.dto.ParsedPublicationDto;
import org.example.entity.Author;
import org.example.entity.Category;
import org.example.entity.Info;
import org.example.entity.Publication;

import java.util.Set;

public class PublicationMapper {
    public Author toAuthorEntity(ParsedPublicationDto.ParsedAuthorDto dto) {
        Author author = new Author();
        author.setNickname(dto.nickname());
        author.setFollowersCount(dto.followersCount());
        author.setRating(dto.rating());
        author.setName(dto.name());

        return author;
    }

    public Category toCategoryEntity(ParsedPublicationDto.ParsedCategoryDto dto) {
        Category category = new Category();
        category.setSlug(dto.slug());
        category.setTitle(dto.title());

        return category;
    }

    public Publication toPublicationEntity(ParsedPublicationDto dto, Author author, Set<Category> categories) {
        Publication publication = new Publication();

        publication.setTitle(dto.title());
        publication.setPublishedAt(dto.publishedAt());
        publication.setReadingTime(dto.readingTime());
        publication.setViewsCount(dto.viewsCount());
        publication.setPreviewText(dto.previewText());

        publication.setAuthor(author);

        for (Category category : categories) {
            publication.addCategory(category);
        }

        Info info = new Info();
        info.setImageUrl(dto.imageUrl());
        info.setFullTextUrl(dto.fullTextUrl());

        publication.setInfo(info);

        return publication;
    }

    public void updateAuthorEntity(Author author, ParsedPublicationDto.ParsedAuthorDto dto) {
        author.setNickname(dto.nickname());
        author.setName(dto.name());
        author.setRating(dto.rating());
        author.setFollowersCount(dto.followersCount());
    }

    public void updateCategoryEntity(Category category, ParsedPublicationDto.ParsedCategoryDto dto) {
        category.setSlug(dto.slug());
        category.setTitle(dto.title());
    }

    public void updatePublicationEntity(
            Publication publication,
            ParsedPublicationDto dto,
            Author author,
            Set<Category> categories
    ) {
        publication.setTitle(dto.title());
        publication.setPublishedAt(dto.publishedAt());
        publication.setReadingTime(dto.readingTime());
        publication.setViewsCount(dto.viewsCount());
        publication.setPreviewText(dto.previewText());

        publication.setAuthor(author);

        publication.getCategories().clear();
        for (Category category : categories) {
            publication.addCategory(category);
        }

        Info info = publication.getInfo();
        if (info == null) {
            info = new Info();
            publication.setInfo(info);
        }

        info.setImageUrl(dto.imageUrl());
        info.setFullTextUrl(dto.fullTextUrl());
    }
}
