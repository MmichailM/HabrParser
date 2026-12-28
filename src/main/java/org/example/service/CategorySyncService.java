package org.example.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto.ParsedCategoryDto;
import org.example.entity.Category;
import org.example.mapper.PublicationMapper;
import org.example.repository.CategoryRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@AllArgsConstructor
public class CategorySyncService {
    private final CategoryRepository categoryRepository;
    private final PublicationMapper publicationMapper;

    public Set<Category> saveOrUpdate(List<ParsedCategoryDto> dtos) {
        Set<Category> categories = new HashSet<>();

        for (ParsedCategoryDto dto : dtos) {
            categories.add(saveOrUpdate(dto));
        }

        return categories;
    }

    private Category saveOrUpdate(ParsedCategoryDto dto) {
        return categoryRepository.findBySlug(dto.slug())
                .map(existingCategory -> {
                    publicationMapper.updateCategoryEntity(existingCategory, dto);
                    return existingCategory;
                })
                .orElseGet(() -> {
                    log.debug("Новая категория: {}", dto.slug());
                    return categoryRepository.save(publicationMapper.toCategoryEntity(dto));
                });
    }
}