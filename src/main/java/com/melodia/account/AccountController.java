package com.melodia.account;

import java.security.Principal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.melodia.account.dto.UpdateProfileRequest;
import com.melodia.account.dto.UserProfileResponse;

import jakarta.validation.Valid;

/** Self-service profile endpoints for the signed-in user. */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final UserService users;

    public AccountController(UserService users) {
        this.users = users;
    }

    @GetMapping("/me")
    public UserProfileResponse getProfile(Principal principal) {
        return UserProfileResponse.from(users.getByEmail(principal.getName()));
    }

    @PatchMapping("/me")
    public UserProfileResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request, Principal principal) {
        return UserProfileResponse.from(users.updateDisplayName(principal.getName(), request.displayName()));
    }
}
