package tracebook.iam.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tracebook.iam.entity.User;

public record CreateUserRequest(
    @NotBlank(message = "账号不能为空")
    @Size(min = 3, max = 50, message = "账号长度需要在3～50之间")
    String account,
    @NotBlank(message = "昵称不能为空")
    @Size(min = 3, max = 50, message = "昵称长度需要在3～50之间")
    String name,
    @NotBlank(message = "密码不能为空")
    @Size(min = 3, max = 50, message = "密码长度需要在3～50之间")
    String password
) {
    public User toEntity() {
        return new User(null, this.account, this.name, null, null, null);
    }
}
