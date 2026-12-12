
package com.example.demo.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class EmailCampaignRequestDTO {

    @NotEmpty(message = "Please select at least one lead")
    @Size(max = 500, message = "Maximum 500 leads allowed per campaign")
    private List<Long> leadIds;

    @NotBlank(message = "Email subject is required")
    @Size(max = 250, message = "Subject cannot exceed 250 characters")
    private String subject;

    @NotBlank(message = "Email body is required")
    @Size(max = 50000, message = "Email body is too long")
    private String body;

    public List<Long> getLeadIds() {
        return leadIds;
    }

    public void setLeadIds(List<Long> leadIds) {
        this.leadIds = leadIds;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}
