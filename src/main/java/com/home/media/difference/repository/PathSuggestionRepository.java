package com.home.media.difference.repository;

import com.home.media.difference.entity.PathSuggestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PathSuggestionRepository extends JpaRepository<PathSuggestion, Long> {

    @Modifying
    @Query(value = "LOCK TABLE MEDIA_PATH_SUGGESTION IN EXCLUSIVE MODE WAIT 5", nativeQuery = true)
    void lockForInsert();
}
