package carservice.api.error;

import carservice.api.dto.FieldErrorDto;
import carservice.exception.ApiMessages;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.exception.InvalidStateTransitionException;
import carservice.exception.MechanicAlreadyAssignedException;
import carservice.exception.MechanicNotCompatibleException;
import carservice.exception.OrderModificationNotAllowedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Comparator;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(InvalidArgumentException.class)
    public ProblemDetail handleInvalidArgument(InvalidArgumentException exception) {
        return problem(HttpStatus.BAD_REQUEST, ApiMessages.INVALID_REQUEST_TITLE, exception.getMessage());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleNotFound(EntityNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, ApiMessages.NOT_FOUND_TITLE, exception.getMessage());
    }

    @ExceptionHandler({
            EntityAlreadyExistsException.class,
            InvalidStateTransitionException.class,
            OrderModificationNotAllowedException.class,
            MechanicNotCompatibleException.class,
            MechanicAlreadyAssignedException.class
    })
    public ProblemDetail handleBusinessRuleViolation(Exception exception) {
        return problem(HttpStatus.CONFLICT, ApiMessages.CONFLICT_TITLE, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataConflict() {
        return problem(HttpStatus.CONFLICT, ApiMessages.CONFLICT_TITLE, ApiMessages.DATA_CONFLICT_DETAIL);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        log.error(ApiMessages.UNEXPECTED_ERROR_LOG, exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, ApiMessages.INTERNAL_ERROR_TITLE, ApiMessages.INTERNAL_ERROR_DETAIL);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, ApiMessages.INVALID_REQUEST_TITLE, ApiMessages.VALIDATION_DETAIL);
        problem.setProperty(ApiMessages.ERRORS_PROPERTY, exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDto(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldErrorDto::field))
                .toList());
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, ApiMessages.INVALID_REQUEST_TITLE, ApiMessages.UNREADABLE_BODY_DETAIL);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
