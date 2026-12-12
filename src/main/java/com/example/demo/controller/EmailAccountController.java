
package com.example.demo.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.EmailAccountRequestDTO;
import com.example.demo.dto.EmailAccountResponseDTO;
import com.example.demo.entity.User;
import com.example.demo.service.EmailAccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/email-account")
@PreAuthorize("isAuthenticated()")
public class EmailAccountController {

    private final EmailAccountService emailAccountService;

    public EmailAccountController(
            EmailAccountService emailAccountService) {
        this.emailAccountService = emailAccountService;
    }

    @PostMapping("/connect")
    public EmailAccountResponseDTO connect(
            Authentication authentication,
            @Valid @RequestBody EmailAccountRequestDTO request) {

        User loggedInUser = (User) authentication.getPrincipal();

        return emailAccountService.connect(loggedInUser, request);
    }

    @GetMapping("/me")
    public EmailAccountResponseDTO getMyAccount(
            Authentication authentication) {

        User loggedInUser = (User) authentication.getPrincipal();

        return emailAccountService.getMyAccount(loggedInUser);
    }
}
