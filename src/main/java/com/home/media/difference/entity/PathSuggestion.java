package com.home.media.difference.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "MEDIA_PATH_SUGGESTION")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PathSuggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(nullable = false)
    private String path;

    @Version
    private long version;

    public PathSuggestion(String path) {
        this.path = Objects.requireNonNull(path);
        if (path.isBlank()) {
            throw new IllegalArgumentException("The path must not be blank.");
        }
    }
}
