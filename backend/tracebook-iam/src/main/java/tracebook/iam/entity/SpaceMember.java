package tracebook.iam.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import tracebook.iam.enums.SpaceKind;
import tracebook.iam.enums.SpaceRole;

@Data
@AllArgsConstructor
@TableName("iam_space_member")
public class SpaceMember {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long spaceId;
    private Long userId;
    private SpaceRole role;

    @TableField(fill = FieldFill.INSERT, updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
