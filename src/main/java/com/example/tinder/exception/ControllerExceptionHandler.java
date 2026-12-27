package com.example.tinder.exception;

import com.example.tinder.security.UnauthorizedException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class ControllerExceptionHandler {

    // Lỗi do client gửi sai dữ liệu -> 400
    @ExceptionHandler({InvalidException.class,
            ConstraintViolationException.class,
            IllegalArgumentException.class})
    public ResponseEntity<ErrorMessage> badRequest(Exception exception, WebRequest request) {
        return build(HttpStatus.BAD_REQUEST, exception.getMessage(), null, request);
    }

    // Sai định dạng (JSON hỏng, ngày / số không đọc được): chi tiết tiếng Anh chỉ ghi vào log
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorMessage> badFormat(Exception exception, WebRequest request) {
        log.warn("Dữ liệu sai định dạng: {}", exception.getMessage());
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu nhập vào không đúng định dạng", null, request);
    }

    // Chưa đăng nhập / token sai / tài khoản bị khoá -> 401 (FE sẽ đăng xuất)
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorMessage> unauthorized(UnauthorizedException exception, WebRequest request) {
        return build(HttpStatus.UNAUTHORIZED, exception.getMessage(), null, request);
    }

    // Lỗi validate @Valid -> 400, kèm lỗi của từng field
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorMessage> notValid(MethodArgumentNotValidException exception, WebRequest request) {
        Map<String, String> fieldError = new HashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(e -> fieldError.put(e.getField(), e.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ", fieldError, request);
    }

    // Lỗi ràng buộc DB (vd: chuỗi dài hơn độ dài cột) -> 400
    /** File upload vượt spring.servlet.multipart.max-file-size / max-request-size. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorMessage> uploadTooLarge(MaxUploadSizeExceededException exception, WebRequest request) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh tối đa 10MB", null, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorMessage> dataIntegrity(DataIntegrityViolationException exception, WebRequest request) {
        log.warn("Dữ liệu không hợp lệ với DB: {}", exception.getMostSpecificCause().getMessage());
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ (có thể quá dài)", null, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorMessage> handleUncaughtException(Exception exception, WebRequest request) {
        // Các lỗi chuẩn của Spring (thiếu param, sai method, sai JSON, 404...) đã có sẵn mã lỗi
        if (exception instanceof ErrorResponse errorResponse) {
            return build(errorResponse.getStatusCode(), exception.getMessage(), null, request);
        }
        // Chi tiết lỗi (có thể chứa câu SQL, tên bảng...) chỉ ghi vào log, không trả cho client
        log.error("Lỗi không xác định", exception);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống, vui lòng thử lại sau", null, request);
    }

    private ResponseEntity<ErrorMessage> build(HttpStatusCode status, String msg,
                                               Map<String, String> fieldError, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(status.value());
        message.setMessage(msg);
        message.setDescription(request.getDescription(false));
        message.setFieldError(fieldError);
        return new ResponseEntity<>(message, status);
    }
}
