package tracebook.iam.dto.space;

import java.time.LocalDateTime;
import tracebook.iam.dto.user.UserResponse;
import tracebook.iam.entity.Space;
import tracebook.iam.entity.User;
import tracebook.iam.enums.SpaceAccess;
import tracebook.iam.enums.SpaceKind;
import tracebook.iam.enums.SpaceRole;

public record SpaceResponse(
    Long id,
    String name,
    SpaceKind kind,
    SpaceRole role,
    Boolean canManage,
    Boolean isOwner,
    LocalDateTime createdAt
) {
    public static SpaceResponse of(
        Space space,
        SpaceRole role,
        Boolean canMange,
        Boolean isOwner
    ) {
        return new SpaceResponse(
            space.getId(),
            space.getName(),
            space.getKind(),
            role,
            canMange,
            isOwner,
            space.getCreatedAt()
        );
    }
}
