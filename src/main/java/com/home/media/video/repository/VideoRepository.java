package com.home.media.video.repository;

import com.home.media.video.entity.Video;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VideoRepository extends JpaRepository<Video, Long> {

    @Modifying
    @Query("""
            update Video item
            set item.active = false, item.updatedAt = instant, item.version = item.version + 1
            where item.active = true
            """)
    void deactivateAll();

    Optional<Video> findByParentFolderIdAndFileName(Long parentFolderId, String fileName);

    @EntityGraph(attributePaths = "parentFolder")
    Optional<Video> findByIdAndActiveTrue(Long id);

    @EntityGraph(attributePaths = {"parentFolder", "actors"})
    @Query("""
            select v from Video v join v.parentFolder f
            where v.active = true
                and (:name is null or lower(v.name) like :name escape '!')
                and (:folder is null or lower(f.name) like :folder escape '!')
                and (:actor is null or exists (
                    select a.id from Video candidate join candidate.actors a
                    where candidate.id = v.id and lower(a.name) like :actor escape '!'
                ))
            order by lower(v.name), v.id
            """)
    List<Video> search(@Param("name") String name, @Param("actor") String actor, @Param("folder") String folder);
}
