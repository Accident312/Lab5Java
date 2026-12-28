package ru.habr.hibernate.example.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "categories")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", length = 128, nullable = false)
    private String slug;

    @Column(name = "title", length = 128, nullable = false)
    private String title;

    @ManyToMany(mappedBy = "categories")
    private Set<Publication> publications = new HashSet<>();

    public Category() {}

    public Category(String slug, String title) {
        this.slug = slug;
        this.title = title;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Set<Publication> getPublications() { return publications; }
    public void setPublications(Set<Publication> publications) { this.publications = publications; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Category category = (Category) o;
        return slug != null && slug.equals(category.slug);
    }

    @Override
    public int hashCode() {

        return Objects.hash(slug);
    }

    @Override
    public String toString() {
        return "Category{slug='" + slug + "', title='" + title + "'}";
    }
}