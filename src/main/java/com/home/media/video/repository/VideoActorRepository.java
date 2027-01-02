package com.home.media.video.repository;

import com.home.media.video.entity.VideoActor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface VideoActorRepository extends JpaRepository<VideoActor, Long> {

    @Modifying
    @Query("""
            update VideoActor item
            set item.active = false, item.updatedAt = instant, item.version = item.version + 1
            where item.active = true
            """)
    void deactivateAll();

    Optional<VideoActor> findByName(String name);

    @Query("select a.name from VideoActor a where a.active = true order by lower(a.name), a.name")
    List<String> findNames();
}
