package ru.habr.hibernate.example.mapper;

import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.entity.Author;
import ru.habr.hibernate.example.entity.Category;
import ru.habr.hibernate.example.entity.Info;
import ru.habr.hibernate.example.entity.Publication;

import java.util.Set;

public class PublicationMapper {

    public Author toAuthorEntity(ParsedPublicationDto.ParsedAuthorDto dto) {
        if (dto == null) return null;

        Author author = new Author();
        author.setNickname(dto.nickname());
        author.setName(dto.name());
        author.setRating(dto.rating());
        author.setFollowersCount(dto.followersCount());
        return author;
    }


    public void updateAuthorEntity(Author existingAuthor, ParsedPublicationDto.ParsedAuthorDto dto) {
        if (existingAuthor != null && dto != null) {
            existingAuthor.setName(dto.name());
            existingAuthor.setRating(dto.rating());
            existingAuthor.setFollowersCount(dto.followersCount());
        }
    }


    public Category toCategoryEntity(ParsedPublicationDto.ParsedCategoryDto dto) {
        if (dto == null) return null;

        Category category = new Category();
        category.setSlug(dto.slug());
        category.setTitle(dto.title());
        return category;
    }


    public void updateCategoryEntity(Category existingCategory, ParsedPublicationDto.ParsedCategoryDto dto) {
        if (existingCategory != null && dto != null) {
            existingCategory.setTitle(dto.title());
        }
    }

    public Publication toPublicationEntity(ParsedPublicationDto dto, Author author, Set<Category> categories) {
        if (dto == null) return null;

        Publication publication = new Publication();


        publication.setTitle(dto.title());
        publication.setPublishedAt(dto.publishedAt());
        publication.setReadingTime(dto.readingTime());
        publication.setViewsCount(dto.viewsCount());
        publication.setPreviewText(dto.previewText());


        publication.setAuthor(author);

        if (categories != null) {
            publication.setCategories(categories);
        }


        Info info = new Info();
        info.setImageUrl(dto.imageUrl());
        info.setFullTextUrl(dto.fullTextUrl());

        publication.setInfo(info);

        return publication;
    }

    public void updatePublicationEntity(Publication existingPub, ParsedPublicationDto dto,
                                        Author author, Set<Category> categories) {
        if (existingPub != null && dto != null) {
            existingPub.setTitle(dto.title());
            existingPub.setPublishedAt(dto.publishedAt());
            existingPub.setReadingTime(dto.readingTime());
            existingPub.setViewsCount(dto.viewsCount());
            existingPub.setPreviewText(dto.previewText());
            existingPub.setAuthor(author);

            existingPub.getCategories().clear();
            if (categories != null) {
                existingPub.getCategories().addAll(categories);
            }

            Info info = existingPub.getInfo();
            if (info != null) {
                info.setImageUrl(dto.imageUrl());
                info.setFullTextUrl(dto.fullTextUrl());
            } else {
                Info newInfo = new Info();
                newInfo.setImageUrl(dto.imageUrl());
                newInfo.setFullTextUrl(dto.fullTextUrl());
                existingPub.setInfo(newInfo);
            }
        }
    }
}