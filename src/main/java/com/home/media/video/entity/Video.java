package com.home.media.video.entity;

import com.home.media.common.entity.AbstractAuditEntity;
import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "MEDIA_VIDEO", uniqueConstraints = @UniqueConstraint(columnNames = {"PARENT_FOLDER_ID", "FILE_NAME"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Video extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "FILE_NAME", nullable = false)
    private String fileName;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PARENT_FOLDER_ID", nullable = false)
    private VideoParentFolder parentFolder;

    @ManyToMany
    @JoinTable(name = "MEDIA_VIDEO_ACTOR_LINK",
            joinColumns = @JoinColumn(name = "VIDEO_ID"),
            inverseJoinColumns = @JoinColumn(name = "ACTOR_ID"))
    private Set<VideoActor> actors = new LinkedHashSet<>();

    public void activate() {
        active = true;
    }

    public Video(String name, String fileName, VideoParentFolder parentFolder, Set<VideoActor> actors) {
        this.name = name;
        this.fileName = fileName;
        this.parentFolder = parentFolder;
        this.actors.addAll(actors);
    }
}
