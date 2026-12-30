package com.eventhub.booking.controller;

import com.eventhub.booking.domain.BookingStatus;
import com.eventhub.booking.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.io.ByteArrayOutputStream;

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
        when(bookingService.searchEventBookings(
                72L, "host@example.com", BookingStatus.CANCELLED, "smith", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        OrganizerBookingController controller = new OrganizerBookingController(bookingService);

        var response = controller.getEventBookings(
                72L, organizer, BookingStatus.CANCELLED, "smith", null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingService).searchEventBookings(
                72L, "host@example.com", BookingStatus.CANCELLED, "smith", null, null, pageable);
    }

    @Test
    void supportsUnfilteredOrganizerBookingListing() {
        BookingService bookingService = mock(BookingService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        PageRequest pageable = PageRequest.of(0, 20);
        when(bookingService.searchEventBookings(72L, "host@example.com", null, null, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        OrganizerBookingController controller = new OrganizerBookingController(bookingService);

        var response = controller.getEventBookings(72L, organizer, null, null, null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingService).searchEventBookings(72L, "host@example.com", null, null, null, null, pageable);
    }
    @Test
    void forwardsAttendeeSearchAlongsideStatusAndOrganizerScope() {
        BookingService bookingService = mock(BookingService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        PageRequest pageable = PageRequest.of(0, 15);
        when(bookingService.searchEventBookings(
                72L, "host@example.com", BookingStatus.CONFIRMED, " alex@example.com ", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        OrganizerBookingController controller = new OrganizerBookingController(bookingService);

        var response = controller.getEventBookings(
                72L, organizer, BookingStatus.CONFIRMED, " alex@example.com ", null, null, pageable);

        assertThat(response.getContent()).isEmpty();
        verify(bookingService).searchEventBookings(
                72L, "host@example.com", BookingStatus.CONFIRMED, " alex@example.com ", null, null, pageable);
    }

    @Test
    void appliesStatusFilterToOrganizerAttendeeExport() throws Exception {
        BookingService bookingService = mock(BookingService.class);
        UserDetails organizer = mock(UserDetails.class);
        when(organizer.getUsername()).thenReturn("host@example.com");
        PageRequest pageable = PageRequest.of(0, 500,
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "bookedAt"));
        when(bookingService.exportEventAttendees(
                72L, "host@example.com", BookingStatus.CANCELLED, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        OrganizerBookingController controller = new OrganizerBookingController(bookingService);

        var response = controller.exportEventAttendees(72L, organizer, BookingStatus.CANCELLED, null, null);
        response.getBody().writeTo(new ByteArrayOutputStream());

        verify(bookingService).exportEventAttendees(
                72L, "host@example.com", BookingStatus.CANCELLED, null, null, pageable);
    }

}