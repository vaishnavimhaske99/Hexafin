
package com.example.demo.dto;

public class EmailCampaignResponseDTO {

    private int totalRecipients;
    private int sentCount;
    private int failedCount;
    private String message;

    public EmailCampaignResponseDTO(
            int totalRecipients,
            int sentCount,
            int failedCount,
            String message) {

        this.totalRecipients = totalRecipients;
        this.sentCount = sentCount;
        this.failedCount = failedCount;
        this.message = message;
    }

    public int getTotalRecipients() {
        return totalRecipients;
    }

    public int getSentCount() {
        return sentCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public String getMessage() {
        return message;
    }
}
