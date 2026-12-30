package com.eventhub.account.repository;

import com.eventhub.account.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Persistence operations for registered accounts. */
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
