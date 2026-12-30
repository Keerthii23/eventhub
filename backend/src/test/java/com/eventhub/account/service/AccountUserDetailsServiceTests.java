package com.eventhub.account.service;

import com.eventhub.account.domain.Account;
import com.eventhub.account.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountUserDetailsServiceTests {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final AccountUserDetailsService userDetailsService =
            new AccountUserDetailsService(accountRepository);

    @Test
    void loadsAccountByEmailAndGrantsOnlyItsStoredRole() {
        String hash = new BCryptPasswordEncoder().encode("secure-pass-123");
        when(accountRepository.findByEmailIgnoreCase("attendee@example.com"))
                .thenReturn(Optional.of(new Account("Attendee", "attendee@example.com", hash)));

        var user = userDetailsService.loadUserByUsername(" attendee@example.com ");

        assertThat(user.getUsername()).isEqualTo("attendee@example.com");
        assertThat(user.getPassword()).isEqualTo(hash);
        assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_ATTENDEE");
    }

    @Test
    void rejectsUnknownEmail() {
        when(accountRepository.findByEmailIgnoreCase("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("missing@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
