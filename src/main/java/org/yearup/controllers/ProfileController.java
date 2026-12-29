package org.yearup.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.Profile;
import org.yearup.service.ProfileService;
import org.yearup.service.UserService;

import java.security.Principal;

@RestController
@RequestMapping("/profile")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ProfileController
{
    private final ProfileService profileService;
    private final UserService userService;

    // Inject the services needed to manage user profiles
    public ProfileController(ProfileService profileService,
                             UserService userService)
    {
        this.profileService = profileService;
        this.userService = userService;
    }

    // Retrieve the profile belonging to the logged-in user
    @GetMapping
    public Profile getProfile(Principal principal)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return profileService.getByUserId(userId);
    }

    // Allow the logged-in user to update their personal information
    @PutMapping
    public Profile updateProfile(Principal principal,
                                 @RequestBody Profile profile)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return profileService.update(userId, profile);
    }
}