
package com.example.demo.service;

import java.util.Properties;

import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.User;
import com.example.demo.entity.UserEmailAccount;
import com.example.demo.repository.UserEmailAccountRepository;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailSendingService {

    private final UserEmailAccountRepository repository;
    private final EmailCredentialEncryptionService encryptionService;

    public EmailSendingService(
            UserEmailAccountRepository repository,
            EmailCredentialEncryptionService encryptionService) {
        this.repository = repository;
        this.encryptionService = encryptionService;
    }

    @Transactional(readOnly = true)
    public void sendEmail(
            User user,
            String to,
            String subject,
            String body) {

        UserEmailAccount account = repository.findByUser_Id(user.getId())
                .orElseThrow(() ->
                    new IllegalStateException("Email account not connected"));

        if (!account.isActive()) {
            throw new IllegalStateException("Email account is inactive");
        }

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        mailSender.setHost(account.getSmtpHost());
        mailSender.setPort(account.getSmtpPort());
        mailSender.setUsername(account.getEmail());
        mailSender.setPassword(
            encryptionService.decrypt(account.getEncryptedPassword())
        );
        mailSender.setProtocol("smtp");

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper =
                new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(account.getEmail());
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);

            mailSender.send(message);

        } catch (Exception e) {
            throw new IllegalStateException(
                "Email sending failed: " + e.getMessage(), e
            );
        }
    }
}
