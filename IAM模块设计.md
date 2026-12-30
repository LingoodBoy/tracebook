# IAM 模块设计（账号与空间权限）

**Maven 模块**　`tracebook-iam`　**服务名**　`iam-service`　**Java 根包**　`tracebook.iam`

## 1. 模块职责

IAM（身份与访问管理）负责身份认证，管理账号、个人空间、团队空间、团队成员和 API Key，处理团队空间所有权转让。

IAM 根据用户身份、空间所有权、成员角色和 API Key 的授权范围判断操作权限。团队空间数据由 Knowledge 导入和导出，IAM 负责校验操作者是否为当前所有者。

## 2. 核心流程

```mermaid
flowchart TB
    Register[注册并创建默认个人空间] --> Token[签发 JWT]
    Login[账号密码验证通过] --> Token
    Token --> Profile[获取本人资料和默认空间]

    Profile --> Space[创建空间]
    Space -->|个人空间| Owner[本人拥有管理权]
    Space -->|团队空间| Admin[成为空间所有者并拥有管理员权限]

    Profile --> Keys[管理本人的 API Key]
    Keys --> Create["创建 Key<br/>设置授权空间和有效期"]
    Keys --> Other[查看、复制或删除 Key]

    Profile --> Members[在空间管理中查看团队成员]
    Members -->|管理员| Manage["添加成员、调整角色或移除成员<br/>不能降级或移除当前所有者"]
    Members -->|仅当前所有者| Transfer[将所有权转让给另一名成员]
    Transfer --> Handover[新旧所有者均为管理员]
    Members -->|仅当前所有者| Package[Knowledge 校验所有权后导入或导出数据]

    Create -.-> Agent([Agent 携带 Key 提交或检索])
    Agent --> Valid{Key 是否有效}
    Valid -->|否| Deny[拒绝访问]
    Valid -->|是| Scope{Key 是否授权目标空间}
    Scope -->|否| Deny
    Scope -->|是| Access{"Key 创建者当前<br/>能否访问该空间"}
    Access -->|否| Deny
    Access -->|是| Allow[允许提交或检索]

    classDef approved fill:#e2f5ed,stroke:#30936e,color:#14533a
    classDef rejected fill:#fceaea,stroke:#c55a5a,color:#882828
    class Allow approved
    class Deny rejected
```

### 2.1 注册、登录与退出

1. 新用户填写账号、姓名和密码，提交注册。注册后系统创建账号和默认个人空间“我的个人空间”。
2. 已注册用户输入账号和密码。验证通过后，用户进入工作台，可以访问自己的个人空间和已加入的团队空间。
3. 用户点击“退出登录”后，系统清除当前浏览器中的登录凭证和用户信息，返回登录页。再次访问工作台时，用户需要重新登录。

### 2.2 创建空间与管理团队成员

1. 用户填写空间名称，创建成功后成为该空间的所有者。个人空间仅限本人访问和管理。团队空间的所有者自动拥有管理员权限。
2. 管理员在团队空间中输入已注册用户的账号，将其添加为普通成员。新成员可进入该空间查看已发布的经验或提交新经验。
3. 成员列表在当前所有者姓名旁显示“所有者”标签。管理员可以调整其他成员的角色或将其移出空间。任何人都不能降级或移除当前所有者，包括所有者本人。
4. 角色变更立即生效。成员被移除后，本人及其创建的 API Key 都失去对该空间的访问权限。

### 2.3 转让团队空间所有权（E4-S6）

1. 当前所有者在“空间管理”中选择本团队的另一名成员作为接收人。普通成员和管理员均可接收。
2. 页面显示空间名称、接收人姓名和账号，说明双方权限变化。取消后保持原状。确认后，IAM 重新核对发起人是否仍为所有者、接收人是否仍在团队内。
3. 转让成功后，接收人成为唯一所有者并拥有管理员权限。“所有者”标签随之转移。原所有者保留管理员角色，之后可以被降级或移除。
4. 空间 ID、成员名单、内容、历史版本和索引保持不变。API Key 仍归各自的创建者，访问范围随其当前权限变化。

### 2.4 创建、使用与删除 API Key

1. 用户创建 API Key 时，选择授权空间并设置有效期。默认授权当前及今后可访问的全部空间，且长期有效。用户也可以只授权指定空间，或设置到期时间。
2. 用户复制生成的 API Key，配置到 Agent 中。Agent 使用同一个 Key 提交经验或检索内容，操作身份为 Key 的创建者。
3. 用户可以在自己的 API Key 列表中再次复制或删除 Key。Key 到期或被删除后立即失效，Agent 无法再使用它提交或检索内容。

### 2.5 验证身份与检查权限

1. 用户通过网页登录后，IAM 根据登录凭证确认用户身份。Agent 提交或检索内容时，IAM 根据 API Key 确认创建者的身份。凭证无效、已过期或用户不存在时，系统拒绝请求。
2. 团队成员都能查看已发布的经验，管理员可以审核新提交的经验。只有当前所有者可以转让团队空间所有权。
3. 导出团队空间数据时，Knowledge 向 IAM 确认操作者是源空间所有者。导入预览和确认导入时，分别校验目标空间所有权。导入不会为原提交人授予目标空间权限。
4. Agent 提交或检索内容时，IAM 同时检查 Key 创建者的访问权限和 API Key 的授权范围。只有创建者当前能访问目标空间，且 Key 已获该空间授权，系统才允许操作。

## 3. 数据模型

IAM 在 `tracebook` 库中使用 5 张表，表名统一使用 `iam_` 前缀和单数名词。除明确标注可空的字段外，所有字段均为 `NOT NULL`，时间统一按 UTC 存储。

主键和关联字段使用有符号 `BIGINT`，Java 中对应 `Long`。自增主键使用 `@TableId(type = IdType.AUTO)`。

### 3.1 iam_user（账号）

账号由 3～30 位英文字母、数字或下划线组成。注册、登录和添加成员时，先去掉账号首尾空白，再转为小写。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT AUTO_INCREMENT` | 用户主键 |
| `account` | `VARCHAR(30)` | 登录账号，全平台唯一 |
| `display_name` | `VARCHAR(50)` | 显示姓名，对应接口的 `name` |
| `password_hash` | `VARCHAR(100)` | 密码的 BCrypt 哈希 |
| `created_at` | `DATETIME(3)` | 注册时间 |
| `updated_at` | `DATETIME(3)` | 账号最近修改时间 |

### 3.2 iam_space（空间）

空间只记录当前所有者。创建空间时，将当前用户的 ID 写入 `owner_id`。个人空间不可转让。团队空间转让时，将 `owner_id` 更新为接收人的用户 ID。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT AUTO_INCREMENT` | 空间主键 |
| `name` | `VARCHAR(100)` | 空间名称 |
| `kind` | `VARCHAR(8)` | `PERSONAL` 或 `TEAM` |
| `owner_id` | `BIGINT` | 当前唯一所有者，关联 `iam_user.id` |
| `created_at` | `DATETIME(3)` | 空间创建时间 |
| `updated_at` | `DATETIME(3)` | 空间信息最近修改时间 |

- **名称唯一性**　同一用户的个人空间不能重名。仅当 `kind = 'PERSONAL'` 时，`(owner_id, name)` 必须唯一。
- **默认空间**　查询 `owner_id` 为当前用户 ID 且 `kind = 'PERSONAL'` 的空间，按 `created_at, id` 升序取第一条。
- **已有空间**　将原有的空间归属列直接重命名为 `owner_id`，保留已有数据。

### 3.3 iam_team_member（团队成员）

联合唯一索引 `(space_id, user_id)` 防止同一用户重复加入同一团队。另建索引 `(user_id, space_id)`，用于查询用户加入的所有团队。

团队角色只有 `ADMIN` 和 `MEMBER`。每个团队的 `iam_space.owner_id` 必须对应本团队的一条 `ADMIN` 成员记录。所有权由空间记录确定，成员表不另存所有者标记。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT AUTO_INCREMENT` | 团队成员记录主键 |
| `space_id` | `BIGINT` | 关联 `iam_space.id`，仅限团队空间 |
| `user_id` | `BIGINT` | 关联 `iam_user.id` |
| `role` | `VARCHAR(6)` | 管理员 `ADMIN` 或普通成员 `MEMBER` |
| `created_at` | `DATETIME(3)` | 加入时间，对应 `joinedAt` |
| `updated_at` | `DATETIME(3)` | 角色最近修改时间 |

### 3.4 iam_api_key（API Key）

Key 格式为 `tb_<ID>_<随机串>`。例如 `tb_2001_…` 中的 `2001` 是 Key 记录的 ID，只用于查找记录。身份验证还必须核对随机串。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT AUTO_INCREMENT` | Key 主键，也是完整 Key 中的 ID |
| `owner_id` | `BIGINT` | 创建人，关联 `iam_user.id`，也是 Agent 提交内容时的提交者 |
| `name` | `VARCHAR(100)` | Key 名称 |
| `secret_ciphertext` | `VARBINARY(256)` | API Key 随机串的密文 |
| `scope_mode` | `VARCHAR(8)` | `ALL` 全部可访问空间，`SELECTED` 仅指定空间 |
| `expires_at` | `DATETIME(3)` | 到期时间，可空，`NULL` 表示长期有效 |
| `created_at` | `DATETIME(3)` | Key 创建时间 |
| `updated_at` | `DATETIME(3)` | Key 信息最近修改时间 |

随机串由 32 字节安全随机数经 Base64URL 编码生成，去掉末尾的填充符后为 43 个字符。IAM 使用 Google Tink（AES-256-GCM）加密随机串，直接保存返回的密文。加密密钥通过环境变量注入。

列表索引为 `(owner_id, created_at, id)`。查询列表时，直接取 `tb_<ID>_` 的前 5 位作为 `prefix`，无需读取或解密密文。

### 3.5 iam_api_key_space（Key 授权空间）

联合唯一索引 `(key_id, space_id)` 防止同一个 Key 重复授权同一空间。授权前先确认创建者当前仍能访问目标空间。

- `ALL` 无需写入或查询本表。
- `SELECTED` 按 Key ID 和目标空间 ID 查询，只有匹配的记录才能授权。即使该 Key 的关联记录全部丢失，也不会变成全部授权。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT AUTO_INCREMENT` | Key 授权记录主键 |
| `key_id` | `BIGINT` | 关联 `iam_api_key.id` |
| `space_id` | `BIGINT` | 关联 `iam_space.id` |
| `created_at` | `DATETIME(3)` | 授权关系创建时间 |
| `updated_at` | `DATETIME(3)` | 授权关系最近修改时间 |

## 4. API 设计

### 4.1 调用约定

- A01、A02 允许匿名访问。其余网页接口使用请求头 `Authorization: Bearer <JWT>`。内部接口 I01～I03 使用服务凭证 `X-Service-Token`。
- 路径中的 `{参数名}` 替换为实际值。其余参数在 GET 请求中放入查询字符串，在 POST、PATCH 请求中放入 JSON 请求体。
- ID 为正整数。字段表中标为 `Long` 的 ID 使用 JSON 数字，标为 `String` 的 ID 使用十进制字符串。
- `DateTime` 使用带时区的 ISO 8601 格式。选填参数可以省略，只有明确标注可空的参数才接受 `null`。
- 响应包含 `code`、`message` 和 `data`。各接口的返回表列出 `data` 中的字段，`records[].id` 表示分页列表中每条记录的 ID。
- 异常响应中，`code` 与 HTTP 状态码一致，`message` 说明失败原因，`data` 为 `null`。

### 4.2 注册与登录

JWT 默认有效期 300 小时，使用 HS256 签名，签名密钥配置在springboot配置文件。令牌需记录用户 ID、签发时间和到期时间。

#### A01 注册

`POST /api/iam/register`

在同一事务中创建账号和默认个人空间“我的个人空间”，成功后签发 JWT，用户自动登录。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `account` | `String` | 是 | 3～30 位英文字母 |
| `name` | `String` | 是 | 显示姓名，1～50 个字符 |
| `password` | `String` | 是 | 至少 6 个字符 |

**返回**　`201`　`TokenResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `accessToken` | `String` | 登录令牌 |
| `tokenType` | `String` | 固定为 `Bearer` |
| `expiresAt` | `DateTime` | 令牌到期时间 |

**异常**　`409` 账号已注册。

#### A02 登录

`POST /api/iam/login`

校验账号和密码，通过后签发 JWT。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `account` | `String` | 是 | 3～30 位英文字母 |
| `password` | `String` | 是 | 至少 6 个字符 |

**返回**　`200`　`TokenResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `accessToken` | `String` | 登录令牌 |
| `tokenType` | `String` | 固定为 `Bearer` |
| `expiresAt` | `DateTime` | 令牌到期时间 |

**异常**　`401` 账号或密码错误。

#### A03 查看本人信息

`GET /api/iam/me`

根据 JWT 查询本人资料和默认个人空间 ID。

无请求参数。

**返回**　`200`　`UserResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `Long` | 用户 ID |
| `account` | `String` | 登录账号 |
| `name` | `String` | 显示姓名 |
| `createdAt` | `DateTime` | 注册时间 |
| `updatedAt` | `DateTime` | 账号最近修改时间 |
| `defaultSpaceId` | `Long` | 默认个人空间 ID |

### 4.3 空间与团队

#### A04 查询空间

`GET /api/iam/spaces`

按空间类型和权限筛选当前用户可访问的空间，再分页返回结果，两个条件可同时使用。

| 参数 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | `Integer` | 否 | 1 | 页码，最小为 1 |
| `size` | `Integer` | 否 | 10 | 每页数量，范围 1～100 |
| `kind` | `String` | 否 | 不限 | `PERSONAL` 个人空间，`TEAM` 团队空间 |
| `access` | `String` | 否 | `READ` | `READ` 返回所有可访问空间，`MANAGE` 只返回有管理权的空间 |

**返回**　`200`　`PageResponse<SpaceResponse>`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `records` | `SpaceResponse[]` | 本页空间 |
| `total` | `Long` | 符合筛选条件的记录总数 |
| `records[].id` | `String` | 空间 ID，团队空间的 ID 也是团队 ID |
| `records[].name` | `String` | 空间名称 |
| `records[].kind` | `String` | `PERSONAL` 个人空间，`TEAM` 团队空间 |
| `records[].role` | `String` | 当前用户的角色，`ADMIN` 管理员或 `MEMBER` 普通成员 |
| `records[].canManage` | `Boolean` | 当前用户是否有管理权 |
| `records[].isOwner` | `Boolean` | 当前用户是否为该空间的所有者 |
| `records[].createdAt` | `DateTime` | 空间创建时间 |

#### A05 创建个人空间

`POST /api/iam/spaces`

确认当前用户没有同名个人空间后，为其创建个人空间。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 是 | 个人空间名称，1～100 个字符 |

**返回**　`201`　`SpaceResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `String` | 个人空间 ID |
| `name` | `String` | 空间名称 |
| `kind` | `String` | 固定为 `PERSONAL` |
| `role` | `String` | 固定为 `ADMIN` |
| `canManage` | `Boolean` | 固定为 `true` |
| `isOwner` | `Boolean` | 固定为 `true` |
| `createdAt` | `DateTime` | 空间创建时间 |

**异常**　`409` 本人已有同名个人空间。

#### A06 查询已加入的团队

`GET /api/iam/teams`

分页返回本人已加入的团队，列出本人角色、是否为所有者、团队成员总数和管理员人数。

| 参数 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | `Integer` | 否 | 1 | 页码，最小为 1 |
| `size` | `Integer` | 否 | 10 | 每页数量，范围 1～100 |

**返回**　`200`　`PageResponse<TeamResponse>`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `records` | `TeamResponse[]` | 本页团队 |
| `total` | `Long` | 符合筛选条件的记录总数 |
| `records[].id` | `String` | 团队空间 ID |
| `records[].name` | `String` | 团队名称 |
| `records[].kind` | `String` | 固定为 `TEAM` |
| `records[].role` | `String` | 当前用户的角色，`ADMIN` 管理员或 `MEMBER` 普通成员 |
| `records[].canManage` | `Boolean` | 当前用户是否有管理权 |
| `records[].isOwner` | `Boolean` | 当前用户是否为该团队空间的所有者。为 `true` 时显示转让所有权、导入和导出入口 |
| `records[].createdAt` | `DateTime` | 空间创建时间 |
| `records[].memberCount` | `Integer` | 团队成员总数，含管理员 |
| `records[].adminCount` | `Integer` | 团队管理员总数 |

#### A07 创建团队

`POST /api/iam/teams`

在同一事务中创建团队空间，将当前用户设为所有者，并写入其 `ADMIN` 成员记录。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 是 | 团队名称，1～100 个字符 |

**返回**　`201`　`SpaceResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `String` | 团队空间 ID |
| `name` | `String` | 团队名称 |
| `kind` | `String` | 固定为 `TEAM` |
| `role` | `String` | 固定为 `ADMIN` |
| `canManage` | `Boolean` | 固定为 `true` |
| `isOwner` | `Boolean` | 固定为 `true` |
| `createdAt` | `DateTime` | 空间创建时间 |

### 4.4 团队成员与所有权

团队成员可查询成员列表。管理员能添加成员、调整角色或移除成员。只有当前所有者能转让所有权。

成员变更和所有权转让在事务中先锁定同一条团队空间记录，再读取最新的所有者和成员信息，核验操作者权限及目标成员资格。调整角色或移除成员时，若目标用户 ID 等于 `iam_space.owner_id`，则拒绝操作。这样可以避免转让期间接收人同时被移除或降级。

#### A08 查询团队成员

`GET /api/iam/teams/{spaceId}/members`

确认当前用户属于该团队后，分页返回团队成员及其角色。

| 参数 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `spaceId` | `String` | 是 | — | 路径中的团队空间 ID |
| `page` | `Integer` | 否 | 1 | 页码，最小为 1 |
| `size` | `Integer` | 否 | 10 | 每页数量，范围 1～100 |

**返回**　`200`　`PageResponse<MemberResponse>`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `records` | `MemberResponse[]` | 本页成员 |
| `total` | `Long` | 符合筛选条件的记录总数 |
| `records[].userId` | `String` | 成员的用户 ID |
| `records[].account` | `String` | 登录账号 |
| `records[].name` | `String` | 显示姓名 |
| `records[].role` | `String` | `ADMIN` 管理员或 `MEMBER` 普通成员 |
| `records[].isOwner` | `Boolean` | 该成员的用户 ID 是否等于空间的 `owner_id`。为 `true` 时显示“所有者”标签，隐藏调整角色和移除操作 |
| `records[].joinedAt` | `DateTime` | 加入团队的时间，调整角色不会改变该时间 |

#### A09 添加成员

`POST /api/iam/teams/{spaceId}/members`

确认操作者是团队管理员后，按账号查找已注册用户，将其直接添加为普通成员。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `spaceId` | `String` | 是 | 路径中的团队空间 ID |
| `account` | `String` | 是 | 已注册用户的登录账号，3～30 位英文字母 |

**返回**　`201`　`MemberResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `userId` | `String` | 成员的用户 ID |
| `account` | `String` | 登录账号 |
| `name` | `String` | 显示姓名 |
| `role` | `String` | 新成员的角色为 `MEMBER` |
| `isOwner` | `Boolean` | 新添加的成员固定为 `false` |
| `joinedAt` | `DateTime` | 加入团队的时间，调整角色不会改变该时间 |

**异常**　`404` 账号未注册。`409` 用户已在团队中。

#### A10 调整成员角色

`PATCH /api/iam/teams/{spaceId}/members/{userId}`

确认操作者是管理员且目标成员不是当前所有者后，更新目标成员的角色。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `spaceId` | `String` | 是 | 路径中的团队空间 ID |
| `userId` | `String` | 是 | 目标成员的用户 ID，取自 A08 的 `records[].userId` |
| `role` | `String` | 是 | 新角色，`ADMIN` 管理员或 `MEMBER` 普通成员 |

**返回**　`200`　`MemberResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `userId` | `String` | 成员的用户 ID |
| `account` | `String` | 登录账号 |
| `name` | `String` | 显示姓名 |
| `role` | `String` | `ADMIN` 管理员或 `MEMBER` 普通成员 |
| `isOwner` | `Boolean` | 成功调整角色的成员固定为 `false` |
| `joinedAt` | `DateTime` | 加入团队的时间，调整角色不会改变该时间 |

**异常**　`404` 成员不存在。`409` 不能更改当前所有者的角色。

#### A11 移除成员

`DELETE /api/iam/teams/{spaceId}/members/{userId}`

管理员可移除当前所有者以外的成员。移除成功后，该成员及其名下的 Key 立即失去团队访问权。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `spaceId` | `String` | 是 | 路径中的团队空间 ID |
| `userId` | `String` | 是 | 目标成员的用户 ID，取自 A08 的 `records[].userId` |

**返回**　`204 No Content`，无响应体。

**异常**　`404` 成员不存在。`409` 不能移除当前所有者。

#### A16 转让团队空间所有权

`POST /api/iam/teams/{spaceId}/transfer-ownership`

用户确认转让后调用。IAM 从登录身份取得操作者 ID，锁定团队空间后确认操作者仍是当前所有者，且接收人是本团队内的另一名成员。在同一事务中将接收人的角色设为 `ADMIN`，将 `iam_space.owner_id` 更新为接收人的用户 ID。原所有者保留 `ADMIN` 角色。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `spaceId` | `String` | 是 | 路径中的团队空间 ID |
| `newOwnerId` | `String` | 是 | 接收人的用户 ID，取自 A08 的 `records[].userId` |

**返回**　`204 No Content`，无响应体。页面刷新团队列表和成员列表，更新操作入口、所有者标签及管理员人数。

**异常**　`400` 接收人为本人。`403` 操作者不是当前所有者。`404` 团队空间不存在或接收人不在团队中。

### 4.5 API Key

用户只能管理自己创建的 Key。创建和复制 Key 的响应均设置 `Cache-Control: no-store`。

#### A12 查询 API Key

`GET /api/iam/api-keys`

分页查询本人创建的 Key，逐个计算到期状态和有效空间数，列表只展示 Key 的前 5 位。

| 参数 | 类型 | 必填 | 默认值 | 说明 |
| --- | --- | --- | --- | --- |
| `page` | `Integer` | 否 | 1 | 页码，最小为 1 |
| `size` | `Integer` | 否 | 10 | 每页数量，范围 1～100 |

**返回**　`200`　`PageResponse<ApiKeyResponse>`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `records` | `ApiKeyResponse[]` | 本页 Key，不含完整值 |
| `total` | `Long` | 符合筛选条件的记录总数 |
| `records[].id` | `String` | Key ID，用于复制或删除 |
| `records[].name` | `String` | Key 名称 |
| `records[].prefix` | `String` | 完整 Key 的前 5 位，页面展示时追加省略号 |
| `records[].scope` | `String[]` | 指定的空间 ID 数组。`[]` 表示全部可访问空间 |
| `records[].expiresAt` | `DateTime` | 到期时间，`null` 表示长期有效 |
| `records[].status` | `String` | `ACTIVE` 未过期，`EXPIRED` 已过期 |
| `records[].effectiveSpaceCount` | `Integer` | 授权范围内创建者当前仍可访问的空间数量 |
| `records[].createdAt` | `DateTime` | Key 创建时间 |

`status` 只表示是否过期。未过期但 `effectiveSpaceCount` 为 0 时，页面显示“无可访问空间”。

#### A13 创建 API Key

`POST /api/iam/api-keys`

校验授权空间和有效期，生成 API Key，保存密文及授权关系后返回完整 Key。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 是 | Key 名称，去除首尾空白后为 1～100 个字符 |
| `scope` | `String[]` | 否 | 空间 ID 数组，默认 `[]`，表示全部授权。不接受 `null` |
| `expiresAt` | `DateTime` | 否 | 默认 `null`，表示长期有效。指定时间须晚于当前时间 |

同一个 Key 可提交和检索，共用授权范围和有效期。全部授权（`ALL`）包含以后新增的可访问空间。传入非空数组时，只授权指定空间（`SELECTED`）。服务端对 ID 去重，任何一个空间无权访问都会导致创建失败。

**返回**　`201`　`CreateApiKeyResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `String` | Key ID，用于复制或删除 |
| `name` | `String` | Key 名称 |
| `prefix` | `String` | 完整 Key 的前 5 位，页面展示时追加省略号 |
| `scope` | `String[]` | 指定的空间 ID 数组。`[]` 表示全部可访问空间 |
| `expiresAt` | `DateTime` | 到期时间，`null` 表示长期有效 |
| `status` | `String` | `ACTIVE` 未过期，`EXPIRED` 已过期 |
| `effectiveSpaceCount` | `Integer` | 授权范围内创建者当前仍可访问的空间数量 |
| `createdAt` | `DateTime` | Key 创建时间 |
| `secret` | `String` | 完整 Key，创建成功后默认隐藏，可查看或复制 |

**异常**　`400` 授权范围 `scope` 不能为 `null`。`400` 到期时间必须晚于当前时间。`403` 指定了无权访问的空间。

#### A14 删除 API Key

`DELETE /api/iam/api-keys/{keyId}`

确认 Key 属于当前用户后，一并删除 Key 和授权关系，使其立即失效。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `keyId` | `String` | 是 | 路径中的 Key ID，取自 A12 的 `id` |

**返回**　`204 No Content`，无响应体。

**异常**　`404` Key 不存在或不属于本人。

#### A15 复制 API Key

`POST /api/iam/api-keys/{keyId}/reveal`

确认 Key 属于当前用户后，解密随机串并拼出完整 Key 供复制。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `keyId` | `String` | 是 | 路径中的 Key ID，取自 A12 的 `id` |

本人仍可复制已过期的 Key。

**返回**　`200`　`ApiKeySecretResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `secret` | `String` | 完整 Key |

**异常**　`404` Key 不存在或不属于本人。

### 4.6 内部认证与授权

I01 验证身份。I02 和 I03 按下表判断操作权限。

| 操作 `action` | 允许的身份 | 通过条件 |
| --- | --- | --- |
| `READ_SPACE` | JWT | 用户是空间管理员或普通成员 |
| `MANAGE_SPACE` | JWT 或索引任务（仅 I02） | 用户是空间管理员 |
| `OWN_SPACE` | JWT | 空间类型为 `TEAM`，且当前用户 ID 等于 `iam_space.owner_id` |
| `SUBMIT_CONTENT` | API Key | Key 有效，目标空间在授权范围内，创建者当前仍可访问该空间 |
| `SEARCH_MEMORY` | API Key | 与提交使用同一个 Key，授权条件相同 |

#### I01 验证凭证

`POST /internal/iam/authenticate`

验证 JWT 或 API Key 的有效性，确认用户存在后返回登录用户或 Key 创建者的身份。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `credentialType` | `String` | 是 | `JWT` 或 `API_KEY` |
| `credential` | `String` | 是 | 完整 JWT 或 API Key。传 JWT 时去掉 `Bearer` 前缀及其后的空格 |

API Key 只按前两个下划线拆分，随机串本身可能含下划线。按 ID 查询记录后，用恒定时间比较传入的随机串和解密结果。格式错误、记录不存在和随机串不匹配均视为凭证无效。

**返回**　`200`　`AuthenticationResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `userId` | `String` | 登录用户或 Key 创建者的 ID |
| `credentialType` | `String` | `JWT` 或 `API_KEY` |
| `keyId` | `String` | 仅使用 API Key 时返回，后续授权使用该 ID |
| `expiresAt` | `DateTime` | 凭证到期时间，长期有效的 Key 返回 `null` |

**异常**　`401` 凭证无效。`401` 登录令牌已过期。`401` API Key 已过期。

#### I02 判断指定空间的操作权限

`POST /internal/iam/authorize`

根据凭证类型、当前所有权、成员角色和 Key 授权范围，判断请求者能否在目标空间执行指定操作。

Knowledge 导出整个团队空间的数据时，对源空间校验 `OWN_SPACE`。导入预览和确认写入时，均对目标空间校验 `OWN_SPACE`。转让后，原所有者仍能通过 `MANAGE_SPACE` 校验，但不能再通过 `OWN_SPACE` 校验。单篇内容和历史版本的导出仍沿用各自的阅读权限。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `principal` | `Object` | 是 | 经认证的请求身份 |
| `principal.userId` | `String` | 是 | 普通请求取自 I01。索引任务使用任务发起人的用户 ID |
| `principal.credentialType` | `String` | 是 | `JWT`、`API_KEY` 或 `INDEX_TASK` |
| `principal.keyId` | `String` | 条件必填 | 仅 `API_KEY` 必传，取自 I01。其他身份不传 |
| `spaceId` | `String` | 是 | 目标空间 ID |
| `action` | `String` | 是 | 本次操作，取值见本节的操作权限表 |

只有 Memory 能持专用服务凭证使用 `INDEX_TASK` 复核 `MANAGE_SPACE`。用户和空间取自任务记录，原 JWT 到期不影响复核。

**返回**　`200`　`AuthorizationResponse`。以 `allowed` 为准，权限不足时返回 `allowed=false`。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `role` | `String` | 当前用户在目标空间的角色。`ADMIN` 为管理员，`MEMBER` 为普通成员，无访问权时为 `NONE` |
| `allowed` | `Boolean` | `true` 允许，`false` 拒绝 |
| `reasonCode` | `String` | 允许时为 `null`，拒绝时返回原因码，例如 `API_KEY_SCOPE_DENIED` |

**异常**　`404` 目标空间不存在。

#### I03 查询允许执行某项操作的空间

`POST /internal/iam/accessible-spaces`

按指定操作筛选当前用户有权访问的空间，使用 API Key 时只返回该 Key 授权范围内的空间。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `principal` | `Object` | 是 | 经认证的请求身份 |
| `principal.userId` | `String` | 是 | 用户 ID，使用 Key 时为创建者 ID |
| `principal.credentialType` | `String` | 是 | `JWT` 或 `API_KEY` |
| `principal.keyId` | `String` | 条件必填 | 仅 `API_KEY` 必传，取自 I01。其他身份不传 |
| `action` | `String` | 是 | 要筛选的操作，取值见本节的操作权限表 |

**返回**　`200`　`AccessibleSpaceResponse[]`。不分页，无匹配时返回 `[]`。下表为数组中每个空间的字段。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `String` | 空间 ID |
| `name` | `String` | 空间名称 |
| `kind` | `String` | `PERSONAL` 或 `TEAM` |
| `role` | `String` | 当前用户的角色，`ADMIN` 或 `MEMBER` |
