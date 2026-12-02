package com.example.first.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  // Cross-field @AssertTrue isXValid() getters, reported under the field the client sent.
  private static final Map<String, String> FIELD_ALIASES = Map.of(
      "shippingAddressValid", "shippingAddress",
      "itemsValid", "items",
      "slugValid", "slug",
      "stockValid", "stock",
      "deltaValid", "delta");

  @ExceptionHandler(NotFoundException.class)
  ProblemDetail notFound(NotFoundException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(ConflictException.class)
  ProblemDetail conflict(ConflictException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail integrity(DataIntegrityViolationException e) {
    log.warn("Data integrity violation", e);
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Dữ liệu xung đột hoặc đã tồn tại");
  }

  // Reached from SecurityConfig's entry point / access-denied handler, and from any MVC-level security check.
  @ExceptionHandler(AuthenticationException.class)
  ProblemDetail unauthorized(AuthenticationException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập hoặc token không hợp lệ");
  }

  @ExceptionHandler(AccessDeniedException.class)
  ProblemDetail forbidden(AccessDeniedException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Không có quyền truy cập");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
      HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    Map<String, String> errors = new LinkedHashMap<>();
    ex.getBindingResult().getFieldErrors()
        .forEach(f -> errors.putIfAbsent(alias(f.getField()), f.getDefaultMessage()));
    return badRequest(ex, errors, headers, status, request);
  }

  // A wrongly typed JSON value (e.g. unknown enum constant) is reported under its field path.
  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
      HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    if (ex.getCause() instanceof MismatchedInputException mie && !mie.getPath().isEmpty()) {
      return badRequest(ex, Map.of(path(mie), "Giá trị không hợp lệ"), headers, status, request);
    }
    return super.handleHttpMessageNotReadable(ex, headers, status, request);
  }

  // Deadlock victim or lock-wait timeout: nothing was committed, the client may retry.
  @ExceptionHandler({PessimisticLockingFailureException.class, CannotAcquireLockException.class})
  ProblemDetail lockFailure(Exception e) {
    log.warn("Lock failure", e);
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Hệ thống đang bận, vui lòng thử lại");
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    log.error("Unhandled exception", e);
    return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống");
  }

  private ResponseEntity<Object> badRequest(Exception ex, Map<String, String> errors, HttpHeaders headers,
      HttpStatusCode status, WebRequest request) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ");
    pd.setProperty("errors", errors);
    return handleExceptionInternal(ex, pd, headers, status, request);
  }

  /** variants[0].stockValid -> variants[0].stock: only the last path segment is aliased. */
  private static String alias(String field) {
    int i = field.lastIndexOf('.') + 1;
    String last = field.substring(i);
    return field.substring(0, i) + FIELD_ALIASES.getOrDefault(last, last);
  }

  /** items[0].quantity style path. */
  private static String path(MismatchedInputException e) {
    StringBuilder sb = new StringBuilder();
    for (JsonMappingException.Reference r : e.getPath()) {
      if (r.getFieldName() != null) sb.append(sb.isEmpty() ? "" : ".").append(r.getFieldName());
      else sb.append('[').append(r.getIndex()).append(']');
    }
    return sb.toString();
  }
}
