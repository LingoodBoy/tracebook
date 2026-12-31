package tracebook.iam.dto.space;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.method.P;
import tracebook.iam.enums.SpaceAccess;
import tracebook.iam.enums.SpaceKind;

public record GetSpacesRequest(
    SpaceKind kind,
    SpaceAccess access,

    @Min(value = 1, message = "页码不能小于1") Integer page,
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    Integer size
) {
    public GetSpacesRequest {
        if (page == null) {
            page = 1;
        }
        if (size == null) {
            size = 10;
        }
        if (access == null) {
            access = SpaceAccess.READ;
        }
    }
}
