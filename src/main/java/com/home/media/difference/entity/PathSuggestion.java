package com.home.media.difference.entity;

import com.home.media.common.entity.AbstractAuditEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "MEDIA_PATH_SUGGESTION")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PathSuggestion extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(nullable = false)
    private String path;

    public PathSuggestion(String path) {
        this.path = path;
    }
}
