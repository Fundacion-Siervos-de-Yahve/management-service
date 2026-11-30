package org.fundacionsiervos.management.config;

import org.fundacionsiervos.management.category.exception.CategoryCodeAlreadyExistsException;
import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.product.exception.IllegalProductException;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductAlreadyExistsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.supplier.exception.SupplierCodeAlreadyExistsException;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private void assertMessage(ResponseEntity<Map<String, String>> response, HttpStatus status, String message) {
        assertEquals(status, response.getStatusCode());
        assertEquals(message, response.getBody().get("message"));
    }

    @Test
    @DisplayName("404 for not-found exceptions")
    void notFound() {
        assertMessage(handler.handleNoSupplierFoundException(new SupplierNotFoundException(1L)),
                HttpStatus.NOT_FOUND, new SupplierNotFoundException(1L).getMessage());
        assertMessage(handler.handleCategoryNotFoundException(new CategoryNotFoundException(1L)),
                HttpStatus.NOT_FOUND, new CategoryNotFoundException(1L).getMessage());
        assertMessage(handler.handleProductNotFoundException(new ProductNotFoundException(1L)),
                HttpStatus.NOT_FOUND, new ProductNotFoundException(1L).getMessage());
    }

    @Test
    @DisplayName("409 for already-exists and illegal-product exceptions")
    void conflicts() {
        assertEquals(HttpStatus.CONFLICT,
                handler.handleSupplierCodeAlreadyExistsException(new SupplierCodeAlreadyExistsException("PR01")).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                handler.handleCategoryCodeAlreadyExistsException(new CategoryCodeAlreadyExistsException("01")).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                handler.handleProductAlreadyExistsException(new ProductAlreadyExistsException("01")).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                handler.handleIllegalProductException(
                        new IllegalProductException(BigDecimal.ONE, BigDecimal.TEN)).getStatusCode());
    }

    @Test
    @DisplayName("409 for data integrity violations, without leaking SQL details")
    void dataIntegrity() {
        var response = handler.handleDataIntegrityViolation(
                new org.springframework.dao.DataIntegrityViolationException("could not execute statement [uk_secret]"));
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertFalse(response.getBody().get("message").contains("uk_secret"));
    }

    @Test
    @DisplayName("500 for unexpected errors: generic message and request id, without internal details")
    void unexpectedError() {
        org.slf4j.MDC.put(RequestIdFilter.REQUEST_ID_MDC_KEY, "req-1");
        try {
            var response = handler.handleUnexpected(new IllegalStateException("secret internal detail"));
            assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
            assertEquals("req-1", response.getBody().get("requestId"));
            assertFalse(response.getBody().get("message").contains("secret"));
        } finally {
            org.slf4j.MDC.remove(RequestIdFilter.REQUEST_ID_MDC_KEY);
        }
    }

    @Test
    @DisplayName("framework client errors keep their own status")
    void frameworkErrorKeepsStatus() {
        var response = handler.handleUnexpected(
                new org.springframework.web.HttpRequestMethodNotSupportedException("DELETE"));
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
    }

    @Test
    @DisplayName("400 for invalid codes")
    void invalidCode() {
        assertEquals(HttpStatus.BAD_REQUEST, handler.handleInvalidCodeException(
                new org.fundacionsiervos.management.common.exception.InvalidCodeException("x")).getStatusCode());
    }

    @Test
    @DisplayName("400 for invalid skus")
    void invalidSkus() {
        assertEquals(HttpStatus.BAD_REQUEST,
                handler.handleInvalidProductIdsException(new InvalidProductIdsException()).getStatusCode());
    }

    @Test
    @DisplayName("validation errors become a field -> message map with 400")
    void validationErrors() throws Exception {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "name", "El nombre es obligatorio"));

        ResponseEntity<Map<String, String>> response = handler.handleValidationExceptions(exception(binding));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("El nombre es obligatorio", response.getBody().get("name"));
    }

    @Test
    @DisplayName("object-level (non-field) validation errors do not blow up with ClassCastException")
    void globalErrorsDoNotCrash() throws Exception {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new ObjectError("request", "Regla general incumplida"));

        ResponseEntity<Map<String, String>> response =
                assertDoesNotThrow(() -> handler.handleValidationExceptions(exception(binding)));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().containsValue("Regla general incumplida"));
    }

    private MethodArgumentNotValidException exception(BeanPropertyBindingResult binding) throws NoSuchMethodException {
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("dummy", String.class), 0);
        return new MethodArgumentNotValidException(parameter, binding);
    }

    @SuppressWarnings("unused")
    private void dummy(String arg) {}
}
