package tracebook.iam.dto.common;

public record Result<T>(Integer code, String message, T data) {
    public static <Y> Result<Y> ok(Y data) {
        return new Result<Y>(200, "成功", data);
    }

    public static <Y> Result<Y> fail(Integer code, String message) {
        return new Result<Y>(code, message, null);
    }
}
