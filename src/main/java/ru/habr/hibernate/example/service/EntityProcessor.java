package ru.habr.hibernate.example.service;

import ru.habr.hibernate.example.LoggerConfig;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.mapper.PublicationMapper;
import ru.habr.hibernate.example.repository.AuthorRepository;
import ru.habr.hibernate.example.repository.CategoryRepository;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

public class EntityProcessor {
    private final Logger infoLogger = LoggerConfig.getInfoLogger(EntityProcessor.class);

    private final AuthorRepository authorRepository;
    private final CategoryRepository categoryRepository;
    private final PublicationMapper mapper;

    public EntityProcessor(AuthorRepository authorRepository,
                           CategoryRepository categoryRepository,
                           PublicationMapper mapper) {
        this.authorRepository = authorRepository;
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    public Author processAuthor(ParsedPublicationDto dto) {
        return authorRepository.findByNickname(dto.author().nickname())
                .map(existing -> {
                    mapper.updateAuthorEntity(existing, dto.author());
                    infoLogger.fine("Обновлен автор: " + existing.getNickname());
                    return existing;
                })
                .orElseGet(() -> {
                    Author newAuthor = mapper.toAuthorEntity(dto.author());
                    authorRepository.save(newAuthor);
                    infoLogger.fine("Создан новый автор: " + newAuthor.getNickname());
                    return newAuthor;
                });
    }

    public Set<Category> processCategories(ParsedPublicationDto dto) {
        Set<Category> categories = new HashSet<>();
        if (dto.categories() == null) return categories;

        for (ParsedPublicationDto.ParsedCategoryDto catDto : dto.categories()) {
            Category category = categoryRepository.findBySlug(catDto.slug())
                    .map(existing -> {
                        mapper.updateCategoryEntity(existing, catDto);
                        return existing;
                    })
                    .orElseGet(() -> {
                        Category newCat = mapper.toCategoryEntity(catDto);
                        categoryRepository.save(newCat);
                        return newCat;
                    });
            categories.add(category);
        }
        return categories;
    }
}