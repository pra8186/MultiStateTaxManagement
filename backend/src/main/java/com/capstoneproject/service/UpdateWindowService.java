package com.capstoneproject.service;

import com.capstoneproject.dto.UpdateWindowResponse;
import com.capstoneproject.entity.UpdateWindow;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.kafka.NotificationProducer;
import com.capstoneproject.repository.UpdateWindowRepository;
import com.capstoneproject.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class UpdateWindowService {

    static final String ADMIN_EMAIL = "admin@intuit.com";
    private static final int MAX_WINDOW_DAYS = 15;
    private static final int MIN_WINDOW_DAYS = 2;
    private static final int DEFAULT_WINDOW_DAYS = 10;

    private final UpdateWindowRepository updateWindowRepository;
    private final UserRepository userRepository;
    private final NotificationProducer notificationProducer;

    public UpdateWindowService(UpdateWindowRepository updateWindowRepository,
                               UserRepository userRepository,
                               NotificationProducer notificationProducer) {
        this.updateWindowRepository = updateWindowRepository;
        this.userRepository = userRepository;
        this.notificationProducer = notificationProducer;
    }

    @Transactional
    public UpdateWindowResponse updateWindow(LocalDate startDate, LocalDate endDate) {
        requireAdminUser();
        LocalDate resolvedEndDate = resolveEndDate(startDate, endDate);
        validateWindow(startDate, resolvedEndDate);

        UpdateWindow window = loadUpdateWindow();
        window.setStartDate(startDate);
        window.setEndDate(resolvedEndDate);
        updateWindowRepository.save(window);
        notifyAllUsers(startDate, resolvedEndDate);

        return new UpdateWindowResponse(startDate, resolvedEndDate);
    }

    private UpdateWindow loadUpdateWindow() {
        return updateWindowRepository.findFirstByOrderByUpdateWindowIdAsc()
                .orElseThrow(() -> new DataNotFoundException("Update window is not configured."));
    }

    @Transactional(readOnly = true)
    public void assertCurrentDateWithinUpdateWindow() {
        UpdateWindow window = loadUpdateWindow();
        LocalDate today = LocalDate.now();
        if (today.isBefore(window.getStartDate())) {
            throw new ValidationException("Update duration is not live yet.");
        }
        if (today.isAfter(window.getEndDate())) {
            throw new ValidationException("Update duration has already passed.");
        }
    }

    private void requireAdminUser() {
        UUID userId = currentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AuthFailedException("User not found"));
        if (!ADMIN_EMAIL.equals(user.getEmail())) {
            throw new AuthFailedException("Unauthorized to perform this action");
        }
    }

    private LocalDate resolveEndDate(LocalDate startDate, LocalDate endDate) {
        if (endDate != null) {
            return endDate;
        }
        LocalDate autoEndDate = startDate.plusDays(DEFAULT_WINDOW_DAYS);
        int currentYear = LocalDate.now().getYear();
        if (autoEndDate.getYear() != currentYear) {
            throw new ValidationException(
                    "End date must fall within the current calendar year. "
                            + "The default end date (" + autoEndDate + ") exceeds that bound.");
        }
        return autoEndDate;
    }

    private void validateWindow(LocalDate startDate, LocalDate endDate) {
        int currentYear = LocalDate.now().getYear();
        LocalDate today = LocalDate.now();

        if (startDate.getYear() != currentYear) {
            throw new ValidationException("Start date must fall within the current calendar year.");
        }
        if (endDate.getYear() != currentYear) {
            throw new ValidationException("End date must fall within the current calendar year.");
        }
        if (!startDate.isAfter(today) && !startDate.isEqual(today)) {
            throw new ValidationException("Start date must be after the current calendar date.");
        }
        if (!endDate.isAfter(startDate) && !endDate.isEqual(startDate)) {
            throw new ValidationException("End date must be after the start date.");
        }

        long daySpan = ChronoUnit.DAYS.between(startDate, endDate);
        if (daySpan > MAX_WINDOW_DAYS) {
            throw new ValidationException(
                    "The update window cannot span more than " + MAX_WINDOW_DAYS + " days.");
        }
        if (daySpan < MIN_WINDOW_DAYS) {
            throw new ValidationException(
                    "The update window cannot span less than " + MIN_WINDOW_DAYS + " days.");
        }
    }

    private void notifyAllUsers(LocalDate startDate, LocalDate endDate) {
        int nextYear = LocalDate.now().getYear() + 1;
        String message = "The profile edit window for tax year " + nextYear
                + " is now scheduled from " + startDate + " to " + endDate + "."
                + " Use this window to review and update your tax profile."
                + " Any changes made will be used for your " + nextYear + " tax filing.";
        List<User> allUsers = userRepository.findAllByOrderByUserIdAsc();
        for (User user : allUsers) {
            notificationProducer.send(user.getUserId(), "EDIT_WINDOW_UPDATED", message);
        }
    }

    private UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new AuthFailedException("Not authenticated");
        }
        return userId;
    }
}
