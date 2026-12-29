# IAM 模块设计（账号与空间权限）

**Maven 模块**　`tracebook-iam`　**服务名**　`iam-service`　**Java 根包**　`tracebook.iam`

## 1. 模块职责

IAM（身份与访问管理）负责身份认证，管理账号、个人空间、团队空间、团队成员和 API Key。

IAM 根据用户身份、空间角色和 API Key 的授权范围判断操作权限。

## 2. 核心流程

```mermaid
flowchart TB
    Register[注册并创建默认个人空间] --> Token[签发 JWT]
    Login[账号密码验证通过] --> Token
    Token --> Profile[获取本人资料和默认空间]

    Profile --> Space[创建空间]
    Space -->|个人空间| Owner[本人拥有管理权]
    Space -->|团队空间| Admin[创建者成为管理员]

    Profile --> Keys[管理本人的 API Key]
    Keys --> Create["创建 Key<br/>设置授权空间和有效期"]
    Keys --> Other[查看、复制或删除 Key]

    Profile --> Members[查看团队成员]
    Members -->|仅管理员| Manage["添加或移除成员、调整角色<br/>至少保留一名管理员"]

    Create -.-> Agent([Agent 携带 Key 提交或检索])
    Agent --> Valid{Key 是否有效}
    Valid -->|否| Deny[拒绝访问]
    Valid -->|是| Scope{Key 是否授权目标空间}
    Scope -->|否| Deny
    Scope -->|是| Access{"创建者当前<br/>能否访问该空间"}
    Access -->|否| Deny
    Access -->|是| Allow[允许提交或检索]

    classDef approved fill:#e2f5ed,stroke:#30936e,color:#14533a
    classDef rejected fill:#fceaea,stroke:#c55a5a,color:#882828
    class Allow approved
    class Deny rejected
```

### 2.1 注册、登录与退出

1. 注册时，IAM 在同一事务中创建账号和默认个人空间“我的个人空间”。两者都创建成功后，用户自动登录。
2. 已注册用户用账号和密码登录。账号不存在或密码错误时，统一提示“账号或密码错误”。
3. 注册或登录成功后，IAM 只返回令牌信息。网页保存令牌，调用 A03 查询本人资料和默认空间 ID，新用户直接进入默认个人空间。
4. 重新打开网页时，若浏览器中保存了令牌，网页携带该令牌调用 A03 恢复登录状态。若返回 `401`，清除令牌并提示重新登录。
5. 主动退出时，网页清除登录令牌。已签发的令牌到期前仍然有效。

### 2.2 创建空间与管理成员

个人空间仅限创建者访问和管理。创建团队时，IAM 在同一事务中创建团队空间，并将创建者设为首名管理员。

管理员输入已注册用户的账号即可添加成员。新成员默认为普通成员，管理员可以调整其角色或将其移出团队。

**团队必须始终保留至少一名管理员。** 变更成员时，IAM 先在事务内锁定团队空间，再确认操作者仍有管理权。降级或移除管理员前，还要在锁内核对管理员人数。即使仅有的两名管理员同时把自己降为普通成员，也最多只有一人成功。

### 2.3 创建、复制与删除 API Key

- **创建**时，IAM 校验授权空间和有效期，生成随机串并加密。在同一事务中写入 Key 记录，取得自增 ID，再保存授权关系。事务提交后，按 `tb_<ID>_<随机串>` 拼出完整 Key 并返回。
- **复制**时，IAM 确认 Key 属于当前用户，解密随机串，再用原 ID 拼出完整 Key。
- **删除**时，IAM 确认归属，在同一事务中删除 Key 和授权关系。删除后，该 Key 立即失效。

### 2.4 验证身份与检查权限

1. **确认身份。** 网页请求校验 JWT 签名。Agent 请求从 Key 中提取 ID，按主键查到记录后，解密并核对随机串。两种请求都要检查凭证是否过期、用户是否存在。
2. **查询当前角色。** 个人空间的创建者角色固定为 `ADMIN`。团队空间按当前成员角色判断权限，成员变更提交后立即生效，无需重新登录。
3. **判断能否执行操作。** 管理员和普通成员都能访问空间，只有管理员能管理空间。使用 Key 提交或检索时，IAM 还要复查 Key 是否存在、是否属于该用户、是否过期。只有创建者当前能访问且 Key 已获授权的空间才允许提交或检索。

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

个人空间按 `created_by` 判断归属。团队空间按 `iam_team_member` 中的当前角色判断权限，创建者没有额外权限。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT AUTO_INCREMENT` | 空间主键 |
| `name` | `VARCHAR(100)` | 空间名称 |
| `kind` | `VARCHAR(8)` | `PERSONAL` 或 `TEAM` |
| `created_by` | `BIGINT` | 空间创建者，关联 `iam_user.id`，个人空间和团队空间均必填 |
| `created_at` | `DATETIME(3)` | 空间创建时间 |
| `updated_at` | `DATETIME(3)` | 空间信息最近修改时间 |

- **名称唯一性**　同一用户创建的个人空间不能重名。仅当 `kind = 'PERSONAL'` 时，`(created_by, name)` 必须唯一。
- **默认空间**　查询 `created_by` 为当前用户且 `kind = 'PERSONAL'` 的空间，按 `created_at, id` 升序取第一条。

### 3.3 iam_team_member（团队成员）

联合唯一索引 `(space_id, user_id)` 防止同一用户重复加入同一团队。另建索引 `(user_id, space_id)`，用于查询用户加入的所有团队。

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
| `role` | `String` | 创建者为 `ADMIN` |
| `canManage` | `Boolean` | 固定为 `true` |
| `createdAt` | `DateTime` | 空间创建时间 |

**异常**　`409` 本人已有同名个人空间。

#### A06 查询已加入的团队

`GET /api/iam/teams`

分页返回本人已加入的团队，列出本人角色、团队成员总数和管理员人数。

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
| `records[].createdAt` | `DateTime` | 空间创建时间 |
| `records[].memberCount` | `Integer` | 团队成员总数，含管理员 |
| `records[].adminCount` | `Integer` | 团队管理员总数 |

#### A07 创建团队

`POST /api/iam/teams`

在同一事务中创建团队空间，并将创建者设为首名管理员。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `name` | `String` | 是 | 团队名称，1～100 个字符 |

**返回**　`201`　`SpaceResponse`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `String` | 团队空间 ID |
| `name` | `String` | 团队名称 |
| `kind` | `String` | 固定为 `TEAM` |
| `role` | `String` | 创建者为首名 `ADMIN` |
| `canManage` | `Boolean` | 固定为 `true` |
| `createdAt` | `DateTime` | 空间创建时间 |

### 4.4 团队成员

团队成员可查询成员列表。只有本团队管理员能添加成员、调整角色或移除成员。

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
| `joinedAt` | `DateTime` | 加入团队的时间，调整角色不会改变该时间 |

**异常**　`404` 账号未注册。`409` 用户已在团队中。

#### A10 调整成员角色

`PATCH /api/iam/teams/{spaceId}/members/{userId}`

确认操作者有管理权且变更后团队仍有管理员，再更新目标成员的角色。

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
| `joinedAt` | `DateTime` | 加入团队的时间，调整角色不会改变该时间 |

**异常**　`404` 成员不存在。`409` 不能降级最后一名管理员。

#### A11 移除成员

`DELETE /api/iam/teams/{spaceId}/members/{userId}`

管理员移除成员时须保留至少一名管理员，移除成功后该成员及其名下的 Key 立即失去团队访问权。

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `spaceId` | `String` | 是 | 路径中的团队空间 ID |
| `userId` | `String` | 是 | 目标成员的用户 ID，取自 A08 的 `records[].userId` |

**返回**　`204 No Content`，无响应体。

**异常**　`404` 成员不存在。`409` 不能移除最后一名管理员。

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

根据凭证类型、当前角色和 Key 授权范围，判断请求者能否在目标空间执行指定操作。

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
