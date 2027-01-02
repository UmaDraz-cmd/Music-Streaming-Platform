package com.melodia.account;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.melodia.account.dto.RegisterRequest;
import com.melodia.account.dto.UserProfileResponse;

import jakarta.validation.Valid;

/** Registration endpoint. Sign-in and sign-out are handled by Spring Security using email as the username. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileResponse register(@Valid @RequestBody RegisterRequest request) {
        User created = users.register(request.email(), request.displayName(), request.password());
        return UserProfileResponse.from(created);
    }
}
