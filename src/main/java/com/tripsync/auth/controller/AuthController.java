package com.tripsync.auth.controller;

import com.tripsync.auth.dto.AuthResponse;
import com.tripsync.auth.dto.LoginRequest;
import com.tripsync.auth.service.AuthService;
import com.tripsync.auth.service.LoginAttemptService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;


@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final LoginAttemptService loginAttemptService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest){
        String key = loginAttemptService.key(httpRequest.getRemoteAddr(), request.email());
        loginAttemptService.checkAllowed(key);
        try{
            AuthResponse response = authService.login(request);
            loginAttemptService.recordSuccess(key);
            return response;
        }catch(AuthenticationException ex){
            loginAttemptService.recordFailure(key);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid email or password, or account is disabled");
        }
    }
}
