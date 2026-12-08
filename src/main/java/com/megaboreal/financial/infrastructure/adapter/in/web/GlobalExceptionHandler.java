package com.megaboreal.financial.infrastructure.adapter.in.web;

import com.megaboreal.financial.domain.exception.DomainException;
import com.megaboreal.financial.domain.exception.ForbiddenException;
import com.megaboreal.financial.domain.port.out.Messages;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private final Messages messages;

	public GlobalExceptionHandler(Messages messages) {
		this.messages = messages;
	}

	@ExceptionHandler(DomainException.class)
	public ResponseEntity<Map<String, Object>> domain(DomainException ex) {
		return error(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<Map<String, Object>> forbidden(ForbiddenException ex) {
		return error(HttpStatus.FORBIDDEN, ex.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex) {
		Map<String, String> fields = ex.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						e -> e.getField(),
						e -> e.getDefaultMessage() != null ? e.getDefaultMessage() : "invalid",
						(a, b) -> a,
						LinkedHashMap::new));
		Map<String, Object> body = base(HttpStatus.BAD_REQUEST, messages.get("error.invalid.data"));
		body.put("fields", fields);
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> generic(Exception ex) {
		return error(HttpStatus.INTERNAL_SERVER_ERROR, messages.get("error.internal"));
	}

	private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
		return ResponseEntity.status(status).body(base(status, message));
	}

	private Map<String, Object> base(HttpStatus status, String message) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("status", status.value());
		body.put("message", message);
		body.put("timestamp", Instant.now().toString());
		return body;
	}
}
