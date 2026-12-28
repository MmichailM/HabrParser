package org.example.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.dto.ParsedPublicationDto.ParsedAuthorDto;
import org.example.entity.Author;
import org.example.mapper.PublicationMapper;
import org.example.repository.AuthorRepository;

@Slf4j
@AllArgsConstructor
public class AuthorSyncService {
    private final AuthorRepository authorRepository;
    private final PublicationMapper publicationMapper;

    public Author saveOrUpdate(ParsedAuthorDto dto) {
        return authorRepository.findByNickname(dto.nickname())
                .map(existingAuthor -> {
                    publicationMapper.updateAuthorEntity(existingAuthor, dto);
                    return existingAuthor;
                })
                .orElseGet(() -> {
                    log.debug("Новый автор: {}", dto.nickname());
                    return authorRepository.save(publicationMapper.toAuthorEntity(dto));
                });
    }
}