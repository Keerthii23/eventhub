package com.eventhub.event.exception;

import com.eventhub.account.exception.AccountNotFoundException;
import com.eventhub.account.exception.EmailAlreadyRegisteredException;
import com.eventhub.account.exception.PasswordChangeRejectedException;
import com.eventhub.booking.exception.BookingNotFoundException;
import com.eventhub.booking.exception.BookingStateConflictException;
import com.eventhub.booking.exception.EventCapacityExceededException;
import com.eventhub.booking.exception.TicketNotFoundException;
import com.eventhub.booking.exception.TicketStateConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Converts application and request failures into consistent API responses. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({EventNotFoundException.class, BookingNotFoundException.class,
            TicketNotFoundException.class, AccountNotFoundException.class})
    public ResponseEntity<ApiError> handleResourceNotFound(RuntimeException exception) {
        return buildError(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    @ExceptionHandler({EventStateConflictException.class, EventCapacityExceededException.class,
            TicketStateConflictException.class, BookingStateConflictException.class,
            EmailAlreadyRegisteredException.class, PasswordChangeRejectedException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException exception) {
        return buildError(HttpStatus.CONFLICT, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        exception.getBindingResult().getGlobalErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getObjectName(), error.getDefaultMessage()));
        return buildError(HttpStatus.BAD_REQUEST, "Request validation failed", fieldErrors);
    }

    private ResponseEntity<ApiError> buildError(
            HttpStatus status, String message, Map<String, String> fieldErrors) {
        ApiError response = new ApiError(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                fieldErrors
        );
        return ResponseEntity.status(status).body(response);
    }
}
