package com.caceres.embutidos.config;

import com.caceres.embutidos.entity.Role;
import com.caceres.embutidos.entity.User;
import com.caceres.embutidos.repository.RoleRepository;
import com.caceres.embutidos.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    @Mock private UserRepository users;
    @Mock private RoleRepository roles;
    @Mock private ConfigurableEnvironment environment;

    private final Map<String, Object> variables = new HashMap<>();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final String email = UUID.randomUUID() + "@example.invalid";
    private final String password = " " + UUID.randomUUID() + " ";
    private final String current = UUID.randomUUID().toString();
    private AdminInitializer initializer;

    @BeforeEach
    void setUp() {
        when(environment.getSystemEnvironment()).thenReturn(variables);
        initializer = new AdminInitializer(users, roles, encoder, environment);
    }

    @Test
    void startsWithoutVariables() {
        initializer.run();

        verifyNoInteractions(users, roles);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN_NAME", "ADMIN_EMAIL", "ADMIN_PASSWORD"})
    void skipsIncompleteCreation(String key) {
        configureCreation();
        variables.put(key, "  ");
        initializer.run();
        variables.remove(key);
        initializer.run();

        verifyNoInteractions(users, roles);
    }

    @Test
    void createsActiveAdminWithEncodedPassword() {
        configureCreation();
        Role admin = role(Role.ADMIN);
        when(roles.findByName(Role.ADMIN)).thenReturn(Optional.of(admin));

        initializer.run();

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        User user = saved.getValue();
        assertEquals(variables.get("ADMIN_NAME"), user.getName());
        assertEquals(email, user.getEmail());
        assertTrue(user.isActive());
        assertSame(admin, user.getRole());
        assertTrue(encoder.matches(password, user.getPassword()));
    }

    @Test
    void creationNeverResetsAnExistingPassword() {
        configureCreation();
        User user = existingUser(Role.ADMIN);
        String original = user.getPassword();
        when(users.findByEmailIgnoreCase(email)).thenReturn(Optional.of(user));

        initializer.run();

        assertEquals(original, user.getPassword());
        verify(users, never()).save(any());
        verifyNoInteractions(roles);
    }

    @Test
    void rotationNeverCreatesAMissingAccount() {
        configureCreation();
        variables.put("ADMIN_CURRENT_PASSWORD", current);

        initializer.run();

        verify(users).findForUpdateByEmailIgnoreCase(email);
        verify(users, never()).save(any());
        verifyNoInteractions(roles);
    }

    @Test
    void rotatesOnlyOnceAcrossRestartsWithoutChangingAccountDetails() {
        User admin = configureRotation(Role.ADMIN);
        admin.setActive(false);
        Role originalRole = admin.getRole();
        String originalName = admin.getName();

        initializer.run();
        String rotated = admin.getPassword();
        assertTrue(encoder.matches(password, rotated));
        assertFalse(encoder.matches(current, rotated));

        initializer.run();

        verify(users, times(2)).findForUpdateByEmailIgnoreCase(email);
        verify(users).save(admin);
        assertEquals(rotated, admin.getPassword());
        assertSame(originalRole, admin.getRole());
        assertEquals(originalName, admin.getName());
        assertEquals(email, admin.getEmail());
        assertFalse(admin.isActive());
    }

    @Test
    void rejectsWrongCurrentPassword() {
        User admin = configureRotation(Role.ADMIN);
        variables.put("ADMIN_CURRENT_PASSWORD", UUID.randomUUID().toString());
        assertUnchanged(admin);
    }

    @Test
    void rejectsNonAdminEvenWithCorrectPassword() {
        assertUnchanged(configureRotation(Role.EMPLOYEE));
    }

    @Test
    void doesNotRehashAnUnchangedPassword() {
        User admin = configureRotation(Role.ADMIN);
        variables.put("ADMIN_PASSWORD", current);
        assertUnchanged(admin);
    }

    private void assertUnchanged(User user) {
        String original = user.getPassword();
        initializer.run();
        assertEquals(original, user.getPassword());
        verify(users, never()).save(any());
    }

    private void configureCreation() {
        variables.put("ADMIN_NAME", UUID.randomUUID().toString());
        variables.put("ADMIN_EMAIL", " " + email.toUpperCase(java.util.Locale.ROOT) + " ");
        variables.put("ADMIN_PASSWORD", password);
    }

    private User configureRotation(String roleName) {
        variables.put("ADMIN_EMAIL", email);
        variables.put("ADMIN_PASSWORD", password);
        variables.put("ADMIN_CURRENT_PASSWORD", current);
        User user = existingUser(roleName);
        when(users.findForUpdateByEmailIgnoreCase(email)).thenReturn(Optional.of(user));
        return user;
    }

    private User existingUser(String roleName) {
        User user = new User();
        user.setName(UUID.randomUUID().toString());
        user.setEmail(email);
        user.setPassword(encoder.encode(current));
        user.setRole(role(roleName));
        return user;
    }

    private Role role(String name) {
        Role role = new Role();
        role.setName(name);
        return role;
    }
}
