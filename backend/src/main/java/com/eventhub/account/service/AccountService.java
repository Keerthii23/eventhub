package com.eventhub.account.service;

import com.eventhub.account.dto.AccountResponse;
import com.eventhub.account.dto.RegisterAccountRequest;

/** Application operations for account registration. */
public interface AccountService {

    AccountResponse register(RegisterAccountRequest request);
}
