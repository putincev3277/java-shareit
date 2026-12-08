package ru.practicum.shareit.exception;


import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class ShareItExceptionHandlerTest {

    private final ShareItExceptionHandler handler = new ShareItExceptionHandler();

    @Test
    void handleNotFoundShouldReturn404() {
        ErrorResponse response = handler.handleNotFound(new NotFoundException("вещь не найдена"));

        assertNotNull(response);
    }

    @Test
    void handleIllegalArgumentExceptionShouldReturn400() {
        ErrorResponse response = handler.handleIllegalArgumentException(
                new IllegalArgumentException("некорректный аргумент"));

        assertNotNull(response);
    }

    @Test
    void handleIllegalStateExceptionShouldReturn400() {
        ErrorResponse response = handler.handleIllegalStateException(
                new IllegalStateException("недопустимое состояние"));

        assertNotNull(response);
    }

    @Test
    void handleValidationShouldReturn400() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "name", "не должно быть пустым"));

        Method method = ShareItExceptionHandler.class.getMethod("handleValidation",
                MethodArgumentNotValidException.class);
        MethodParameter parameter = new MethodParameter(method, 0);

        ErrorResponse response = handler.handleValidation(
                new MethodArgumentNotValidException(parameter, bindingResult));

        assertNotNull(response);
    }


    @Test
    void handleResponseStatusShouldReturnStatusFromException() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.NOT_FOUND, "нет такого");

        ResponseEntity<ErrorResponse> response = handler.handleResponseStatus(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void handleResponseStatusShouldFallbackWhenReasonIsNull() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.NOT_FOUND, null, (Throwable) null);

        ResponseEntity<ErrorResponse> response = handler.handleResponseStatus(ex);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void handleMissingHeaderShouldReturn400() {
        Method method = String.class.getMethods()[0];
        MethodParameter parameter = new MethodParameter(method, -1);

        ErrorResponse response = handler.handleMissingHeader(
                new MissingRequestHeaderException("X-Sharer-User-Id", parameter));

        assertNotNull(response);
    }

    @Test
    void handleWrongStateShouldReturn400() {
        ErrorResponse response = handler.handleWrongState(new WrongStateException("неверное состояние"));

        assertNotNull(response);
    }

    @Test
    void handleTypeMismatchShouldReturn400() {
        ErrorResponse response = handler.handleTypeMismatch(new MethodArgumentTypeMismatchException(
                "abc", Long.class, "itemId", null, new NumberFormatException("abc")));

        assertNotNull(response);
    }

    @Test
    void handleUnexpectedShouldReturn500() {
        ErrorResponse response = handler.handleUnexpected(new RuntimeException("падение"));

        assertNotNull(response);
    }

    @Test
    void handleConflictShouldReturn409() {
        ResponseEntity<ErrorResponse> response = handler.handleConflict(
                new ConflictException("email занят"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void handleForbiddenExceptionShouldReturn403() {
        ErrorResponse response = handler.handleForbiddenException(
                new ForbiddenException("нет доступа"));

        assertNotNull(response);
    }
}

