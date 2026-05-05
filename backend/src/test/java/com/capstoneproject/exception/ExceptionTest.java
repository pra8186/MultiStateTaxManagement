package com.capstoneproject.exception;

import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionTest {

    @Test
    void testTaxProfileNotFoundExceptionContainsProfileId() {
        UUID profileId = UUID.randomUUID();
        TaxProfileNotFoundException ex = new TaxProfileNotFoundException(profileId);

        assertEquals(Optional.of(profileId), ex.getProfileId());
    }

    @Test
    void testTaxProfileNotFoundExceptionMessage() {
        UUID profileId = UUID.randomUUID();
        TaxProfileNotFoundException ex = new TaxProfileNotFoundException(profileId);

        assertEquals("Tax profile not found: " + profileId, ex.getMessage());
    }

    @Test
    void testTaxProfileNotFoundExceptionWithCause() {
        UUID profileId = UUID.randomUUID();
        RuntimeException cause = new RuntimeException("original");
        TaxProfileNotFoundException ex = new TaxProfileNotFoundException(profileId, cause);

        assertEquals(Optional.of(profileId), ex.getProfileId());
        assertSame(cause, ex.getCause());
    }

    @Test
    void testDataNotFoundExceptionMessage() {
        DataNotFoundException ex = new DataNotFoundException("missing brackets");

        assertEquals("missing brackets", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testDataNotFoundExceptionWithCause() {
        RuntimeException cause = new RuntimeException("original");
        DataNotFoundException ex = new DataNotFoundException("missing brackets", cause);

        assertEquals("missing brackets", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    void testTaxComputationExceptionMessage() {
        TaxComputationException ex = new TaxComputationException("computation failed");

        assertEquals("computation failed", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void testTaxComputationExceptionWithCause() {
        RuntimeException cause = new RuntimeException("original");
        TaxComputationException ex = new TaxComputationException("computation failed", cause);

        assertEquals("computation failed", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    void testAllExceptionsAreRuntimeExceptions() {
        assertTrue(RuntimeException.class.isAssignableFrom(TaxProfileNotFoundException.class));
        assertTrue(RuntimeException.class.isAssignableFrom(DataNotFoundException.class));
        assertTrue(RuntimeException.class.isAssignableFrom(TaxComputationException.class));
    }
}
