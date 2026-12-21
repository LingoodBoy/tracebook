package tracebook.iam.dto.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record GetUsersRequest(
    Long id,
    String name,
    @Min(value = 1, message = "页码不能小于1") Integer page,
    String account,
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    Integer size
) {
    public GetUsersRequest {
        if (page == null) {
            page = 1;
        }
        if (size == null) {
            size = 10;
        }
    }
}
