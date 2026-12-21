package tracebook.iam.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tracebook.iam.entity.User;

public record LoginRequest(
    @NotBlank(message = "账号不能为空")
    @Size(min = 3, max = 50, message = "账号长度需要在3～50之间")
    String account,
    @NotBlank(message = "密码不能为空")
    @Size(min = 3, max = 50, message = "密码长度需要在3～50之间")
    String password
) {
    public User toEntity() {
        return new User(null, this.account, null, null, null, null);
    }
}
