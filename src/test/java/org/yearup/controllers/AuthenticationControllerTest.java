package org.yearup.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.User;
import org.yearup.models.Profile;
import org.yearup.models.authentication.RegisterUserDto;
import org.yearup.security.jwt.TokenProvider;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationControllerTest
{
    private final UserService userService = mock(UserService.class);
    private final ProfileService profileService = mock(ProfileService.class);

    private final AuthenticationController controller =
            new AuthenticationController(
                    mock(TokenProvider.class),
                    mock(AuthenticationManager.class),
                    userService,
                    profileService);

    // Create a sample registration request
    private RegisterUserDto createRequest()
    {
        RegisterUserDto request = new RegisterUserDto();
        request.setUsername("testcustomer");
        request.setPassword("TestPassword123!");
        request.setConfirmPassword("TestPassword123!");
        request.setRole("USER");

        return request;
    }

    @Test
    void register_shouldRejectAdminRole()
    {
        RegisterUserDto request = createRequest();
        request.setRole("ADMIN");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.register(request));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(userService);
    }

    @Test
    void register_shouldRejectMismatchedPasswords()
    {
        RegisterUserDto request = createRequest();
        request.setConfirmPassword("DifferentPassword");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.register(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void register_shouldRejectDuplicateUsername()
    {
        RegisterUserDto request = createRequest();

        when(userService.exists("testcustomer")).thenReturn(true);

        assertThrows(ResponseStatusException.class,
                () -> controller.register(request));

        verify(userService, never()).create(any(User.class));
    }

    @Test
    void register_shouldCreateCustomerAndProfile()
    {
        RegisterUserDto request = createRequest();

        when(userService.create(any(User.class)))
                .thenReturn(new User(1, "testcustomer", "hashedPassword", "USER"));

        var response = controller.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());

        // Verify that registration also creates the customer's profile
        verify(profileService).create(any(Profile.class));
    }
}
