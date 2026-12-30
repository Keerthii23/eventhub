package com.eventhub.account.controller;

import com.eventhub.account.dto.AccountResponse;
import com.eventhub.account.dto.RegisterAccountRequest;
import com.eventhub.account.dto.UpdateProfileRequest;
import com.eventhub.account.dto.ChangePasswordRequest;
import com.eventhub.account.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registration and authenticated profile endpoints for EventHub accounts. */
@RestController
@RequestMapping("/api/v1/auth")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse register(@Valid @RequestBody RegisterAccountRequest request) {
        return accountService.register(request);
    }

    @PostMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal UserDetails attendee) {
        accountService.changePassword(attendee.getUsername(), request.currentPassword(), request.newPassword());
    }

    @PatchMapping("/me")
    public AccountResponse updateCurrentAccount(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal UserDetails attendee) {
        return accountService.updateCurrentAccount(attendee.getUsername(), request.fullName());
    }

    @GetMapping("/me")
    public AccountResponse getCurrentAccount(@AuthenticationPrincipal UserDetails attendee) {
        return accountService.getCurrentAccount(attendee.getUsername());
    }
}
