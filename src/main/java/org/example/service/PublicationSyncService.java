package org.example.service;

import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto;
import org.example.entity.Author;
import org.example.entity.Category;
import org.example.entity.Publication;
import org.example.mapper.PublicationMapper;
import org.example.repository.PublicationRepository;

import java.util.Set;

@Slf4j
public class PublicationSyncService {
    private final PublicationRepository publicationRepository;
    private final PublicationMapper publicationMapper;

    public PublicationSyncService(PublicationRepository publicationRepository,
                                  PublicationMapper publicationMapper) {
        this.publicationRepository = publicationRepository;
        this.publicationMapper = publicationMapper;
    }

    public void saveOrUpdate(ParsedPublicationDto dto, Author author, Set<Category> categories) {
        publicationRepository.findByFullTextUrl(dto.fullTextUrl()).ifPresentOrElse(existingPub -> {
                    log.debug("Обновление публикации: {}", dto.fullTextUrl());
                    publicationMapper.updatePublicationEntity(existingPub, dto, author, categories);
                }, () -> {
                    log.debug("Новая публикация: {}", dto.fullTextUrl());
                    Publication newPub = publicationMapper.toPublicationEntity(dto, author, categories);
                    publicationRepository.save(newPub);
                }
        );
    }
}