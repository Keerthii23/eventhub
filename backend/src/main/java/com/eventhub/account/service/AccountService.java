package com.eventhub.account.service;

import com.eventhub.account.dto.AccountResponse;
import com.eventhub.account.dto.RegisterAccountRequest;

/** Application operations for account registration and the signed-in profile. */
public interface AccountService {

    AccountResponse register(RegisterAccountRequest request);

    AccountResponse getCurrentAccount(String authenticatedEmail);

    void changePassword(String authenticatedEmail, String currentPassword, String newPassword);

    AccountResponse updateCurrentAccount(String authenticatedEmail, String fullName);
}
