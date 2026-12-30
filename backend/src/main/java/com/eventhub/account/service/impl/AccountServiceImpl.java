package com.eventhub.account.service.impl;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.dto.AccountResponse;
import com.eventhub.account.dto.RegisterAccountRequest;
import com.eventhub.account.exception.AccountNotFoundException;
import com.eventhub.account.exception.EmailAlreadyRegisteredException;
import com.eventhub.account.exception.PasswordChangeRejectedException;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.account.service.AccountService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    public AccountServiceImpl(AccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }
    @Override
    public AccountResponse register(RegisterAccountRequest request) {
        String email = request.email().trim().toLowerCase();
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }
        AccountRole requestedRole = request.role() == null ? AccountRole.ATTENDEE : request.role();
        Account account = new Account(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), requestedRole);
        return toResponse(accountRepository.save(account));
    }
    @Override
    @Transactional(readOnly = true)
    public AccountResponse getCurrentAccount(String authenticatedEmail) {
        Account account = accountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new AccountNotFoundException(authenticatedEmail));
        return toResponse(account);
    }
    @Override
    public void changePassword(String authenticatedEmail, String currentPassword, String newPassword) {
        Account account = accountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new AccountNotFoundException(authenticatedEmail));
        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new PasswordChangeRejectedException("Current password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, account.getPasswordHash())) {
            throw new PasswordChangeRejectedException("New password must be different from the current password");
        }
        account.changePasswordHash(passwordEncoder.encode(newPassword));
        accountRepository.save(account);
    }

    @Override
    public AccountResponse updateCurrentAccount(String authenticatedEmail, String fullName) {
        Account account = accountRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new AccountNotFoundException(authenticatedEmail));
        account.updateFullName(fullName.trim());
        return toResponse(accountRepository.save(account));
    }
    private AccountResponse toResponse(Account account) {
        return new AccountResponse(account.getId(), account.getFullName(), account.getEmail(),
                account.getRole(), account.getCreatedAt());
    }
}
