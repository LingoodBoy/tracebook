package tracebook.iam.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import java.util.List;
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
import tracebook.iam.dto.user.CreateUserRequest;
import tracebook.iam.dto.user.GetUsersRequest;
import tracebook.iam.dto.user.LoginRequest;
import tracebook.iam.dto.user.TokenResponse;
import tracebook.iam.dto.user.UserResponse;
import tracebook.iam.entity.Space;
import tracebook.iam.entity.User;
import tracebook.iam.service.SpaceService;
import tracebook.iam.service.UserService;

@RestController
@RequestMapping("/api/iam")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SpaceService spaceService;

    @PostMapping("/register")
    public Result<TokenResponse> register(
        @RequestBody @Valid CreateUserRequest createUserRequest
    ) {
        Jwt jwt = userService.register(createUserRequest);
        return Result.ok(TokenResponse.from(jwt));
    }

    @PostMapping("/login")
    public Result<TokenResponse> login(
        @RequestBody @Valid LoginRequest loginRequest
    ) {
        Jwt jwt = userService.login(loginRequest);
        return Result.ok(TokenResponse.from(jwt));
    }

    @GetMapping("/me")
    public Result<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        Long id = Long.valueOf(jwt.getSubject());
        User user = userService.getUserById(id);
        Space space = spaceService.getDefaultSpace(id);
        return Result.ok(UserResponse.of(user, space.getId()));
    }

    // @GetMapping("/users")
    // public Result<PageResponse<UserResponse>> getUsers(
    //     @Valid @ModelAttribute GetUsersRequest getUsersRequest
    // ) {
    //     Page<User> usersPage = userService.getUsers(getUsersRequest);
    //     List<UserResponse> users = usersPage
    //         .getRecords()
    //         .stream()
    //         .map(UserResponse::from)
    //         .toList();
    //     return Result.ok(
    //         new PageResponse<UserResponse>(users, usersPage.getTotal())
    //     );
    // }

    // @GetMapping("/user/{id}")
    // public Result<UserResponse> getUserById(@PathVariable Long id) {
    //     User user = userService.getUserById(id);
    //     return Result.ok(UserResponse.from(user));
    // }
}
