package com.home.media.auth.entity;

import com.home.media.auth.model.Authority;
import com.home.media.common.entity.AbstractAuditEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "MEDIA_USERS")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends AbstractAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "PASSWORD_HASH", nullable = false, length = 255)
    private String passwordHash;

    @ElementCollection
    @CollectionTable(name = "MEDIA_USER_AUTHORITIES", joinColumns = @JoinColumn(name = "USER_ID"))
    @Enumerated(EnumType.STRING)
    @Column(name = "AUTHORITY", nullable = false, length = 50)
    @Getter(AccessLevel.NONE)
    private Set<Authority> authorities = new HashSet<>();

    public User(String username, String passwordHash, Set<Authority> authorities) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.authorities.addAll(authorities);
    }

    public Set<Authority> getAuthorities() {
        return Set.copyOf(authorities);
    }

    public void update(String username, String passwordHash, Set<Authority> authorities) {
        this.username = username;
        if (passwordHash != null) {
            this.passwordHash = passwordHash;
        }
        this.authorities.clear();
        this.authorities.addAll(authorities);
    }
}
