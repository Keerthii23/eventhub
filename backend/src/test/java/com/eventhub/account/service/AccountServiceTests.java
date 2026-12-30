package com.eventhub.account.service;

import com.eventhub.account.domain.Account;
import com.eventhub.account.domain.AccountRole;
import com.eventhub.account.dto.RegisterAccountRequest;
import com.eventhub.account.exception.EmailAlreadyRegisteredException;
import com.eventhub.account.repository.AccountRepository;
import com.eventhub.account.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountServiceTests {

    private AccountRepository accountRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private AccountServiceImpl accountService;

    @BeforeEach
    void setUp() {
        accountRepository = mock(AccountRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        accountService = new AccountServiceImpl(accountRepository, passwordEncoder);
    }

    @Test
    void registersNormalizedAttendeeAccountWithHashedPassword() {
        when(accountRepository.existsByEmailIgnoreCase("attendee@example.com")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = accountService.register(new RegisterAccountRequest(
                "  Event Attendee  ", " ATTENDEE@EXAMPLE.COM ", "secure-pass-123"));

        assertThat(response.fullName()).isEqualTo("Event Attendee");
        assertThat(response.email()).isEqualTo("attendee@example.com");
        assertThat(response.role()).isEqualTo(AccountRole.ATTENDEE);
        verify(accountRepository).save(org.mockito.ArgumentMatchers.argThat(account ->
                !account.getPasswordHash().equals("secure-pass-123")
                        && passwordEncoder.matches("secure-pass-123", account.getPasswordHash())));
    }

    @Test
    void rejectsAnEmailThatIsAlreadyRegistered() {
        when(accountRepository.existsByEmailIgnoreCase("attendee@example.com")).thenReturn(true);

        assertThatThrownBy(() -> accountService.register(new RegisterAccountRequest(
                "Event Attendee", "attendee@example.com", "secure-pass-123")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);

        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void returnsProfileForAuthenticatedEmailWithoutCredentials() {
        Account account = new Account("Event Attendee", "attendee@example.com", "password-hash");
        when(accountRepository.findByEmailIgnoreCase("attendee@example.com"))
                .thenReturn(Optional.of(account));

        var response = accountService.getCurrentAccount("attendee@example.com");

        assertThat(response.fullName()).isEqualTo("Event Attendee");
        assertThat(response.email()).isEqualTo("attendee@example.com");
        assertThat(response.role()).isEqualTo(AccountRole.ATTENDEE);
    }

    @Test
    void registersOrganizerWhenOrganizerRoleIsExplicitlyRequested() {
        when(accountRepository.existsByEmailIgnoreCase("host@example.com")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = accountService.register(new RegisterAccountRequest(
                "Event Host", "host@example.com", "secure-pass-123", AccountRole.ORGANIZER));

        assertThat(response.role()).isEqualTo(AccountRole.ORGANIZER);
        verify(accountRepository).save(org.mockito.ArgumentMatchers.argThat(
                account -> account.getRole() == AccountRole.ORGANIZER));
    }

    @Test
    void updatesOnlyTheAuthenticatedAccountsDisplayName() {
        Account account = new Account("Old Name", "attendee@example.com", "password-hash");
        when(accountRepository.findByEmailIgnoreCase("attendee@example.com"))
                .thenReturn(Optional.of(account));
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = accountService.updateCurrentAccount("attendee@example.com", "  New Name  ");

        assertThat(response.fullName()).isEqualTo("New Name");
        assertThat(response.email()).isEqualTo("attendee@example.com");
        assertThat(account.getPasswordHash()).isEqualTo("password-hash");
        verify(accountRepository).save(account);
    }

    @Test
    void rejectsProfileUpdateWhenAuthenticatedAccountDoesNotExist() {
        when(accountRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.updateCurrentAccount("missing@example.com", "New Name"))
                .isInstanceOf(com.eventhub.account.exception.AccountNotFoundException.class);

        verify(accountRepository, never()).save(any(Account.class));
    }

}