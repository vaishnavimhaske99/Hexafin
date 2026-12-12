
package com.example.demo.dto;

public class EmailAccountResponseDTO {

    private String email;
    private boolean connected;
    private String smtpHost;
    private Integer smtpPort;

    public EmailAccountResponseDTO(
            String email,
            boolean connected,
            String smtpHost,
            Integer smtpPort) {
        this.email = email;
        this.connected = connected;
        this.smtpHost = smtpHost;
        this.smtpPort = smtpPort;
    }

    public String getEmail() {
        return email;
    }

    public boolean isConnected() {
        return connected;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public Integer getSmtpPort() {
        return smtpPort;
    }
}
