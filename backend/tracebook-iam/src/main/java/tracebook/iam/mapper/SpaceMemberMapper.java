package tracebook.iam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import tracebook.iam.dto.space.GetSpacesRequest;
import tracebook.iam.dto.space.SpaceResponse;
import tracebook.iam.entity.Space;
import tracebook.iam.entity.SpaceMember;

@Mapper
public interface SpaceMemberMapper extends BaseMapper<SpaceMember> {
    Page<SpaceResponse> selectSpaces(
        Page<SpaceResponse> spacePage,
        Long userId,
        GetSpacesRequest getSpacesRequest
    );
}
