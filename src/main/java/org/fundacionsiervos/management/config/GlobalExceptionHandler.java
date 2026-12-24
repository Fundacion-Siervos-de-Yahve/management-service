package org.fundacionsiervos.management.config;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.exception.CategoryCodeAlreadyExistsException;
import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.category.exception.DefaultCategoryProtectedException;
import org.fundacionsiervos.management.common.exception.InvalidCodeException;
import org.fundacionsiervos.management.customer.exception.CustomerAlreadyExistsException;
import org.fundacionsiervos.management.document.service.DocumentNotFoundException;
import org.fundacionsiervos.management.customer.exception.CustomerNotFoundException;
import org.fundacionsiervos.management.inventory.exception.ClosedPeriodException;
import org.fundacionsiervos.management.inventory.exception.ClosingNotFoundException;
import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;
import org.fundacionsiervos.management.product.exception.IllegalProductException;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductAlreadyExistsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.exception.InvalidQuitoModalityException;
import org.fundacionsiervos.management.product.exception.ProductNameAlreadyExistsException;
import org.fundacionsiervos.management.supplier.exception.QuitoSupplierProtectedException;
import org.fundacionsiervos.management.supplier.exception.SupplierCodeAlreadyExistsException;
import org.fundacionsiervos.management.sale.exception.ProformaNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.slf4j.MDC;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.fundacionsiervos.management.user.service.UserRuleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final String UNEXPECTED_ERROR_MESSAGE = "Ocurrió un error inesperado. Intente de nuevo";
    private static final String BAD_CREDENTIALS_MESSAGE = "El usuario o la contraseña no son correctos";
    private static final String INVALID_REQUEST_MESSAGE = "La solicitud no es válida";
    private static final String FILE_TOO_LARGE_MESSAGE = "El archivo supera el máximo de 5 MB";
    private static final String DATA_INTEGRITY_MESSAGE =
            "La operación viola una restricción de unicidad o integridad de los datos";

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(buildResponse(BAD_CREDENTIALS_MESSAGE));
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleDocumentNotFound(DocumentNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(UserRuleException.class)
    public ResponseEntity<Map<String, String>> handleUserRule(UserRuleException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        log.warn("Validation failed: {}", ex.getBindingResult().getErrorCount() + " error(s)");

        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = error instanceof FieldError fe ? fe.getField() : error.getObjectName();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    @ExceptionHandler(InvalidCodeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCodeException(InvalidCodeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(SupplierNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNoSupplierFoundException(SupplierNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(SupplierCodeAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleSupplierCodeAlreadyExistsException(SupplierCodeAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleCategoryNotFoundException(CategoryNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(CategoryCodeAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleCategoryCodeAlreadyExistsException(CategoryCodeAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(IllegalProductException.class)
    public ResponseEntity<Map<String, String>> handleIllegalProductException(IllegalProductException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(ProductAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleProductAlreadyExistsException(ProductAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleProductNotFoundException(ProductNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(InvalidProductIdsException.class)
    public ResponseEntity<Map<String, String>> handleInvalidProductIdsException(InvalidProductIdsException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        log.error("Data integrity violation", ex);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(DATA_INTEGRITY_MESSAGE));
    }

    @ExceptionHandler(ProductNameAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleProductNameAlreadyExists(ProductNameAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(DefaultCategoryProtectedException.class)
    public ResponseEntity<Map<String, String>> handleDefaultCategoryProtected(DefaultCategoryProtectedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(QuitoSupplierProtectedException.class)
    public ResponseEntity<Map<String, String>> handleQuitoSupplierProtected(QuitoSupplierProtectedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(InvalidQuitoModalityException.class)
    public ResponseEntity<Map<String, String>> handleInvalidQuitoModality(InvalidQuitoModalityException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> handleFileTooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildResponse(FILE_TOO_LARGE_MESSAGE));
    }

    @ExceptionHandler(ProformaNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleProformaNotFound(ProformaNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(SaleNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleSaleNotFound(SaleNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(SaleRuleException.class)
    public ResponseEntity<Map<String, String>> handleSaleRule(SaleRuleException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleCustomerNotFound(CustomerNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(CustomerAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleCustomerAlreadyExists(CustomerAlreadyExistsException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(ClosedPeriodException.class)
    public ResponseEntity<Map<String, String>> handleClosedPeriod(ClosedPeriodException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(ClosingNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleClosingNotFound(ClosingNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler(InvalidMovementException.class)
    public ResponseEntity<Map<String, String>> handleInvalidMovementException(InvalidMovementException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(buildResponse(ex.getMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, TypeMismatchException.class})
    public ResponseEntity<Map<String, String>> handleUnreadableRequest(Exception ex) {
        log.warn("Unreadable request: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", INVALID_REQUEST_MESSAGE));
    }

    /** The browser closed the connection while receiving the answer: nothing failed and nothing can be sent. */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleClientGone(AsyncRequestNotUsableException ex) {
        log.debug("The client closed the connection: {}", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpected(Exception ex) {
        if (ex instanceof ErrorResponse framework) {
            // Spring's own client errors (malformed JSON, missing parameter, wrong method...) keep their status
            log.warn("Request rejected by the framework: {}", ex.getMessage());
            return ResponseEntity.status(framework.getStatusCode()).body(Map.of("message", INVALID_REQUEST_MESSAGE));
        }
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "message", UNEXPECTED_ERROR_MESSAGE,
                "requestId", String.valueOf(MDC.get(RequestIdFilter.REQUEST_ID_MDC_KEY))));
    }

    private Map<String, String> buildResponse(String message) {
        log.warn("Request rejected: {}", message);
        return Map.of("message", message);
    }
}
