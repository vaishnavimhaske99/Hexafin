
package com.example.demo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.UserEmailAccount;

public interface UserEmailAccountRepository
        extends JpaRepository<UserEmailAccount, Long> {

    Optional<UserEmailAccount> findByUser_Id(Long userId);

    boolean existsByUser_Id(Long userId);

    Optional<UserEmailAccount> findByEmail(String email);
}
