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
    Integer memberCount,
    Integer adminCount,
    LocalDateTime createdAt
) {
    public static SpaceResponse of(
        Space space,
        SpaceRole role,
        Boolean canMange,
        Integer memberCount,
        Integer adminCount,
        Boolean isOwner
    ) {
        return new SpaceResponse(
            space.getId(),
            space.getName(),
            space.getKind(),
            role,
            canMange,
            isOwner,
            memberCount,
            adminCount,
            space.getCreatedAt()
        );
    }

    public static SpaceResponse created(
        Space space
    ) {
        return new SpaceResponse(
            space.getId(),
            space.getName(),
            space.getKind(),
            SpaceRole.ADMIN,
            true,
            true,
            1,
            1,
            space.getCreatedAt()
        );
    }
}
