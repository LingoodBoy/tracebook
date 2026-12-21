package tracebook.iam.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import tracebook.iam.entity.User;

@Mapper
public interface UserMapper extends BaseMapper<User> {}
