package com.home.media.video.entity;

import com.home.media.common.entity.AbstractAuditEntity;
import com.home.media.common.exception.InternalMediaException;
import jakarta.persistence.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "MEDIA_VIDEO_PARENT_FOLDER")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VideoParentFolder extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Lob
    @Column(name = "FULL_PATH", nullable = false)
    private String fullPath;

    @Column(name = "FULL_PATH_KEY", nullable = false, unique = true, length = 64)
    private String fullPathKey;

    @Column(nullable = false)
    private boolean active = true;

    public void activate() {
        active = true;
    }

    public VideoParentFolder(String name, String fullPath) {
        this.name = name;
        this.fullPath = fullPath;
        this.fullPathKey = pathKey(fullPath);
    }

    private static String pathKey(String fullPath) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(fullPath.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new InternalMediaException(exception);
        }
    }
}
