package tracebook.iam.dto.user;

import java.time.LocalDateTime;
import tracebook.iam.entity.User;

public record UserResponse(
    Long id,
    String account,
    String name,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Long defaultSpaceId
) {
    public static UserResponse of(User user, Long defaultSpaceId) {
        return new UserResponse(
            user.getId(),
            user.getAccount(),
            user.getDisplayName(),
            user.getCreatedAt(),
            user.getUpdatedAt(),
            defaultSpaceId
        );
    }
}
