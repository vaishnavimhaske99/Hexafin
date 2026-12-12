
package com.example.demo.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.EmailAccountRequestDTO;
import com.example.demo.dto.EmailAccountResponseDTO;
import com.example.demo.entity.User;
import com.example.demo.entity.UserEmailAccount;
import com.example.demo.repository.UserEmailAccountRepository;

@Service
public class EmailAccountService {

    private final UserEmailAccountRepository repository;
    private final EmailCredentialEncryptionService encryptionService;

    public EmailAccountService(
            UserEmailAccountRepository repository,
            EmailCredentialEncryptionService encryptionService) {
        this.repository = repository;
        this.encryptionService = encryptionService;
    }

    @Transactional
    public EmailAccountResponseDTO connect(
            User user,
            EmailAccountRequestDTO request) {

        if (!request.getEmail().equalsIgnoreCase(user.getEmail())) {
            throw new IllegalArgumentException(
                "Please use your registered CRM email address"
            );
        }

        UserEmailAccount account = repository
                .findByUser_Id(user.getId())
                .orElseGet(UserEmailAccount::new);

        account.setUser(user);
        account.setEmail(request.getEmail());
        account.setEncryptedPassword(
                encryptionService.encrypt(request.getPassword())
        );
        account.setActive(true);

        UserEmailAccount saved = repository.save(account);

        return new EmailAccountResponseDTO(
                saved.getEmail(),
                true,
                saved.getSmtpHost(),
                saved.getSmtpPort()
        );
    }

    @Transactional(readOnly = true)
    public EmailAccountResponseDTO getMyAccount(User user) {

        return repository.findByUser_Id(user.getId())
                .map(account -> new EmailAccountResponseDTO(
                        account.getEmail(),
                        account.isActive(),
                        account.getSmtpHost(),
                        account.getSmtpPort()
                ))
                .orElse(new EmailAccountResponseDTO(
                        null, false, null, null
                ));
    }
}
