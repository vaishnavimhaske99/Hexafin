
package com.example.demo.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.demo.dto.EmailCampaignRequestDTO;
import com.example.demo.dto.EmailCampaignResponseDTO;
import com.example.demo.entity.User;
import com.example.demo.service.EmailCampaignService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/email-campaign")
public class EmailCampaignController {

    private final EmailCampaignService emailCampaignService;

    public EmailCampaignController(
            EmailCampaignService emailCampaignService) {
        this.emailCampaignService = emailCampaignService;
    }

    @PostMapping("/send")
    public EmailCampaignResponseDTO sendCampaign(
            Authentication authentication,
            @Valid @RequestBody EmailCampaignRequestDTO request) {

        User loggedInUser = (User) authentication.getPrincipal();

        return emailCampaignService.sendCampaign(
                loggedInUser,
                request
        );
    }
}
