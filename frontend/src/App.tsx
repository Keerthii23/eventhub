import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import './app.css';

type EventItem = {
  id: number;
  title: string;
  description: string | null;
  venue: string;
  startAt: string;
  endAt: string;
  capacity: number;
  status: 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
};

type AccountProfile = {
  id: number;
  fullName: string;
  email: string;
  role: 'ATTENDEE' | 'ORGANIZER';
  createdAt: string;
};

type BookingTicket = { ticketCode: string; status: string };

type BookingConfirmation = {
  bookingReference: string;
  eventTitle: string;
  quantity: number;
  tickets: BookingTicket[];
};

type BookingRecord = BookingConfirmation & {
  id: number;
  attendeeName: string;
  attendeeEmail: string;
  status: 'CONFIRMED' | 'CANCELLED';
  bookedAt: string;
};

type BookingPage = {
  content: BookingRecord[];
  number: number;
  totalPages: number;
  totalElements: number;
};

type EventPage = {
  content: EventItem[];
  totalPages: number;
  number: number;
  totalElements: number;
  first: boolean;
  last: boolean;
};

type OrganizerEventAnalytics = {
  eventId: number;
  eventTitle: string;
  eventStatus: EventItem['status'];
  capacity: number;
  confirmedBookings: number;
  cancelledBookings: number;
  registeredAttendees: number;
  activeTickets: number;
  checkedInTickets: number;
  remainingCapacity: number;
};

type OrganizerDashboardSummary = {
  totalEvents: number;
  draftEvents: number;
  publishedEvents: number;
  cancelledEvents: number;
  totalCapacity: number;
  confirmedBookings: number;
  cancelledBookings: number;
  registeredAttendees: number;
  activeTickets: number;
  checkedInTickets: number;
  remainingCapacity: number;
};

type ApiError = { message?: string };

const dateFormatter = new Intl.DateTimeFormat('en', {
  weekday: 'short',
  month: 'short',
  day: 'numeric',
  year: 'numeric',
});

const timeFormatter = new Intl.DateTimeFormat('en', {
  hour: 'numeric',
  minute: '2-digit',
});

function formatDate(value: string): string {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? 'Date to be announced' : dateFormatter.format(date);
}

function formatTime(value: string): string {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? '' : timeFormatter.format(date);
}

function toDateTimeLocal(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '';
  const offset = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - offset).toISOString().slice(0, 16);
}

function createBasicAuthorization(email: string, password: string): string {
  const bytes = new TextEncoder().encode(`${email}:${password}`);
  let binary = '';
  bytes.forEach((byte) => { binary += String.fromCharCode(byte); });
  return `Basic ${btoa(binary)}`;
}

function App() {
  const [events, setEvents] = useState<EventItem[]>([]);
  const [draftSearch, setDraftSearch] = useState('');
  const [search, setSearch] = useState('');
  const [eventFromDate, setEventFromDate] = useState('');
  const [eventToDate, setEventToDate] = useState('');
  const [eventSort, setEventSort] = useState<'startAt,asc' | 'startAt,desc'>('startAt,asc');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalEvents, setTotalEvents] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadKey, setReloadKey] = useState(0);
  const [selectedEvent, setSelectedEvent] = useState<EventItem | null>(null);
  const [account, setAccount] = useState<AccountProfile | null>(null);
  const [authorization, setAuthorization] = useState('');
  const [authMode, setAuthMode] = useState<'register' | 'sign-in'>('register');
  const [authFullName, setAuthFullName] = useState('');
  const [registrationRole, setRegistrationRole] = useState<'ATTENDEE' | 'ORGANIZER'>('ATTENDEE');
  const [authEmail, setAuthEmail] = useState('');
  const [authPassword, setAuthPassword] = useState('');
  const [authLoading, setAuthLoading] = useState(false);
  const [authError, setAuthError] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [bookingLoading, setBookingLoading] = useState(false);
  const [bookingError, setBookingError] = useState('');
  const [bookingConfirmation, setBookingConfirmation] = useState<BookingConfirmation | null>(null);
  const [showBookingHistory, setShowBookingHistory] = useState(false);
  const [bookings, setBookings] = useState<BookingRecord[]>([]);
  const [bookingsPage, setBookingsPage] = useState(0);
  const [bookingHistoryStatus, setBookingHistoryStatus] = useState<'ALL' | 'CONFIRMED' | 'CANCELLED'>('ALL');
  const [bookingHistorySearchInput, setBookingHistorySearchInput] = useState('');
  const [bookingHistorySearch, setBookingHistorySearch] = useState('');
  const [bookingsTotalPages, setBookingsTotalPages] = useState(0);
  const [bookingsLoading, setBookingsLoading] = useState(false);
  const [bookingHistoryExporting, setBookingHistoryExporting] = useState(false);
  const [bookingHistoryExportError, setBookingHistoryExportError] = useState('');
  const [bookingsError, setBookingsError] = useState('');
  const [bookingsReloadKey, setBookingsReloadKey] = useState(0);
  const [cancellingBookingId, setCancellingBookingId] = useState<number | null>(null);
  const [showOrganizerDashboard, setShowOrganizerDashboard] = useState(false);
  const [organizerEvents, setOrganizerEvents] = useState<EventItem[]>([]);
  const [organizerDashboardSummary, setOrganizerDashboardSummary] = useState<OrganizerDashboardSummary | null>(null);
  const [organizerStatusFilter, setOrganizerStatusFilter] = useState<'ALL' | EventItem['status']>('ALL');
  const [organizerSearchInput, setOrganizerSearchInput] = useState('');
  const [organizerSearch, setOrganizerSearch] = useState('');
  const [organizerEventsPage, setOrganizerEventsPage] = useState(0);
  const [organizerEventsTotalPages, setOrganizerEventsTotalPages] = useState(0);
  const [organizerEventsLoading, setOrganizerEventsLoading] = useState(false);
  const [organizerEventsError, setOrganizerEventsError] = useState('');
  const [organizerReloadKey, setOrganizerReloadKey] = useState(0);
  const [organizerActionId, setOrganizerActionId] = useState<number | null>(null);
  const [organizerFormOpen, setOrganizerFormOpen] = useState(false);
  const [editingOrganizerEventId, setEditingOrganizerEventId] = useState<number | null>(null);
  const [organizerTitle, setOrganizerTitle] = useState('');
  const [organizerDescription, setOrganizerDescription] = useState('');
  const [organizerVenue, setOrganizerVenue] = useState('');
  const [organizerStartAt, setOrganizerStartAt] = useState('');
  const [organizerEndAt, setOrganizerEndAt] = useState('');
  const [organizerCapacity, setOrganizerCapacity] = useState(50);
  const [organizerSaving, setOrganizerSaving] = useState(false);
  const [selectedAttendeeEventId, setSelectedAttendeeEventId] = useState<number | null>(null);
  const [organizerAttendeeBookings, setOrganizerAttendeeBookings] = useState<BookingRecord[]>([]);
  const [organizerAttendeePage, setOrganizerAttendeePage] = useState(0);
  const [organizerAttendeeTotalPages, setOrganizerAttendeeTotalPages] = useState(0);
  const [organizerAttendeeTotalElements, setOrganizerAttendeeTotalElements] = useState(0);
  const [organizerAttendeesLoading, setOrganizerAttendeesLoading] = useState(false);
  const [organizerAttendeesError, setOrganizerAttendeesError] = useState('');
  const [organizerExportingEventId, setOrganizerExportingEventId] = useState<number | null>(null);
  const [organizerDashboardExporting, setOrganizerDashboardExporting] = useState(false);
  const [checkingInTicketCode, setCheckingInTicketCode] = useState<string | null>(null);
  const [organizerAnalytics, setOrganizerAnalytics] = useState<Record<number, OrganizerEventAnalytics>>({});
  const [organizerAnalyticsLoadingId, setOrganizerAnalyticsLoadingId] = useState<number | null>(null);
  const [organizerAnalyticsError, setOrganizerAnalyticsError] = useState('');

  const organizerEventCounts = {
    total: organizerEvents.length,
    drafts: organizerEvents.filter((event) => event.status === 'DRAFT').length,
    published: organizerEvents.filter((event) => event.status === 'PUBLISHED').length,
    cancelled: organizerEvents.filter((event) => event.status === 'CANCELLED').length,
    capacity: organizerEvents.reduce((total, event) => total + event.capacity, 0),
  };
  const filteredOrganizerEvents = organizerEvents;

  useEffect(() => {
    const controller = new AbortController();

    async function loadEvents() {
      setLoading(true);
      setError('');
      const params = new URLSearchParams({ page: String(page), size: '9', sort: eventSort });
      if (search.trim()) params.set('search', search.trim());
      if (eventFromDate) params.set('fromDate', eventFromDate);
      if (eventToDate) params.set('toDate', eventToDate);

      try {
        const response = await fetch(`/api/v1/events?${params.toString()}`, {
          signal: controller.signal,
          headers: { Accept: 'application/json' },
        });
        if (!response.ok) {
          throw new Error(response.status === 503
            ? 'Event services are temporarily unavailable.'
            : 'We could not load events. Please try again.');
        }
        const result = (await response.json()) as EventPage;
        setEvents(result.content ?? []);
        setTotalPages(result.totalPages ?? 0);
        setTotalEvents(result.totalElements ?? 0);
      } catch (requestError) {
        if (requestError instanceof Error && requestError.name === 'AbortError') return;
        setError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
        setEvents([]);
        setTotalPages(0);
        setTotalEvents(0);
      } finally {
        if (!controller.signal.aborted) setLoading(false);
      }
    }

    void loadEvents();
    return () => controller.abort();
  }, [page, search, eventSort, eventFromDate, eventToDate, reloadKey]);

  useEffect(() => {
    if (!showOrganizerDashboard || account?.role !== 'ORGANIZER' || !authorization) return;
    const controller = new AbortController();
    async function loadOrganizerEvents() {
      setOrganizerEventsLoading(true);
      setOrganizerEventsError('');
      try {
        const params = new URLSearchParams({
          page: String(organizerEventsPage),
          size: '20',
          sort: 'startAt,desc',
        });
        if (organizerStatusFilter !== 'ALL') params.set('status', organizerStatusFilter);
        if (organizerSearch) params.set('search', organizerSearch);
        const response = await fetch('/api/v1/events/mine?' + params.toString(), { signal: controller.signal, headers: { Accept: 'application/json', Authorization: authorization } });
        const result = await response.json().catch(() => null) as EventPage & ApiError | null;
        if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
        if (!response.ok) throw new Error(result?.message || 'We could not load your events.');
        setOrganizerEvents(result?.content ?? []);
        setOrganizerEventsPage(result?.number ?? organizerEventsPage);
        setOrganizerEventsTotalPages(result?.totalPages ?? 0);
        const summaryResponse = await fetch('/api/v1/organizer/dashboard', {
          signal: controller.signal,
          headers: { Accept: 'application/json', Authorization: authorization },
        });
        const summary = await summaryResponse.json().catch(() => null) as OrganizerDashboardSummary & ApiError | null;
        if (summaryResponse.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
        if (!summaryResponse.ok) throw new Error(summary?.message || 'We could not load your organizer summary.');
        setOrganizerDashboardSummary(summary);
      } catch (requestError) {
        if (requestError instanceof Error && requestError.name === 'AbortError') return;
        setOrganizerDashboardSummary(null);
        setOrganizerEventsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
      } finally { if (!controller.signal.aborted) setOrganizerEventsLoading(false); }
    }
    void loadOrganizerEvents();
    return () => controller.abort();
  }, [showOrganizerDashboard, account, authorization, organizerReloadKey, organizerEventsPage, organizerStatusFilter, organizerSearch]);
  useEffect(() => {
    if (!showBookingHistory || !account || !authorization) return;
    const controller = new AbortController();

    async function loadBookings() {
      setBookingsLoading(true);
      setBookingsError('');
      const params = new URLSearchParams({
        page: String(bookingsPage),
        size: '10',
        sort: 'bookedAt,desc',
      });
      if (bookingHistoryStatus !== 'ALL') params.set('status', bookingHistoryStatus);
      if (bookingHistorySearch) params.set('search', bookingHistorySearch);

      try {
        const response = await fetch(`/api/v1/bookings?${params.toString()}`, {
          signal: controller.signal,
          headers: { Accept: 'application/json', Authorization: authorization },
        });
        const result = await response.json().catch(() => null) as BookingPage & ApiError | null;
        if (response.status === 401) {
          setAccount(null);
          setAuthorization('');
          setShowBookingHistory(false);
          throw new Error('Your sign-in has expired. Please sign in again.');
        }
        if (!response.ok) {
          throw new Error(result?.message || 'We could not load your bookings. Please try again.');
        }
        setBookings(result?.content ?? []);
        setBookingsTotalPages(result?.totalPages ?? 0);
      } catch (requestError) {
        if (requestError instanceof Error && requestError.name === 'AbortError') return;
        setBookingsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
      } finally {
        if (!controller.signal.aborted) setBookingsLoading(false);
      }
    }

    void loadBookings();
    return () => controller.abort();
  }, [showBookingHistory, account, authorization, bookingsPage, bookingsReloadKey, bookingHistoryStatus, bookingHistorySearch]);

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPage(0);
    setSearch(draftSearch.trim());
  }

  function handleOrganizerSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setOrganizerEventsPage(0);
    setOrganizerSearch(organizerSearchInput.trim());
  }

  function openBooking(event: EventItem) {
    setSelectedEvent(event);
    setBookingError('');
    setAuthError('');
    setBookingConfirmation(null);
    setQuantity(1);
  }

  function closeBooking() {
    if (bookingLoading || authLoading) return;
    setSelectedEvent(null);
    setBookingConfirmation(null);
    setBookingError('');
    setAuthError('');
  }

  async function handleAuthentication(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setAuthLoading(true);
    setAuthError('');

    const email = authEmail.trim().toLowerCase();
    const nextAuthorization = createBasicAuthorization(email, authPassword);

    try {
      const registering = authMode === 'register';
      const response = await fetch(registering ? '/api/v1/auth/register' : '/api/v1/auth/me', {
        method: registering ? 'POST' : 'GET',
        headers: {
          Accept: 'application/json',
          ...(registering ? { 'Content-Type': 'application/json' } : { Authorization: nextAuthorization }),
        },
        ...(registering ? {
          body: JSON.stringify({
            fullName: authFullName.trim(),
            email,
            password: authPassword,
            role: registrationRole,
          }),
        } : {}),
      });

      const result = await response.json().catch(() => null) as AccountProfile & ApiError | null;
      if (!response.ok) {
        const message = response.status === 401
          ? 'That email and password combination was not accepted.'
          : result?.message || 'We could not complete account setup. Please try again.';
        throw new Error(message);
      }
      if (!result?.email || !result.fullName) {
        throw new Error('The account response could not be read. Please try again.');
      }

      setAccount(result);
      setAuthorization(nextAuthorization);
      setAuthPassword('');
      setAuthError('');
    } catch (requestError) {
      setAuthError(requestError instanceof Error ? requestError.message : 'Something went wrong. Please try again.');
    } finally {
      setAuthLoading(false);
    }
  }

  function signOut() {
    setAccount(null);
    setAuthorization('');
    setAuthMode('sign-in');
    setAuthPassword('');
    setAuthError('');
    setBookingError('');
    setShowBookingHistory(false);
    setBookings([]);
  }

  function openMyBookings() {
    setSelectedEvent(null);
    setBookingConfirmation(null);
    setBookingsPage(0);
    setBookingsError('');
    setShowBookingHistory(true);
  }

  function handleBookingHistorySearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBookingsPage(0);
    setBookingHistorySearch(bookingHistorySearchInput.trim());
  }

  async function handleBookingHistoryExport() {
    if (!authorization) return;
    setBookingHistoryExporting(true);
    setBookingHistoryExportError('');
    try {
      const response = await fetch('/api/v1/bookings/export', {
        headers: { Accept: 'text/csv', Authorization: authorization },
      });
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) throw new Error('We could not export your booking history. Please try again.');
      const csv = await response.blob();
      const downloadUrl = URL.createObjectURL(csv);
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.download = 'eventhub-my-bookings.csv';
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.setTimeout(() => URL.revokeObjectURL(downloadUrl), 1000);
    } catch (requestError) {
      setBookingHistoryExportError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally {
      setBookingHistoryExporting(false);
    }
  }

  async function handleCancelBooking(bookingId: number) {
    if (!authorization) return;
    setCancellingBookingId(bookingId);
    setBookingsError('');
    try {
      const response = await fetch(`/api/v1/bookings/${bookingId}/cancel`, {
        method: 'PATCH',
        headers: { Accept: 'application/json', Authorization: authorization },
      });
      const result = await response.json().catch(() => null) as ApiError | null;
      if (!response.ok) {
        throw new Error(result?.message || 'This booking could not be cancelled.');
      }
      setBookingsReloadKey((current) => current + 1);
    } catch (requestError) {
      setBookingsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally {
      setCancellingBookingId(null);
    }
  }

  function openOrganizerDashboard() {
    setShowOrganizerDashboard(true);
    setShowBookingHistory(false);
    setOrganizerEventsError('');
  }

  function openOrganizerEventEditor(event: EventItem) {
    setEditingOrganizerEventId(event.id);
    setOrganizerTitle(event.title);
    setOrganizerDescription(event.description ?? '');
    setOrganizerVenue(event.venue);
    setOrganizerStartAt(toDateTimeLocal(event.startAt));
    setOrganizerEndAt(toDateTimeLocal(event.endAt));
    setOrganizerCapacity(event.capacity);
    setOrganizerFormOpen(true);
    setOrganizerEventsError('');
  }

  function duplicateOrganizerEvent(event: EventItem) {
    setEditingOrganizerEventId(null);
    setOrganizerTitle(('Copy of ' + event.title).slice(0, 150));
    setOrganizerDescription(event.description ?? '');
    setOrganizerVenue(event.venue);
    setOrganizerStartAt(toDateTimeLocal(event.startAt));
    setOrganizerEndAt(toDateTimeLocal(event.endAt));
    setOrganizerCapacity(event.capacity);
    setOrganizerFormOpen(true);
    setOrganizerEventsError('');
  }

  function resetOrganizerEventForm() {
    setEditingOrganizerEventId(null);
    setOrganizerTitle('');
    setOrganizerDescription('');
    setOrganizerVenue('');
    setOrganizerStartAt('');
    setOrganizerEndAt('');
    setOrganizerCapacity(50);
  }

  async function handleCreateOrganizerEvent(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!authorization) return;
    setOrganizerSaving(true);
    setOrganizerEventsError('');
    const editing = editingOrganizerEventId !== null;
    try {
      const response = await fetch(editing ? '/api/v1/events/' + editingOrganizerEventId : '/api/v1/events', {
        method: editing ? 'PUT' : 'POST',
        headers: { 'Content-Type': 'application/json', Accept: 'application/json', Authorization: authorization },
        body: JSON.stringify({ title: organizerTitle.trim(), description: organizerDescription.trim() || null, venue: organizerVenue.trim(), startAt: new Date(organizerStartAt).toISOString(), endAt: new Date(organizerEndAt).toISOString(), capacity: organizerCapacity }),
      });
      const result = await response.json().catch(() => null) as EventItem & ApiError | null;
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) throw new Error(result?.message || (editing ? 'We could not update this event.' : 'We could not create this event.'));
      resetOrganizerEventForm();
      setOrganizerFormOpen(false);
      setOrganizerReloadKey((current) => current + 1);
      setReloadKey((current) => current + 1);
    } catch (requestError) {
      setOrganizerEventsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally { setOrganizerSaving(false); }
  }

  async function handleOrganizerLifecycle(eventId: number, action: 'publish' | 'cancel') {
    if (!authorization) return;
    setOrganizerActionId(eventId);
    setOrganizerEventsError('');
    try {
      const response = await fetch('/api/v1/events/' + eventId + '/' + action, { method: 'PATCH', headers: { Accept: 'application/json', Authorization: authorization } });
      const result = await response.json().catch(() => null) as ApiError | null;
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) throw new Error(result?.message || 'We could not ' + action + ' this event.');
      setOrganizerReloadKey((current) => current + 1);
      setReloadKey((current) => current + 1);
    } catch (requestError) {
      setOrganizerEventsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally { setOrganizerActionId(null); }
  }
  async function loadOrganizerAnalytics(eventId: number) {
    if (!authorization) return;
    setOrganizerAnalyticsLoadingId(eventId);
    setOrganizerAnalyticsError('');
    try {
      const response = await fetch('/api/v1/organizer/events/' + eventId + '/analytics', { headers: { Accept: 'application/json', Authorization: authorization } });
      const result = await response.json().catch(() => null) as OrganizerEventAnalytics & ApiError | null;
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) throw new Error(result?.message || 'We could not load event analytics.');
      setOrganizerAnalytics((current) => ({ ...current, [eventId]: result as OrganizerEventAnalytics }));
    } catch (requestError) {
      setOrganizerAnalyticsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally { setOrganizerAnalyticsLoadingId(null); }
  }
  async function loadOrganizerAttendees(eventId: number, requestedPage = 0) {
    if (!authorization) return;
    setSelectedAttendeeEventId(eventId);
    setOrganizerAttendeesLoading(true);
    setOrganizerAttendeesError('');
    try {
      const response = await fetch('/api/v1/organizer/events/' + eventId + '/bookings?page=' + requestedPage + '&size=20&sort=bookedAt,desc', { headers: { Accept: 'application/json', Authorization: authorization } });
      const result = await response.json().catch(() => null) as BookingPage & ApiError | null;
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) throw new Error(result?.message || 'We could not load attendee bookings.');
      setOrganizerAttendeeBookings(result?.content ?? []);
      setOrganizerAttendeePage(result?.number ?? requestedPage);
      setOrganizerAttendeeTotalPages(result?.totalPages ?? 0);
      setOrganizerAttendeeTotalElements(result?.totalElements ?? 0);
    } catch (requestError) {
      setOrganizerAttendeesError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
      setOrganizerAttendeeBookings([]);
      setOrganizerAttendeeTotalPages(0);
      setOrganizerAttendeeTotalElements(0);
    } finally { setOrganizerAttendeesLoading(false); }
  }

  async function handleOrganizerAttendeeExport(eventId: number) {
    if (!authorization) return;
    setOrganizerExportingEventId(eventId);
    setOrganizerAttendeesError('');
    try {
      const response = await fetch('/api/v1/organizer/events/' + eventId + '/bookings/export', {
        headers: { Accept: 'text/csv', Authorization: authorization },
      });
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) {
        const result = await response.json().catch(() => null) as ApiError | null;
        throw new Error(result?.message || 'We could not export attendee bookings.');
      }
      const csv = await response.blob();
      const downloadUrl = URL.createObjectURL(csv);
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.download = 'event-' + eventId + '-attendees.csv';
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.setTimeout(() => URL.revokeObjectURL(downloadUrl), 1000);
    } catch (requestError) {
      setOrganizerAttendeesError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally {
      setOrganizerExportingEventId(null);
    }
  }

  async function handleOrganizerDashboardExport() {
    if (!authorization) return;
    setOrganizerDashboardExporting(true);
    setOrganizerEventsError('');
    try {
      const response = await fetch('/api/v1/organizer/dashboard/export', {
        headers: { Accept: 'text/csv', Authorization: authorization },
      });
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) {
        const result = await response.json().catch(() => null) as ApiError | null;
        throw new Error(result?.message || 'We could not export your dashboard summary.');
      }
      const csv = await response.blob();
      const downloadUrl = URL.createObjectURL(csv);
      const link = document.createElement('a');
      link.href = downloadUrl;
      link.download = 'eventhub-organizer-dashboard.csv';
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.setTimeout(() => URL.revokeObjectURL(downloadUrl), 1000);
    } catch (requestError) {
      setOrganizerEventsError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally {
      setOrganizerDashboardExporting(false);
    }
  }

  async function handleOrganizerCheckIn(ticketCode: string) {
    if (!authorization || selectedAttendeeEventId === null) return;
    setCheckingInTicketCode(ticketCode);
    setOrganizerAttendeesError('');
    try {
      const response = await fetch('/api/v1/tickets/check-in', { method: 'PATCH', headers: { 'Content-Type': 'application/json', Accept: 'application/json', Authorization: authorization }, body: JSON.stringify({ ticketCode }) });
      const result = await response.json().catch(() => null) as ApiError | null;
      if (response.status === 401) { signOut(); throw new Error('Your sign-in has expired. Please sign in again.'); }
      if (!response.ok) throw new Error(result?.message || 'Ticket check-in failed.');
      await loadOrganizerAttendees(selectedAttendeeEventId, organizerAttendeePage);
    } catch (requestError) {
      setOrganizerAttendeesError(requestError instanceof Error ? requestError.message : 'Something went wrong.');
    } finally { setCheckingInTicketCode(null); }
  }
  async function handleBooking(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedEvent || !account || !authorization) return;
    setBookingLoading(true);
    setBookingError('');
    try {
      const response = await fetch('/api/v1/bookings', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          Authorization: authorization,
        },
        body: JSON.stringify({
          eventId: selectedEvent.id,
          quantity,
        }),
      });
      const result = await response.json().catch(() => null) as BookingConfirmation & ApiError | null;
      if (response.status === 401) {
        signOut();
        throw new Error('Your sign-in has expired. Please sign in again to reserve your place.');
      }
      if (!response.ok) {
        const message = result?.message || (response.status === 409
          ? 'This event no longer has enough available places. Please adjust your ticket quantity.'
          : 'We could not complete your booking. Please try again.');
        throw new Error(message);
      }
      if (!result?.bookingReference || !Array.isArray(result.tickets)) {
        throw new Error('The booking was submitted, but its confirmation could not be read. Please contact the event team before retrying.');
      }
      setBookingConfirmation(result);
    } catch (requestError) {
      setBookingError(requestError instanceof Error ? requestError.message : 'Something went wrong. Please try again.');
    } finally {
      setBookingLoading(false);
    }
  }

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="/" aria-label="EventHub home">
          <span className="brand-mark" aria-hidden="true">e</span>
          <span>eventhub</span>
        </a>
        <nav className="top-nav" aria-label="Main navigation">
          <a className="nav-active" href="#discover">Discover</a>
          <a href="#about">How it works</a>
          {account && <button className="nav-action" type="button" onClick={openMyBookings}>My bookings</button>}
          {account?.role === 'ORGANIZER' && <button className="nav-action" type="button" onClick={openOrganizerDashboard}>Organizer studio</button>}
        </nav>
        <a className="organizer-link" href="mailto:hello@eventhub.example">Host an event <span aria-hidden="true">↗</span></a>
      </header>

      <section className="hero">
        <div className="hero-content">
          <p className="eyebrow"><span className="eyebrow-dot" /> FIND YOUR PEOPLE</p>
          <h1>Good things happen<br /><em>when we gather.</em></h1>
          <p className="hero-description">
            Discover local experiences, learn something new, and make memories worth sharing.
          </p>
          <a className="hero-cta" href="#discover">Explore upcoming events <span aria-hidden="true">↓</span></a>
        </div>
        <div className="hero-art" aria-hidden="true">
          <div className="art-circle art-circle-one" />
          <div className="art-circle art-circle-two" />
          <div className="art-card">
            <span className="art-card-label">YOUR NEXT CHAPTER</span>
            <span className="art-card-title">Meet.<br />Make.<br /><i>Remember.</i></span>
            <span className="art-card-spark">✳</span>
          </div>
          <span className="art-note">A little more<br />life, offline.</span>
        </div>
      </section>

      <section className="discovery-section" id="discover">
        <div className="section-heading">
          <div>
            <p className="eyebrow">CURATED FOR CURIOUS MINDS</p>
            <h2>Find your next <em>favourite.</em></h2>
          </div>
          <p className="results-count">{loading ? 'Finding events…' : `${totalEvents} ${totalEvents === 1 ? 'experience' : 'experiences'} to explore`}</p>
        </div>

        <form className="search-form" onSubmit={handleSearch} role="search">
          <span className="search-icon" aria-hidden="true">⌕</span>
          <label className="visually-hidden" htmlFor="event-search">Search events</label>
          <input
            id="event-search"
            type="search"
            value={draftSearch}
            onChange={(event) => setDraftSearch(event.target.value)}
            placeholder="Try “music”, “workshop”, or “technology”…"
          />
          {draftSearch && (
            <button className="clear-search" type="button" onClick={() => { setDraftSearch(''); setSearch(''); setPage(0); }}>
              Clear
            </button>
          )}
          <div className="event-date-filters">
            <label htmlFor="event-from-date">From <input id="event-from-date" type="date" value={eventFromDate} max={eventToDate || undefined} onChange={(event) => { setEventFromDate(event.target.value); setPage(0); }} /></label>
            <label htmlFor="event-to-date">To <input id="event-to-date" type="date" value={eventToDate} min={eventFromDate || undefined} onChange={(event) => { setEventToDate(event.target.value); setPage(0); }} /></label>
          </div>
          <label className="visually-hidden" htmlFor="event-sort">Sort events</label>
          <select id="event-sort" className="event-sort-select" value={eventSort} onChange={(event) => { setEventSort(event.target.value as 'startAt,asc' | 'startAt,desc'); setPage(0); }}>
            <option value="startAt,asc">Soonest first</option>
            <option value="startAt,desc">Latest first</option>
          </select>
          {(eventFromDate || eventToDate) && <button className="clear-search" type="button" onClick={() => { setEventFromDate(''); setEventToDate(''); setPage(0); }}>Clear dates</button>}
          <button className="search-button" type="submit">Search <span aria-hidden="true">→</span></button>
        </form>

        {error && (
          <div className="state-panel error-panel" role="alert">
            <span className="state-icon" aria-hidden="true">!</span>
            <h3>We hit a small snag</h3>
            <p>{error}</p>
            <button className="text-button" type="button" onClick={() => setReloadKey((current) => current + 1)}>Try again</button>
          </div>
        )}

        {!error && loading && (
          <div className="event-grid" aria-label="Loading events" aria-busy="true">
            {Array.from({ length: 6 }, (_, index) => <div className="event-skeleton" key={index} />)}
          </div>
        )}

        {!error && !loading && events.length > 0 && (
          <>
            <div className="event-grid">
              {events.map((event, index) => (
                <article className="event-card" key={event.id}>
                  <div className={`event-art event-art-${index % 4}`}>
                    <span className="event-art-number">{String(index + 1 + page * 9).padStart(2, '0')}</span>
                    <span className="event-art-symbol" aria-hidden="true">{['✳', '◒', '✦', '◈'][index % 4]}</span>
                    <span className="event-art-caption">EVENTHUB PICKS</span>
                  </div>
                  <div className="event-details">
                    <p className="event-date">{formatDate(event.startAt)} <span>·</span> {formatTime(event.startAt)}</p>
                    <h3>{event.title}</h3>
                    <p className="event-description">{event.description || 'A new experience is waiting. Explore the details and save your place.'}</p>
                    <div className="event-meta">
                      <span><span aria-hidden="true">⌖</span> {event.venue}</span>
                      <span>{event.capacity} spots</span>
                    </div>
                    <button className="booking-button" type="button" onClick={() => openBooking(event)}>
                      Reserve your place <span aria-hidden="true">→</span>
                    </button>
                  </div>
                </article>
              ))}
            </div>
            {totalPages > 1 && (
              <div className="pagination" aria-label="Event pages">
                <button type="button" disabled={page === 0} onClick={() => setPage((current) => current - 1)}>← Previous</button>
                <span>Page {page + 1} of {totalPages}</span>
                <button type="button" disabled={page + 1 >= totalPages} onClick={() => setPage((current) => current + 1)}>Next →</button>
              </div>
            )}
          </>
        )}

        {!error && !loading && events.length === 0 && (
          <div className="state-panel empty-panel">
            <span className="state-icon" aria-hidden="true">✳</span>
            <h3>{search || eventFromDate || eventToDate ? 'No matches just yet' : 'The calendar is taking shape'}</h3>
            <p>{search || eventFromDate || eventToDate ? 'Try another keyword, adjust the date range, or clear your filters.' : 'There are no published events to show right now. Check back soon for something exciting.'}</p>
            {(search || eventFromDate || eventToDate) && <button className="text-button" type="button" onClick={() => { setDraftSearch(''); setSearch(''); setEventFromDate(''); setEventToDate(''); setPage(0); }}>Show all events</button>}
          </div>
        )}
      </section>

      <section className="about-strip" id="about">
        <div><p className="eyebrow">LESS SCROLLING. MORE LIVING.</p><h2>Make plans that<br /><em>mean something.</em></h2></div>
        <p>From thoughtful workshops to unforgettable meetups, EventHub brings the right people and experiences together.</p>
      </section>

      <footer className="footer">
        <a className="brand footer-brand" href="/"><span className="brand-mark" aria-hidden="true">e</span><span>eventhub</span></a>
        <span>Discover. Connect. Experience.</span>
        <span>© {new Date().getFullYear()} EventHub</span>
      </footer>

      {selectedEvent && (
        <div className="booking-overlay" role="presentation" onMouseDown={(event) => {
          if (event.target === event.currentTarget) closeBooking();
        }}>
          <section className="booking-dialog" role="dialog" aria-modal="true" aria-labelledby="booking-title">
            <button className="booking-close" type="button" aria-label="Close booking" onClick={closeBooking} disabled={bookingLoading || authLoading}>×</button>
            {!bookingConfirmation ? (
              <>
                <p className="eyebrow">SAVE YOUR PLACE</p>
                <h2 id="booking-title">Book your <em>experience.</em></h2>
                <p className="booking-event-name">{selectedEvent.title}</p>
                <p className="booking-event-meta">{formatDate(selectedEvent.startAt)} · {selectedEvent.venue}</p>

                {account ? (
                  <>
                    <div className="signed-in-account">
                      <div>
                        <span>SIGNED IN AS</span>
                        <strong>{account.fullName}</strong>
                        <small>{account.email}</small>
                      </div>
                      <div className="signed-in-actions">
                        <button type="button" onClick={openMyBookings} disabled={bookingLoading}>My bookings</button>
                        <button type="button" onClick={signOut} disabled={bookingLoading}>Sign out</button>
                      </div>
                    </div>
                    <form className="booking-form" onSubmit={handleBooking}>
                      <label htmlFor="ticket-quantity">Number of tickets</label>
                      <input id="ticket-quantity" type="number" min={1} step={1} required value={quantity} onChange={(event) => setQuantity(Math.max(1, Number(event.target.value)))} />
                      {bookingError && <p className="booking-error" role="alert">{bookingError}</p>}
                      <button className="booking-submit" type="submit" disabled={bookingLoading || quantity < 1 || !Number.isInteger(quantity)}>
                        {bookingLoading ? 'Confirming reservation…' : 'Confirm booking'}
                      </button>
                    </form>
                    <p className="booking-note">Your reservation is linked to this account.</p>
                  </>
                ) : (
                  <>
                    <div className="auth-tabs" role="group" aria-label="Account action">
                      <button type="button" className={authMode === 'register' ? 'auth-tab-active' : ''} onClick={() => { setAuthMode('register'); setAuthError(''); }}>Create account</button>
                      <button type="button" className={authMode === 'sign-in' ? 'auth-tab-active' : ''} onClick={() => { setAuthMode('sign-in'); setAuthError(''); }}>Sign in</button>
                    </div>
                    <form className="booking-form" onSubmit={handleAuthentication}>
                      {authMode === 'register' && (
                        <>
                          <label htmlFor="account-name">Full name</label>
                          <input id="account-name" autoComplete="name" required maxLength={120} value={authFullName} onChange={(event) => setAuthFullName(event.target.value)} placeholder="Your name" />
                          <label htmlFor="account-role">I want to join as</label>
                          <select id="account-role" value={registrationRole} onChange={(event) => setRegistrationRole(event.target.value as 'ATTENDEE' | 'ORGANIZER')}>
                            <option value="ATTENDEE">Attendee — discover and book events</option>
                            <option value="ORGANIZER">Organizer — create and manage my events</option>
                          </select>
                        </>
                      )}
                      <label htmlFor="account-email">Email address</label>
                      <input id="account-email" type="email" autoComplete="email" required maxLength={254} value={authEmail} onChange={(event) => setAuthEmail(event.target.value)} placeholder="you@example.com" />
                      <label htmlFor="account-password">Password</label>
                      <input id="account-password" type="password" autoComplete={authMode === 'register' ? 'new-password' : 'current-password'} required minLength={8} maxLength={72} value={authPassword} onChange={(event) => setAuthPassword(event.target.value)} placeholder="At least 8 characters" />
                      {authError && <p className="booking-error" role="alert">{authError}</p>}
                      <button className="booking-submit" type="submit" disabled={authLoading}>
                        {authLoading ? 'Please wait…' : authMode === 'register' ? 'Create account and continue' : 'Sign in and continue'}
                      </button>
                    </form>
                    <p className="booking-note">Your sign-in is kept only in this open page and is cleared when you refresh or close it.</p>
                  </>
                )}
              </>
            ) : (
              <div className="booking-success" aria-live="polite">
                <span className="booking-success-mark" aria-hidden="true">✓</span>
                <p className="eyebrow">YOU’RE ON THE LIST</p>
                <h2 id="booking-title">Booking <em>confirmed.</em></h2>
                <p>{bookingConfirmation.eventTitle} · {bookingConfirmation.quantity} {bookingConfirmation.quantity === 1 ? 'ticket' : 'tickets'}</p>
                <div className="booking-reference"><span>BOOKING REFERENCE</span><strong>{bookingConfirmation.bookingReference}</strong></div>
                <div className="ticket-list">
                  <h3>Your ticket codes</h3>
                  {bookingConfirmation.tickets.map((ticket) => <p key={ticket.ticketCode}>{ticket.ticketCode}</p>)}
                </div>
                <button className="booking-submit" type="button" onClick={closeBooking}>Done</button>
              </div>
            )}
          </section>
        </div>
      )}

      {showOrganizerDashboard && account?.role === 'ORGANIZER' && (
        <div className="booking-overlay" role="presentation" onMouseDown={(event) => {
          if (event.target === event.currentTarget && !organizerSaving && organizerActionId === null) setShowOrganizerDashboard(false);
        }}>
          <section className="booking-dialog organizer-dialog" role="dialog" aria-modal="true" aria-labelledby="organizer-dashboard-title">
            <button className="booking-close" type="button" aria-label="Close organizer studio" onClick={() => setShowOrganizerDashboard(false)} disabled={organizerSaving || organizerActionId !== null}>×</button>
            <p className="eyebrow">YOUR EVENTS, YOUR COMMUNITY</p>
            <h2 id="organizer-dashboard-title">Organizer <em>studio.</em></h2>
            <div className="organizer-toolbar">
              <p className="booking-event-meta">{organizerEvents.length} events in your workspace</p>
              <div className="organizer-toolbar-actions">
                <button className="organizer-export-dashboard" type="button" onClick={() => void handleOrganizerDashboardExport()} disabled={organizerDashboardExporting || organizerEventsLoading}>
                  {organizerDashboardExporting ? 'Preparing CSV…' : '↓ Export summary'}
                </button>
                <button className="booking-submit organizer-create-toggle" type="button" onClick={() => { if (organizerFormOpen) { resetOrganizerEventForm(); setOrganizerFormOpen(false); } else { resetOrganizerEventForm(); setOrganizerFormOpen(true); } }}>{organizerFormOpen ? 'Close form' : '＋ Create event'}</button>
              </div>
            </div>
            {!organizerEventsLoading && organizerEvents.length > 0 && (
              <>
                <div className="organizer-overview-grid" aria-label="Organizer workspace overview">
                  <div><strong>{(organizerDashboardSummary?.totalEvents ?? organizerEventCounts.total).toLocaleString()}</strong><span>Total events</span></div>
                  <div><strong>{(organizerDashboardSummary?.publishedEvents ?? organizerEventCounts.published).toLocaleString()}</strong><span>Published</span></div>
                  <div><strong>{(organizerDashboardSummary?.draftEvents ?? organizerEventCounts.drafts).toLocaleString()}</strong><span>Drafts</span></div>
                  <div><strong>{(organizerDashboardSummary?.cancelledEvents ?? organizerEventCounts.cancelled).toLocaleString()}</strong><span>Cancelled</span></div>
                  <div><strong>{(organizerDashboardSummary?.totalCapacity ?? organizerEventCounts.capacity).toLocaleString()}</strong><span>Total capacity</span></div>
                  <div><strong>{(organizerDashboardSummary?.registeredAttendees ?? 0).toLocaleString()}</strong><span>Registered attendees</span></div>
                  <div><strong>{(organizerDashboardSummary?.confirmedBookings ?? 0).toLocaleString()}</strong><span>Confirmed bookings</span></div>
                  <div><strong>{(organizerDashboardSummary?.checkedInTickets ?? 0).toLocaleString()}</strong><span>Checked in</span></div>
                  <div><strong>{(organizerDashboardSummary?.remainingCapacity ?? 0).toLocaleString()}</strong><span>Places remaining</span></div>
                </div>
                <form className="organizer-search-form" onSubmit={handleOrganizerSearch}>
                  <label className="visually-hidden" htmlFor="organizer-event-search">Search your events</label>
                  <input id="organizer-event-search" type="search" value={organizerSearchInput} onChange={(event) => setOrganizerSearchInput(event.target.value)} placeholder="Search event title or venue" />
                  <button type="submit">Search events</button>
                  {organizerSearch && <button type="button" className="organizer-search-clear" onClick={() => { setOrganizerSearchInput(''); setOrganizerSearch(''); setOrganizerEventsPage(0); }}>Clear</button>}
                </form>
                <div className="organizer-filter-bar" role="group" aria-label="Filter events by status">
                  {(['ALL', 'PUBLISHED', 'DRAFT', 'CANCELLED'] as const).map((status) => (
                    <button key={status} type="button" className={organizerStatusFilter === status ? 'organizer-filter-active' : ''} aria-pressed={organizerStatusFilter === status} onClick={() => { setOrganizerStatusFilter(status); setOrganizerEventsPage(0); }}>
                      {status === 'ALL' ? 'All events' : status.charAt(0) + status.slice(1).toLowerCase()}
                      <span>{status === 'ALL'
                        ? (organizerDashboardSummary?.totalEvents ?? organizerEventCounts.total)
                        : status === 'PUBLISHED'
                          ? (organizerDashboardSummary?.publishedEvents ?? organizerEventCounts.published)
                          : status === 'DRAFT'
                            ? (organizerDashboardSummary?.draftEvents ?? organizerEventCounts.drafts)
                            : (organizerDashboardSummary?.cancelledEvents ?? organizerEventCounts.cancelled)}</span>
                    </button>
                  ))}
                </div>
              </>
            )}
            {organizerEventsError && <p className="booking-error" role="alert">{organizerEventsError}</p>}
            {organizerFormOpen && (
              <form className="booking-form organizer-create-form" onSubmit={handleCreateOrganizerEvent}>
                <label htmlFor="organizer-event-title">Event title</label>
                <input id="organizer-event-title" required maxLength={150} value={organizerTitle} onChange={(event) => setOrganizerTitle(event.target.value)} />
                <label htmlFor="organizer-event-description">Description</label>
                <textarea id="organizer-event-description" rows={3} maxLength={2000} value={organizerDescription} onChange={(event) => setOrganizerDescription(event.target.value)} />
                <label htmlFor="organizer-event-venue">Venue</label>
                <input id="organizer-event-venue" required maxLength={180} value={organizerVenue} onChange={(event) => setOrganizerVenue(event.target.value)} />
                <label htmlFor="organizer-event-start">Starts</label>
                <input id="organizer-event-start" type="datetime-local" required value={organizerStartAt} onChange={(event) => setOrganizerStartAt(event.target.value)} />
                <label htmlFor="organizer-event-end">Ends</label>
                <input id="organizer-event-end" type="datetime-local" required min={organizerStartAt || undefined} value={organizerEndAt} onChange={(event) => setOrganizerEndAt(event.target.value)} />
                <label htmlFor="organizer-event-capacity">Capacity</label>
                <input id="organizer-event-capacity" type="number" min={1} max={100000} required value={organizerCapacity} onChange={(event) => setOrganizerCapacity(Number(event.target.value))} />
                <button className="booking-submit" type="submit" disabled={organizerSaving || !organizerStartAt || !organizerEndAt || new Date(organizerEndAt) <= new Date(organizerStartAt)}>{organizerSaving ? (editingOrganizerEventId === null ? 'Creating event…' : 'Saving changes…') : editingOrganizerEventId === null ? 'Create draft event' : 'Save event changes'}</button>
              </form>
            )}
            {organizerEventsLoading && <div className="booking-history-state">Loading your events…</div>}
            {!organizerEventsLoading && organizerEvents.length === 0 && !organizerSearch && organizerStatusFilter === 'ALL' && <div className="booking-history-state"><strong>No events yet</strong><span>Create your first draft event to get started.</span></div>}
            {!organizerEventsLoading && organizerEvents.length === 0 && (organizerSearch || organizerStatusFilter !== 'ALL') && <div className="booking-history-state"><strong>No matching events</strong><span>Try a different title, venue, or status filter.</span></div>}
            {!organizerEventsLoading && filteredOrganizerEvents.length > 0 && (
              <div className="organizer-event-list">
                {filteredOrganizerEvents.map((event) => (
                  <article className="booking-history-card organizer-event-card" key={event.id}>
                    <div className="booking-history-heading">
                      <div><h3>{event.title}</h3><p>{formatDate(event.startAt)} · {formatTime(event.startAt)} · {event.venue}</p></div>
                      <span className={'booking-status booking-status-' + event.status.toLowerCase()}>{event.status}</span>
                    </div>
                    <div className="organizer-event-meta"><span>{event.capacity} attendee places</span><span>Event #{event.id}</span></div>
                    {organizerAnalyticsError && <p className="booking-error" role="alert">{organizerAnalyticsError}</p>}
                    {organizerAnalytics[event.id] && (
                      <div className="organizer-analytics-grid" aria-label={'Analytics for ' + event.title}>
                        <div><strong>{organizerAnalytics[event.id].registeredAttendees}</strong><span>Registered</span></div>
                        <div><strong>{organizerAnalytics[event.id].confirmedBookings}</strong><span>Confirmed bookings</span></div>
                        <div><strong>{organizerAnalytics[event.id].checkedInTickets}</strong><span>Checked in</span></div>
                        <div><strong>{organizerAnalytics[event.id].activeTickets}</strong><span>Awaiting check-in</span></div>
                        <div><strong>{organizerAnalytics[event.id].remainingCapacity}</strong><span>Places remaining</span></div>
                        <div><strong>{organizerAnalytics[event.id].cancelledBookings}</strong><span>Cancelled bookings</span></div>
                        <div className="organizer-capacity-track" aria-label={organizerAnalytics[event.id].registeredAttendees + ' of ' + organizerAnalytics[event.id].capacity + ' places registered'}>
                          <span style={{ width: (organizerAnalytics[event.id].capacity > 0 ? Math.min(100, organizerAnalytics[event.id].registeredAttendees / organizerAnalytics[event.id].capacity * 100) : 0) + '%' }} />
                        </div>
                      </div>
                    )}
                    <div className="organizer-event-actions">
                      <button type="button" aria-label={'Create a draft copy of ' + event.title} title="Copy the event details into a new draft" onClick={() => duplicateOrganizerEvent(event)} disabled={organizerSaving}>Duplicate as draft</button>
                      <button type="button" onClick={() => void loadOrganizerAttendees(event.id)} disabled={organizerAttendeesLoading && selectedAttendeeEventId === event.id}>View attendees</button>
                      <button type="button" onClick={() => void handleOrganizerAttendeeExport(event.id)} disabled={organizerExportingEventId !== null}>{organizerExportingEventId === event.id ? 'Preparing CSV…' : 'Export attendees CSV'}</button>
                      <button type="button" onClick={() => void loadOrganizerAnalytics(event.id)} disabled={organizerAnalyticsLoadingId === event.id}>{organizerAnalyticsLoadingId === event.id ? 'Loading insights…' : 'View insights'}</button>
                      {event.status === 'DRAFT' && <button type="button" disabled={organizerActionId !== null || organizerSaving} onClick={() => openOrganizerEventEditor(event)}>Edit draft</button>}
                      {event.status === 'DRAFT' && <button type="button" disabled={organizerActionId !== null || organizerSaving} onClick={() => void handleOrganizerLifecycle(event.id, 'publish')}>{organizerActionId === event.id ? 'Updating…' : 'Publish event'}</button>}
                      {event.status === 'PUBLISHED' && <button type="button" disabled={organizerActionId !== null} onClick={() => void handleOrganizerLifecycle(event.id, 'cancel')}>{organizerActionId === event.id ? 'Updating…' : 'Cancel event'}</button>}
                    </div>
                    {selectedAttendeeEventId === event.id && (
                      <div className="organizer-attendee-panel">
                        {organizerAttendeesLoading && <p>Loading attendee reservations…</p>}
                        {organizerAttendeesError && <p className="booking-error" role="alert">{organizerAttendeesError}</p>}
                        {!organizerAttendeesLoading && !organizerAttendeesError && organizerAttendeeBookings.length === 0 && <p>No attendee reservations yet.</p>}
                        {!organizerAttendeesLoading && organizerAttendeeTotalElements > 0 && (
                          <div className="organizer-roster-summary" aria-live="polite">
                            Showing {organizerAttendeePage * 20 + 1}–{organizerAttendeePage * 20 + organizerAttendeeBookings.length} of {organizerAttendeeTotalElements} reservations
                          </div>
                        )}
                        {organizerAttendeeBookings.map((booking) => (
                          <div className="organizer-attendee-row" key={booking.id}>
                            <div><strong>{booking.attendeeName || booking.attendeeEmail}</strong><span>{booking.attendeeEmail} · {booking.quantity} {booking.quantity === 1 ? 'ticket' : 'tickets'} · {booking.status}</span></div>
                            <div className="organizer-ticket-actions">
                              {booking.tickets.map((ticket) => <div key={ticket.ticketCode}><code>{ticket.ticketCode.slice(0, 8)}…</code><span>{ticket.status}</span>{ticket.status === 'ACTIVE' && <button type="button" disabled={checkingInTicketCode !== null} onClick={() => void handleOrganizerCheckIn(ticket.ticketCode)}>{checkingInTicketCode === ticket.ticketCode ? 'Checking in…' : 'Check in'}</button>}</div>)}
                            </div>
                          </div>
                        ))}
                        {organizerAttendeeTotalPages > 1 && (
                          <nav className="organizer-roster-pagination" aria-label="Attendee roster pages">
                            <button type="button" disabled={organizerAttendeesLoading || organizerAttendeePage === 0} onClick={() => void loadOrganizerAttendees(event.id, organizerAttendeePage - 1)}>Previous</button>
                            <span>Page {organizerAttendeePage + 1} of {organizerAttendeeTotalPages}</span>
                            <button type="button" disabled={organizerAttendeesLoading || organizerAttendeePage + 1 >= organizerAttendeeTotalPages} onClick={() => void loadOrganizerAttendees(event.id, organizerAttendeePage + 1)}>Next</button>
                          </nav>
                        )}
                      </div>
                    )}
                  </article>
                ))}
              </div>
            )}
            {!organizerEventsLoading && organizerEventsTotalPages > 1 && (
              <nav className="organizer-event-pagination" aria-label="Organizer event pages">
                <button type="button" disabled={organizerEventsPage === 0} onClick={() => setOrganizerEventsPage((current) => Math.max(0, current - 1))}>Previous</button>
                <span>Page {organizerEventsPage + 1} of {organizerEventsTotalPages}</span>
                <button type="button" disabled={organizerEventsPage + 1 >= organizerEventsTotalPages} onClick={() => setOrganizerEventsPage((current) => current + 1)}>Next</button>
              </nav>
            )}
          </section>
        </div>
      )}
      {showBookingHistory && account && (
        <div className="booking-overlay" role="presentation" onMouseDown={(event) => {
          if (event.target === event.currentTarget && cancellingBookingId === null) setShowBookingHistory(false);
        }}>
          <section className="booking-dialog booking-history-dialog" role="dialog" aria-modal="true" aria-labelledby="booking-history-title">
            <button className="booking-close" type="button" aria-label="Close booking history" onClick={() => setShowBookingHistory(false)} disabled={cancellingBookingId !== null}>×</button>
            <p className="eyebrow">YOUR EVENT PLANS</p>
            <h2 id="booking-history-title">My <em>bookings.</em></h2>
            <p className="booking-event-meta">Reservations for {account.email}</p>
            <div className="booking-history-export">
              <button type="button" onClick={() => void handleBookingHistoryExport()} disabled={bookingHistoryExporting || bookingsLoading}>
                {bookingHistoryExporting ? 'Preparing CSV…' : '↓ Export booking history'}
              </button>
            </div>
            {bookingHistoryExportError && <p className="booking-error" role="alert">{bookingHistoryExportError}</p>}
            <form className="booking-history-search" onSubmit={handleBookingHistorySearch}>
              <label className="visually-hidden" htmlFor="booking-history-search">Search booking reference or event title</label>
              <input id="booking-history-search" type="search" value={bookingHistorySearchInput} onChange={(event) => setBookingHistorySearchInput(event.target.value)} placeholder="Search event or booking reference" />
              <button type="submit">Search</button>
              {bookingHistorySearch && <button type="button" className="booking-history-search-clear" onClick={() => { setBookingHistorySearchInput(''); setBookingHistorySearch(''); setBookingsPage(0); }}>Clear</button>}
            </form>
            <div className="booking-history-filters" role="group" aria-label="Filter bookings by status">
              {(['ALL', 'CONFIRMED', 'CANCELLED'] as const).map((status) => (
                <button key={status} type="button" className={bookingHistoryStatus === status ? 'booking-history-filter-active' : ''} aria-pressed={bookingHistoryStatus === status} onClick={() => { setBookingHistoryStatus(status); setBookingsPage(0); }}>
                  {status === 'ALL' ? 'All bookings' : status.charAt(0) + status.slice(1).toLowerCase()}
                </button>
              ))}
            </div>

            {bookingsLoading && <div className="booking-history-state" aria-live="polite">Loading your bookings…</div>}
            {!bookingsLoading && bookingsError && <p className="booking-error" role="alert">{bookingsError}</p>}
            {!bookingsLoading && !bookingsError && bookings.length === 0 && (
              <div className="booking-history-state">
                <strong>{bookingHistorySearch || bookingHistoryStatus !== 'ALL' ? 'No matching bookings' : 'No bookings yet'}</strong>
                <span>{bookingHistorySearch || bookingHistoryStatus !== 'ALL' ? 'Try another event title, booking reference, or status.' : 'Your event reservations will appear here.'}</span>
              </div>
            )}
            {!bookingsLoading && bookings.length > 0 && (
              <div className="booking-history-list">
                {bookings.map((booking) => (
                  <article className="booking-history-card" key={booking.id}>
                    <div className="booking-history-heading">
                      <div>
                        <h3>{booking.eventTitle}</h3>
                        <p>{formatDate(booking.bookedAt)} · {booking.quantity} {booking.quantity === 1 ? 'ticket' : 'tickets'}</p>
                      </div>
                      <span className={`booking-status booking-status-${booking.status.toLowerCase()}`}>{booking.status}</span>
                    </div>
                    <div className="booking-history-reference">
                      <span>BOOKING REFERENCE</span>
                      <strong>{booking.bookingReference}</strong>
                    </div>
                    <div className="booking-history-tickets">
                      <span>Tickets</span>
                      {booking.tickets.map((ticket) => (
                        <code key={ticket.ticketCode}>{ticket.ticketCode} · {ticket.status}</code>
                      ))}
                    </div>
                    {booking.status === 'CONFIRMED' && booking.tickets.every((ticket) => ticket.status === 'ACTIVE') && (
                      <button
                        className="history-cancel-button"
                        type="button"
                        onClick={() => void handleCancelBooking(booking.id)}
                        disabled={cancellingBookingId !== null}
                      >
                        {cancellingBookingId === booking.id ? 'Cancelling…' : 'Cancel booking'}
                      </button>
                    )}
                  </article>
                ))}
              </div>
            )}
            {bookingsTotalPages > 1 && (
              <div className="pagination booking-history-pagination" aria-label="Booking history pages">
                <button type="button" disabled={bookingsPage === 0 || bookingsLoading} onClick={() => setBookingsPage((current) => current - 1)}>← Previous</button>
                <span>Page {bookingsPage + 1} of {bookingsTotalPages}</span>
                <button type="button" disabled={bookingsPage + 1 >= bookingsTotalPages || bookingsLoading} onClick={() => setBookingsPage((current) => current + 1)}>Next →</button>
              </div>
            )}
          </section>
        </div>
      )}
    </main>
  );
}

export default App;
