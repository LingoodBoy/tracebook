package tracebook.iam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tracebook.iam.dto.user.CreateUserRequest;
import tracebook.iam.dto.user.LoginRequest;
import tracebook.iam.entity.User;
import tracebook.iam.enums.SpaceKind;
import tracebook.iam.exception.BusinessException;
import tracebook.iam.mapper.UserMapper;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final SpaceService spaceService;

    @Transactional
    public Jwt register(CreateUserRequest createUserRequest) {
        User user = createUserRequest.toEntity();
        String passwordHash = passwordEncoder.encode(
            createUserRequest.password()
        );
        user.setPasswordHash(passwordHash);
        userMapper.insert(user);
        // if (rows == 0) {
        //     throw new BusinessException(
        //         HttpStatus.CONFLICT.value(),
        //         "存在重复用户"
        //     );
        // }
        spaceService.createSpace(
            user.getId(),
            "个人默认空间",
            SpaceKind.PERSONAL
        );
        return tokenService.generateToken(user.getId());
    }

    public Jwt login(LoginRequest loginRequest) {
        LambdaQueryWrapper<User> lambdaQueryWrapper =
            new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(User::getAccount, loginRequest.account());
        User user = userMapper.selectOne(lambdaQueryWrapper);
        if (
            user == null ||
            !passwordEncoder.matches(
                loginRequest.password(),
                user.getPasswordHash()
            )
        ) {
            throw new BusinessException(
                HttpStatus.UNAUTHORIZED.value(),
                "账号/密码错误"
            );
        }
        return tokenService.generateToken(user.getId());
    }

    // public Page<User> getUsers(GetUsersRequest getUsersRequest) {
    //     LambdaQueryWrapper<User> lambdaQueryWrapper =
    //         new LambdaQueryWrapper<>();

    //     lambdaQueryWrapper
    //         .eq(getUsersRequest.id() != null, User::getId, getUsersRequest.id())
    //         .like(
    //             StringUtils.hasText(getUsersRequest.account()),
    //             User::getAccount,
    //             getUsersRequest.account()
    //         )
    //         .like(
    //             StringUtils.hasText(getUsersRequest.name()),
    //             User::getDisplayName,
    //             getUsersRequest.name()
    //         )
    //         .orderByAsc(User::getId);

    //     Page<User> page = new Page<>(
    //         getUsersRequest.page(),
    //         getUsersRequest.size()
    //     );
    //     userMapper.selectPage(page, lambdaQueryWrapper);
    //     return page;
    // }

    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(
                HttpStatus.NOT_FOUND.value(),
                "未找到id为%d用户".formatted(id)
            );
        }
        return user;
    }

    // public Integer updateUser(User user) {
    //     Integer rows = userMapper.updateById(user);
    //     if (rows == 0) {
    //         getUserById(user.getId());
    //     }
    //     return rows;
    // }

    // public Integer deleteUserById(Long id) {
    //     Integer rows = userMapper.deleteById(id);
    //     if (rows == 0) {
    //         throw new BusinessException(
    //             HttpStatus.NOT_FOUND.value(),
    //             "未找到id为%d用户".formatted(id)
    //         );
    //     }
    //     return rows;
    // }
}
