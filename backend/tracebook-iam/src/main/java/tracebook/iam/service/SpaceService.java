package tracebook.iam.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tracebook.iam.dto.common.PageResponse;
import tracebook.iam.dto.space.GetSpacesRequest;
import tracebook.iam.dto.space.SpaceResponse;
import tracebook.iam.entity.Space;
import tracebook.iam.entity.SpaceMember;
import tracebook.iam.entity.User;
import tracebook.iam.enums.SpaceKind;
import tracebook.iam.enums.SpaceRole;
import tracebook.iam.exception.BusinessException;
import tracebook.iam.mapper.SpaceMapper;
import tracebook.iam.mapper.SpaceMemberMapper;

@Service
@RequiredArgsConstructor
public class SpaceService {

    private final SpaceMapper spaceMapper;
    private final SpaceMemberMapper spaceMemberMapper;

    @Transactional
    public Space createSpace(Long userId, String name, SpaceKind kind) {
        Space space = new Space(null, name, kind, userId, null, null);
        spaceMapper.insert(space);
        if (kind == SpaceKind.TEAM) {
            spaceMemberMapper.insert(new SpaceMember(null, space.getId(), userId, SpaceRole.ADMIN, null, null));
        }
        return space;
    }

    public Space getDefaultSpace(Long userId) {
        LambdaQueryWrapper<Space> wrapper = new LambdaQueryWrapper<>();
        wrapper
            .eq(Space::getOwnerId, userId)
            .eq(Space::getKind, SpaceKind.PERSONAL)
            .orderByAsc(Space::getCreatedAt)
            .last("LIMIT 1");
        Space defaultSpace = spaceMapper.selectOne(wrapper);
        return defaultSpace;
    }

    public PageResponse<SpaceResponse> getSpaces(
        Long id,
        GetSpacesRequest getSpacesRequest
    ) {
        Page<SpaceResponse> spacePage = new Page<>(
            getSpacesRequest.page(),
            getSpacesRequest.size()
        );
        spaceMapper.selectSpaces(spacePage, id, getSpacesRequest);
        return new PageResponse<SpaceResponse>(
            spacePage.getRecords(),
            spacePage.getTotal()
        );
    }
}
