package ru.habr.hibernate.example.entity;

import jakarta.persistence.*;
import java.util.Objects;

@Entity
@Table(name = "infos")
public class Info {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Column(name = "full_text_url", length = 512)
    private String fullTextUrl;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "publication_id", nullable = false, unique = true)
    private Publication publication;

    public Info() {}

    public Info(String imageUrl, String fullTextUrl) {
        this.imageUrl = imageUrl;
        this.fullTextUrl = fullTextUrl;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getFullTextUrl() { return fullTextUrl; }
    public void setFullTextUrl(String fullTextUrl) { this.fullTextUrl = fullTextUrl; }

    public Publication getPublication() { return publication; }
    public void setPublication(Publication publication) { this.publication = publication; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Info info = (Info) o;
        return Objects.equals(id, info.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Info{id=" + id + ", fullTextUrl='" + fullTextUrl + "'}";
    }
}