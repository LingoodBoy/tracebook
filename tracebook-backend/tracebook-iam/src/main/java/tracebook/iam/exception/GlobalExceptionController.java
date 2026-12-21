package tracebook.iam.exception;

import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tracebook.iam.dto.common.Result;

@RestControllerAdvice
public class GlobalExceptionController {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidationError(
        MethodArgumentNotValidException e
    ) {
        String message = e
            .getFieldErrors()
            .stream()
            .map(FieldError::getDefaultMessage)
            .collect(Collectors.joining(";"));
        Result<Void> errorResult = Result.fail(
            HttpStatus.BAD_REQUEST.value(),
            message
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST.value()).body(
            errorResult
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Void>> handleNotReadable(
        HttpMessageNotReadableException e
    ) {
        return ResponseEntity.badRequest().body(
            Result.fail(400, "请求体不能为空或格式错误")
        );
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Result<Void>> handleDuplicateKeyException(
        DuplicateKeyException e
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT.value()).body(
            Result.fail(HttpStatus.CONFLICT.value(), "数据已存在")
        );
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusinessException(
        BusinessException e
    ) {
        return ResponseEntity.status(e.getCode()).body(
            Result.fail(e.getCode(), e.getMessage())
        );
    }
}
