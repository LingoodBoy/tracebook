package tracebook.iam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tracebook.iam.dto.common.PageResponse;
import tracebook.iam.dto.common.Result;
import tracebook.iam.dto.space.CreateSpaceRequest;
import tracebook.iam.dto.space.GetSpacesRequest;
import tracebook.iam.dto.space.SpaceResponse;
import tracebook.iam.entity.Space;
import tracebook.iam.service.SpaceService;

@RestController
@RequestMapping("/api/iam")
@RequiredArgsConstructor
public class SpaceController {

    private final SpaceService spaceService;

    @GetMapping("/spaces")
    public Result<PageResponse<SpaceResponse>> getSpaces(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @ModelAttribute GetSpacesRequest getSpacesRequest
    ) {
        Long id = Long.valueOf(jwt.getSubject());
        PageResponse<SpaceResponse> spaces = spaceService.getSpaces(
            id,
            getSpacesRequest
        );
        return Result.ok(spaces);
    }

    @PostMapping("/spaces")
    public Result<SpaceResponse> createSpace(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateSpaceRequest createSpaceRequest
    ) {
        Space space = spaceService.createSpace(
            Long.valueOf(jwt.getSubject()),
            createSpaceRequest.name(),
            createSpaceRequest.kind()
        );
        return Result.ok(SpaceResponse.created(space));
    }
}
