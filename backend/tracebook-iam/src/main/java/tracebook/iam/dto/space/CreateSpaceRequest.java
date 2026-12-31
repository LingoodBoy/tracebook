package tracebook.iam.dto.space;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tracebook.iam.entity.User;
import tracebook.iam.enums.SpaceKind;

public record CreateSpaceRequest(
    @NotNull SpaceKind kind,
    @NotBlank @Size(max = 100) String name
) {}
