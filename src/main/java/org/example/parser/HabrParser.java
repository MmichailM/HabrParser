package org.example.parser;

import org.example.dto.ParsedPublicationDto;

import java.util.List;

public interface HabrParser {
    List<ParsedPublicationDto> parseArticles();
}
