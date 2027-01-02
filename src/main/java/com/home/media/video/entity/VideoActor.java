package com.home.media.video.entity;

import com.home.media.common.entity.AbstractAuditEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "MEDIA_VIDEO_ACTOR")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VideoActor extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private boolean active = true;

    public void activate() {
        active = true;
    }

    public VideoActor(String name) {
        this.name = name;
    }
}
