package com.eventhub.booking.controller;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizerBookingControllerTests {

    @Test
    void forwardsOptionalStatusAndAuthenticatedOrganizerToBookingService() {
        BookingService bookingService = mock(BookingService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        PageRequest pageable = PageRequest.of(0, 10);
        when(bookingService.getEventBookings(
                72L, "host@example.com", BookingStatus.CANCELLED, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        OrganizerBookingController controller = new OrganizerBookingController(bookingService);

        var response = controller.getEventBookings(
                72L, organizer, BookingStatus.CANCELLED, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingService).getEventBookings(
                72L, "host@example.com", BookingStatus.CANCELLED, pageable);
    }

    @Test
    void supportsUnfilteredOrganizerBookingListing() {
        BookingService bookingService = mock(BookingService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        PageRequest pageable = PageRequest.of(0, 20);
        when(bookingService.getEventBookings(72L, "host@example.com", null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        OrganizerBookingController controller = new OrganizerBookingController(bookingService);

        var response = controller.getEventBookings(72L, organizer, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingService).getEventBookings(72L, "host@example.com", null, pageable);
    }
}
