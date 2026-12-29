package com.home.media.difference.entity;

import com.home.media.common.exception.InvalidMediaArgumentException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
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
        if (path == null || path.isBlank()) {
            throw new InvalidMediaArgumentException("The path must not be blank.");
        }
        this.path = path;
    }
}
