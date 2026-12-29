package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Profile;
import org.yearup.repository.ProfileRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfileServiceTest
{
    private final ProfileRepository repository =
            mock(ProfileRepository.class);

    private final ProfileService service =
            new ProfileService(repository);

    @Test
    void create_shouldSaveNewProfile()
    {
        Profile profile = new Profile();
        profile.setUserId(1);

        when(repository.save(profile)).thenReturn(profile);

        assertEquals(1, service.create(profile).getUserId());

        verify(repository).save(profile);
    }

    @Test
    void getByUserId_shouldReturnCorrectProfile()
    {
        Profile profile = new Profile();
        profile.setUserId(1);
        profile.setFirstName("Jane");

        when(repository.findById(1))
                .thenReturn(Optional.of(profile));

        assertEquals("Jane", service.getByUserId(1).getFirstName());
    }

    @Test
    void getByUserId_shouldHandleMissingProfile()
    {
        when(repository.findById(999))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getByUserId(999));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void update_shouldPreserveOriginalUserId()
    {
        // Create the existing customer's profile
        Profile existing = new Profile();
        existing.setUserId(1);

        // Simulate a request containing a different user ID
        Profile updated = new Profile();
        updated.setUserId(2);
        updated.setFirstName("Jane");
        updated.setLastName("Doe");
        updated.setEmail("jane@example.com");

        when(repository.findById(1))
                .thenReturn(Optional.of(existing));

        when(repository.save(existing)).thenReturn(existing);

        Profile result = service.update(1, updated);

        // Make sure the original user ID is preserved
        assertEquals(1, result.getUserId());
        assertEquals("Jane", result.getFirstName());
        assertEquals("Doe", result.getLastName());
        assertEquals("jane@example.com", result.getEmail());

        verify(repository).save(existing);
    }
}