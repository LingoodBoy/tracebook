package tracebook.iam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import tracebook.iam.entity.Space;
import tracebook.iam.entity.User;
import tracebook.iam.exception.BusinessException;
import tracebook.iam.mapper.SpaceMapper;

@Service
@RequiredArgsConstructor
public class SpaceService {

    private final SpaceMapper spaceMapper;

    public Space createSpace(Long userId, String name, String kind) {
        Space space = new Space(null, name, kind, userId, null, null);
        spaceMapper.insert(space);
        // if (row == 0) {
        //     throw new BusinessException(
        //         HttpStatus.CONFLICT.value(),
        //         "该用户已有同名空间"
        //     );
        // }
        return space;
    }

    public Space getDefaultSpace(Long userId) {
        LambdaQueryWrapper<Space> wrapper = new LambdaQueryWrapper<>();
        wrapper
            .eq(Space::getCreatedBy, userId)
            .eq(Space::getKind, "PERSONAL")
            .orderByAsc(Space::getCreatedAt)
            .last("LIMIT 1");
        Space defaultSpace = spaceMapper.selectOne(wrapper);
        return defaultSpace;
    }
}
