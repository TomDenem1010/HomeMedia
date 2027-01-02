package com.home.media.video.repository;

import com.home.media.video.entity.VideoParentFolder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface VideoParentFolderRepository extends JpaRepository<VideoParentFolder, Long> {

    @Modifying
    @Query("""
            update VideoParentFolder item
            set item.active = false, item.updatedAt = instant, item.version = item.version + 1
            where item.active = true
            """)
    void deactivateAll();

    Optional<VideoParentFolder> findByFullPathKey(String fullPathKey);

    @Query("select f.name from VideoParentFolder f where f.active = true group by f.name order by lower(f.name), f.name")
    List<String> findNames();
}
