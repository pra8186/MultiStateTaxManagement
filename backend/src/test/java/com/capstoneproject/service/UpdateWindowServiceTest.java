package com.capstoneproject.service;

import com.capstoneproject.entity.UpdateWindow;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.kafka.NotificationProducer;
import com.capstoneproject.repository.UpdateWindowRepository;
import com.capstoneproject.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.Year;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateWindowServiceTest {

    @Mock
    private UpdateWindowRepository updateWindowRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationProducer notificationProducer;

    private UpdateWindow updateWindow;
    private UpdateWindowService service;
    private UUID adminUserId;
    private UUID regularUserId;

    @BeforeEach
    void setUp() {
        updateWindow = new UpdateWindow(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 31));
        lenient().when(updateWindowRepository.findFirstByOrderByUpdateWindowIdAsc())
                .thenReturn(Optional.of(updateWindow));
        service = new UpdateWindowService(updateWindowRepository, userRepository, notificationProducer);
        adminUserId = UUID.randomUUID();
        regularUserId = UUID.randomUUID();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateWindow_adminUser_persistsEntityAndReturnsResolvedDates() {
        authenticate(adminUserId);
        when(userRepository.findById(adminUserId)).thenReturn(Optional.of(
                new User(UpdateWindowService.ADMIN_EMAIL, "hash", "Admin", "User", "ssn")));

        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 20);
        LocalDate end = LocalDate.of(year, 12, 31);

        var response = service.updateWindow(start, end);

        assertEquals(start, response.startDate());
        assertEquals(end, response.endDate());
        assertEquals(start, updateWindow.getStartDate());
        assertEquals(end, updateWindow.getEndDate());

        ArgumentCaptor<UpdateWindow> captor = ArgumentCaptor.forClass(UpdateWindow.class);
        verify(updateWindowRepository).save(captor.capture());
        assertEquals(start, captor.getValue().getStartDate());
        assertEquals(end, captor.getValue().getEndDate());
    }

    @Test
    void updateWindow_adminUserWithoutEndDate_defaultsEndDateTenDaysAhead() {
        authenticate(adminUserId);
        when(userRepository.findById(adminUserId)).thenReturn(Optional.of(
                new User(UpdateWindowService.ADMIN_EMAIL, "hash", "Admin", "User", "ssn")));

        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 20);

        var response = service.updateWindow(start, null);

        assertEquals(start.plusDays(10), response.endDate());
        verify(updateWindowRepository).save(updateWindow);
    }

    @Test
    void updateWindow_nonAdminUser_throwsUnauthorized() {
        authenticate(regularUserId);
        when(userRepository.findById(regularUserId)).thenReturn(Optional.of(
                new User("user@example.com", "hash", "Regular", "User", "ssn")));

        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 20);

        AuthFailedException ex = assertThrows(AuthFailedException.class,
                () -> service.updateWindow(start, LocalDate.of(year, 12, 25)));
        assertEquals("Unauthorized to perform this action", ex.getMessage());
    }

    @Test
    void updateWindow_spanGreaterThanFifteenDays_throwsValidationException() {
        authenticate(adminUserId);
        when(userRepository.findById(adminUserId)).thenReturn(Optional.of(
                new User(UpdateWindowService.ADMIN_EMAIL, "hash", "Admin", "User", "ssn")));

        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 1);
        LocalDate end = LocalDate.of(year, 12, 20);

        assertThrows(ValidationException.class, () -> service.updateWindow(start, end));
    }

    @Test
    void updateWindow_defaultEndDateExceedsCurrentYear_throwsValidationException() {
        authenticate(adminUserId);
        when(userRepository.findById(adminUserId)).thenReturn(Optional.of(
                new User(UpdateWindowService.ADMIN_EMAIL, "hash", "Admin", "User", "ssn")));

        int year = Year.now().getValue();
        LocalDate start = LocalDate.of(year, 12, 25);

        assertThrows(ValidationException.class, () -> service.updateWindow(start, null));
    }

    @Test
    void updateWindow_startDateNotAfterToday_throwsValidationException() {
        authenticate(adminUserId);
        when(userRepository.findById(adminUserId)).thenReturn(Optional.of(
                new User(UpdateWindowService.ADMIN_EMAIL, "hash", "Admin", "User", "ssn")));

        LocalDate today = LocalDate.now();

        assertThrows(ValidationException.class,
                () -> service.updateWindow(today, today.plusDays(5)));
    }

    @Test
    void assertCurrentDateWithinUpdateWindow_whenTodayWithinRange_succeeds() {
        LocalDate today = LocalDate.now();
        updateWindow.setStartDate(today.minusDays(1));
        updateWindow.setEndDate(today.plusDays(1));

        service.assertCurrentDateWithinUpdateWindow();
    }

    @Test
    void assertCurrentDateWithinUpdateWindow_whenTodayBeforeStart_throwsValidationException() {
        LocalDate today = LocalDate.now();
        updateWindow.setStartDate(today.plusDays(1));
        updateWindow.setEndDate(today.plusDays(10));

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.assertCurrentDateWithinUpdateWindow());
        assertEquals("Update duration is not live yet.", ex.getMessage());
    }

    @Test
    void assertCurrentDateWithinUpdateWindow_whenTodayAfterEnd_throwsValidationException() {
        LocalDate today = LocalDate.now();
        updateWindow.setStartDate(today.minusDays(10));
        updateWindow.setEndDate(today.minusDays(1));

        ValidationException ex = assertThrows(ValidationException.class,
                () -> service.assertCurrentDateWithinUpdateWindow());
        assertEquals("Update duration has already passed.", ex.getMessage());
    }

    @Test
    void assertCurrentDateWithinUpdateWindow_onStartAndEndDates_succeeds() {
        LocalDate today = LocalDate.now();
        updateWindow.setStartDate(today);
        updateWindow.setEndDate(today);

        service.assertCurrentDateWithinUpdateWindow();
    }

    private void authenticate(UUID userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, "email", Collections.emptyList()));
    }
}
