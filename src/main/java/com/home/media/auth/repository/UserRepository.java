package com.home.media.auth.repository;

import com.home.media.auth.entity.User;
import com.home.media.auth.model.Authority;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "authorities")
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long id);

    @Query("select count(u) > 0 from User u join u.authorities a where u.id = :userId and a = :authority")
    boolean hasAuthority(Long userId, Authority authority);

    @EntityGraph(attributePaths = "authorities")
    List<User> findAllByOrderByUsernameAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u order by u.id")
    List<User> findAllForUpdate();
}
