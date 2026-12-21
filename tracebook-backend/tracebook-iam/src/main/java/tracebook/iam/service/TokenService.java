package tracebook.iam.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder jwtEncoder;

    public Jwt generateToken(Long userId) {
        // 1. 设置签发时间和过期时间
        Instant now = Instant.now();

        Instant expiresAt = now.plus(300, ChronoUnit.HOURS);

        // 2. 构建 JWT 头部
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        // 3. 构建 JWT 载荷
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(userId.toString())
            .issuedAt(now)
            .expiresAt(expiresAt)
            .build();

        // 4. 组装编码参数
        JwtEncoderParameters parameters = JwtEncoderParameters.from(
            header,
            claims
        );

        // 5. 生成 JWT
        Jwt jwt = jwtEncoder.encode(parameters);

        return jwt;
    }
}
