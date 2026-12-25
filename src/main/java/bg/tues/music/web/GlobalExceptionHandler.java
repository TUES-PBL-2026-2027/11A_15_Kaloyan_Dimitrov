package bg.tues.music.web;

import bg.tues.music.service.EmptyPlaylistException;
import bg.tues.music.service.InvalidInputException;
import bg.tues.music.service.MediaFileNotFoundException;
import bg.tues.music.service.InvalidCredentialsException;
import bg.tues.music.service.PlaylistNotFoundException;
import bg.tues.music.service.TrackAudioNotFoundException;
import bg.tues.music.service.TrackNotFoundException;
import bg.tues.music.service.UsernameTakenException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.Comparator;
import java.util.Optional;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final String VALIDATION_FAILURE_MESSAGE = "Request validation failed";

    @ExceptionHandler(InvalidInputException.class)
    public ProblemDetail handleInvalidInput(InvalidInputException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(UsernameTakenException.class)
    public ProblemDetail handleUsernameTaken(UsernameTakenException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
        return problem(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler({
            TrackNotFoundException.class,
            PlaylistNotFoundException.class,
            MediaFileNotFoundException.class,
            TrackAudioNotFoundException.class
    })
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(EmptyPlaylistException.class)
    public ProblemDetail handleEmptyPlaylist(EmptyPlaylistException exception) {
        return problem(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            BindException.class,
            ConstraintViolationException.class,
            HandlerMethodValidationException.class
    })
    public ProblemDetail handleValidation(Exception exception) {
        if (exception instanceof BindException bindException) {
            return problem(HttpStatus.BAD_REQUEST, bindingErrorMessage(bindException));
        }
        if (exception instanceof ConstraintViolationException violationException) {
            return problem(HttpStatus.BAD_REQUEST, constraintErrorMessage(violationException));
        }
        if (exception instanceof HandlerMethodValidationException validationException) {
            String message = validationException.getAllErrors().stream()
                    .map(MessageSourceResolvable::getDefaultMessage)
                    .filter(value -> value != null && !value.isBlank())
                    .findFirst()
                    .orElse(VALIDATION_FAILURE_MESSAGE);
            return problem(HttpStatus.BAD_REQUEST, message);
        }
        return problem(HttpStatus.BAD_REQUEST, VALIDATION_FAILURE_MESSAGE);
    }

    private static String bindingErrorMessage(BindException exception) {
        return exception.getBindingResult().getAllErrors().stream()
                .map(ObjectError::getDefaultMessage)
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .orElse(VALIDATION_FAILURE_MESSAGE);
    }

    private static String constraintErrorMessage(ConstraintViolationException exception) {
        Optional<String> message = exception.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .filter(value -> value != null && !value.isBlank())
                .sorted(Comparator.naturalOrder())
                .findFirst();
        return message.orElse(VALIDATION_FAILURE_MESSAGE);
    }

    private static ProblemDetail problem(HttpStatus status, String detail) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setTitle(status.getReasonPhrase());
        return problemDetail;
    }
}
