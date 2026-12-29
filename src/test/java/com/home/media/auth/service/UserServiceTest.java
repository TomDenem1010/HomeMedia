package com.home.media.auth.service;

import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.dto.UpdateUserRequest;
import com.home.media.auth.dto.UserAccessRequest;
import com.home.media.auth.dto.UserLookup;
import com.home.media.auth.dto.UserResponse;
import com.home.media.auth.entity.User;
import com.home.media.auth.exception.UserManagementException;
import com.home.media.auth.exception.UserNotFoundException;
import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anySet;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserServiceTest {
    private UserRepository repository;
    private PasswordEncoder encoder;
    private UserService service;
    private User administrator;
    private User otherAdministrator;
    private User differenceUser;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        encoder = mock(PasswordEncoder.class);
        service = new UserService(repository, encoder);
        administrator = spy(new User("admin", "original-hash", Set.of(Authority.AUTH)));
        doReturn(1L).when(administrator).getId();
        otherAdministrator = spy(new User("admin", "original-hash", Set.of(Authority.AUTH)));
        doReturn(2L).when(otherAdministrator).getId();
        differenceUser = spy(new User("admin", "original-hash", Set.of(Authority.DIFFERENCE)));
        doReturn(1L).when(differenceUser).getId();
    }

    @Test
    void listsUsersWithoutExposingPasswordHashes() {
        doReturn(List.of(administrator)).when(repository).findAllByOrderByUsernameAsc();
        assertEquals(List.of(new UserResponse(1L, "admin", Set.of(Authority.AUTH), 0)), service.listUsers());
        assertEquals(List.of(Authority.values()), service.listAuthorities());
    }

    @Test
    void loadsAccessByUserIdAndReturnsNoRightsForUnknownUsers() {
        doReturn(Optional.of(administrator)).when(repository).findById(1L);
        assertEquals(Set.of(Authority.AUTH), service.getAccess(new UserAccessRequest(1L)).authorities());
        assertTrue(service.getAccess(new UserAccessRequest(99L)).authorities().isEmpty());
    }

    @Test
    void returnsUserByIdentifierOrReportsMissingUser() {
        doReturn(Optional.of(administrator)).when(repository).findById(1L);
        assertEquals("admin", service.getUser(new UserLookup(1L)).username());
        assertThrows(UserNotFoundException.class, () -> service.getUser(new UserLookup(2L)));
    }

    @Test
    void createsNormalizedUserWithEncodedPassword() {
        when(encoder.encode("long-password")).thenReturn("encoded");
        var response = service.createUser(new CreateUserRequest("ADMIN", "long-password", Set.of(Authority.DIFFERENCE)));
        var saved = ArgumentCaptor.forClass(User.class);
        verify(repository).saveAndFlush(saved.capture());
        assertEquals("admin", response.username());
        assertEquals("encoded", saved.getValue().getPasswordHash());
        assertEquals(Set.of(Authority.DIFFERENCE), saved.getValue().getAuthorities());
    }

    @Test
    void rejectsDuplicateBeforeEncodingOrSaving() {
        when(repository.existsByUsername("admin")).thenReturn(true);
        var failure = assertThrows(UserManagementException.class, () -> service.createUser(new CreateUserRequest("ADMIN", "password", Set.of())));
        assertEquals("username", failure.getField());
        verifyNoInteractions(encoder);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void translatesSaveConstraintViolation() {
        doThrow(new DataIntegrityViolationException("unique constraint")).when(repository).saveAndFlush(any());
        var failure = assertThrows(UserManagementException.class, () -> service.createUser(new CreateUserRequest("admin", "password", Set.of())));
        assertEquals("username", failure.getField());
    }

    @Test
    void rejectsMissingUserDuringUpdate() {
        assertThrows(UserNotFoundException.class, () -> service.updateUser(update(0, "", Set.of())));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsStaleVersionBeforeMutation() {
        var user = administrator;
        when(repository.findAllForUpdate()).thenReturn(List.of(user));
        assertThrows(UserManagementException.class, () -> service.updateUser(update(1, "", Set.of(Authority.AUTH))));
        verify(user, never()).update(anyString(), any(), anySet());
    }

    @Test
    void rejectsRenamingToExistingUsername() {
        doReturn(List.of(administrator)).when(repository).findAllForUpdate();
        when(repository.existsByUsernameAndIdNot("reader", 1L)).thenReturn(true);
        assertEquals("username", assertThrows(UserManagementException.class, () -> service.updateUser(update(0, "", Set.of(Authority.AUTH)))).getField());
    }

    @Test
    void preventsRemovingLastAuthPermission() {
        doReturn(List.of(administrator)).when(repository).findAllForUpdate();
        assertEquals("authorities", assertThrows(UserManagementException.class, () -> service.updateUser(update(0, "", Set.of(Authority.DIFFERENCE)))).getField());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void permitsRemovingAuthWhenAnotherAdministratorExistsAndKeepsPassword() {
        var user = administrator;
        doReturn(List.of(user, otherAdministrator)).when(repository).findAllForUpdate();
        var result = service.updateUser(update(0, "", Set.of(Authority.DIFFERENCE)));
        assertEquals("reader", result.username());
        assertEquals(Set.of(Authority.DIFFERENCE), result.authorities());
        assertEquals("original-hash", user.getPasswordHash());
        verifyNoInteractions(encoder);
        verify(repository).saveAndFlush(user);
    }

    @Test
    void encodesReplacementPassword() {
        var user = differenceUser;
        when(repository.findAllForUpdate()).thenReturn(List.of(user));
        when(encoder.encode("replacement-password")).thenReturn("new-hash");
        service.updateUser(update(0, "replacement-password", Set.of()));
        assertEquals("new-hash", user.getPasswordHash());
    }

    @Test
    void nullPasswordAlsoPreservesHash() {
        var user = differenceUser;
        when(repository.findAllForUpdate()).thenReturn(List.of(user));
        service.updateUser(update(0, null, Set.of()));
        assertEquals("original-hash", user.getPasswordHash());
        verifyNoInteractions(encoder);
    }

    @Test
    void usernameReuseDoesNotChangeAccessForExistingUserId() {
        administrator.update("renamed-admin", null, Set.of(Authority.DIFFERENCE));
        doReturn(Optional.of(administrator)).when(repository).findById(1L);
        assertEquals(Set.of(Authority.DIFFERENCE), service.getAccess(new UserAccessRequest(1L)).authorities());
        verify(repository).findById(1L);
        verify(repository, never()).findByUsername(anyString());
    }
    private UpdateUserRequest update(long version, String password, Set<Authority> authorities) {
        return new UpdateUserRequest(1L, version, "READER", password, authorities);
    }
}