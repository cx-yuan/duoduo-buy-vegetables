# 多多买菜（社区团购全栈项目）

基于 Scaffolding-v2 / RuoYi-Vue（Spring Boot 3 + Vue 3）演进的多多买菜社区团购项目，覆盖「商品与库存 → 消费者下单支付 → 平台配送 → 团长收货核销 → 售后退款 → 商品评价」三端业务闭环，并保留脚手架自带的系统管理、代码生成与 Netty WebSocket IM 能力。

## 一、模块与技术架构

| 模块 | 技术栈 | 默认端口 | 职责 |
|------|--------|----------|------|
| `jsj-admin` | Java 21 + Spring Boot 3.5 + Spring Security JWT + MyBatis XML + PageHelper + Quartz | HTTP 8080 | 管理端后端：系统管理 + 全部 `dd/*` 平台/团长业务接口 + 工作台统计 |
| `jsj-admin-ui` | Vue 3 + TypeScript + Vite 6 + Element Plus + Pinia + ECharts | dev 80（代理 `/dev-api` → 8080） | 管理端前端：平台管理员 / 社区团长两套菜单与首页工作台 |
| `jsj-mini` | Java 21 + Spring Boot 3.5 + MyBatis-Plus + Redis + Netty 4.1 | HTTP 8881，WS 9001（`/ws`） | 消费者端接口（`/api/*`）+ IM WebSocket |
| `jsj-uni-app` | Vue 3 + UniApp + Pinia | 按平台（H5 / 小程序 / App） | 消费者移动端（商城、购物车、订单、售后、评价、个人中心） |
| `jsj-service` | MyBatis-Plus 3.5 + Druid + Redis | — | 统一数据源/Redis 配置 + 核心业务 Service + Mapper（admin 与 mini 共用） |
| `jsj-common` | Java 工具类 | — | 通用异常、Jsoup 富文本净化 `HtmlSanitizer`、图片校验等 |
| `generator` | Java 21 + JavaFX + Freemarker | 桌面 GUI | 桌面代码生成器 |
| `sql/` | MySQL 8 | — | 基础库脚本 `admin.sql` / `mini.sql` + 增量脚本 `V001`~`V019` |

### 架构与数据流

```
jsj-admin-ui (Vue3, dev :80)
  → /dev-api 代理 → jsj-admin (:8080) → MyBatis XML → MySQL `ddmc` + Redis
  → 静态图片：/profile/upload/**、/profile/avatar/**（jsj-admin 提供）

jsj-uni-app（消费者端）
  → HTTP :8881 /api/* → jsj-mini → MyBatis-Plus / jsj-service Service → MySQL `ddmc` + Redis
  → 图片资源：按 config.resourceUrl 指向 jsj-admin（默认 http://localhost:8080）
  → WebSocket ws://localhost:9001/ws（Netty IM）
```

> **说明：** 当前 `jsj-admin` 与 `jsj-mini` 共用同一个 `ddmc` 数据库（`jsj-service/src/main/resources/application-common.yml`），但 ORM 风格不同：`jsj-admin` 管理端业务以 MyBatis XML 为主，`jsj-mini` 与共享业务 Service 以 MyBatis-Plus 为主。各 Java 模块独立 Maven 构建，无根级聚合 POM。

### 认证与权限

- **管理端（jsj-admin）**：Spring Security + JWT（Token 存 Redis，默认 30 分钟）+ RBAC。角色 `platform_admin`（平台管理员）与 `community_leader`（社区团长）分别授予不同菜单与按钮权限；工作台统计接口同时校验权限标识与角色，团长不能访问平台全局统计。超管 `admin` 拥有全部权限。
- **消费者端（jsj-mini）**：UUID Token 存 Redis + 数据库 `user_login_session` 会话表，`Authorization: Bearer <token>`；`LoginInterceptor` 默认拦截 `/**`，仅 `@NoLoginRequest` 放行登录/验证码接口。每次请求以数据库会话 + `user.status` 为权威校验，账号禁用/删除/会话过期立即失效；业务接口均按 `UserContext.getUserId()` 校验数据归属。
- **IM WebSocket**：复用消费者 Token，通过 `AUTH` 消息携带鉴权，Redis 校验 + 会话/账号状态校验。

## 二、开发环境与配置要求

### 环境要求

- JDK 21+
- Node.js 18+
- MySQL 8.0+（`V018` 函数唯一索引要求 **MySQL 8.0.13+**，低于该版本按脚本备注降级）
- Redis 6+
- Maven 3.8+（各 Java 模块独立构建）

### 关键配置

**1. 数据源与 Redis（共享）**：`jsj-service/src/main/resources/application-common.yml`

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/ddmc?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&...
    username: root
    password: 123456
  data:
    redis:
      host: ${REDIS_HOST:127.0.0.1}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      database: ${REDIS_DATABASE:0}
```

**2. 文件存储**

| 用途 | 配置项 | 默认值 | 访问方式 |
|------|--------|--------|----------|
| 管理端上传根目录（含商品图/公告图/后台头像） | `ruoyi.profile`（jsj-admin `application.yml`） | `D:/jsj/uploadPath` | `/profile/upload/**`、`/profile/avatar/**` 静态映射（仅图片扩展名，`SafeImageResourceResolver`） |
| 消费者头像目录 | `jsj.file.avatar-dir` / 环境变量 `AVATAR_DIR` | `D:/jsj/uploadPath/avatar` | 数据库保存相对路径 `/profile/avatar/consumer/{userId}/{uuid}.{ext}`，经 `/profile/avatar/**` 访问，前端 `resolveResourceUrl` 解析 |
| 售后退款凭证目录（非公开） | `jsj.file.refund-proof-dir` / 环境变量 `REFUND_PROOF_DIR` | `D:/jsj/uploadPath/refund-proof` | 不映射静态资源，仅通过带登录与归属校验的接口读取/预览 |

> **部署注意：** 消费者头像目录必须与 `jsj-admin` 的 `ruoyi.profile + /avatar` 保持一致（默认均指向 `D:/jsj/uploadPath/avatar`），否则消费者上传的头像无法通过 `/profile/avatar/**` 访问。

**3. 服务端口与环境变量**

| 模块 | 配置项 | 默认 | 环境变量 |
|------|--------|------|----------|
| jsj-admin | `server.port` | 8080 | — |
| jsj-admin | `token.secret`（JWT） | 开发默认值 | `JWT_SECRET`（生产必须替换） |
| jsj-admin | `cors.allowed-origins` | 本地联调地址 | `CORS_ALLOWED_ORIGINS` |
| jsj-mini | `server.port` | 8881（不是 8081） | — |
| jsj-mini | `im.netty.port` / `websocket-path` | 9001 / `/ws` | — |
| jsj-mini | `wx.mini.app-id/secret` | 占位值 | `WX_APP_ID`、`WX_APP_SECRET` |
| jsj-mini | `im.netty.allowed-origins` | 空 | `IM_ALLOWED_ORIGINS` |
| jsj-service | `spring.data.redis.*` | 127.0.0.1:6379 | `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`REDIS_DATABASE` |
| jsj-service | 文件目录 | 见上表 | `AVATAR_DIR`、`REFUND_PROOF_DIR` |

**4. 前端配置**

- `jsj-admin-ui/.env.development`：`VITE_APP_BASE_API=/dev-api`，`VITE_APP_PROXY_TARGET=http://localhost:8080`（Vite 将 `/dev-api` 代理到 jsj-admin）。
- `jsj-uni-app/src/config/index.js`：
  - `development.baseUrl = http://localhost:8881`（jsj-mini）
  - `development.resourceUrl = http://localhost:8080`（图片静态资源，指向 jsj-admin）
  - `development.wsUrl = ws://localhost:9001/ws`
  - 生产环境按实际域名修改 `production` 配置。

## 三、数据库脚本执行顺序

所有脚本目标库均为 `ddmc`（`admin.sql` 自动建库）。**首次初始化**按以下顺序执行：

```bash
# 1. 管理端基础表 + 初始数据 + Quartz（自动 CREATE DATABASE ddmc 并 USE ddmc）
mysql -u root -p < sql/admin.sql

# 2. 消费者用户表 + IM 表（脚本内无 USE，需显式指定 ddmc）
mysql -u root -p ddmc < sql/mini.sql

# 3. 业务表结构（脚本内无 USE，需显式指定 ddmc；仅首次执行）
mysql -u root -p ddmc < sql/V001__product_catalog_simple.sql
mysql -u root -p ddmc < sql/V002__remaining_business_tables.sql

# 4. 增量脚本按编号顺序执行（脚本内已 USE ddmc）
mysql -u root -p ddmc < sql/V003__a01_a02_system_and_category.sql
mysql -u root -p ddmc < sql/V004__a03_product_management.sql
mysql -u root -p ddmc < sql/V005__a04_a05_stock_management.sql
mysql -u root -p ddmc < sql/V006__a06_consumer_management.sql
mysql -u root -p ddmc < sql/V007__a07_a08_pickup_point_management.sql
mysql -u root -p ddmc < sql/V008__a07_a08_leader_account_constraints.sql
mysql -u root -p ddmc < sql/V009__a09_leader_application.sql
mysql -u root -p ddmc < sql/V010__a16_a17_mall_content.sql
mysql -u root -p ddmc < sql/V011__c08_c10_a10_order.sql
mysql -u root -p ddmc < sql/V012__order_snapshot_and_stock_operator.sql
mysql -u root -p ddmc < sql/V013__a11_l03_l04_delivery.sql
mysql -u root -p ddmc < sql/V014__l05_c11_a13_pickup_verify.sql
mysql -u root -p ddmc < sql/V015__a12_l06_delivery_feedback.sql
mysql -u root -p ddmc < sql/V016__a14_c12_l07_refund.sql
mysql -u root -p ddmc < sql/V017__a15_c13_product_review.sql
mysql -u root -p ddmc < sql/V018__c01_c15_l08_account_profile.sql
mysql -u root -p ddmc < sql/V019__a18_l01_dashboard.sql
```

### 脚本依赖与注意事项

- `V001` / `V002` 只建业务表，无菜单/字典；重复执行会报表已存在，仅首次执行。
- `V003` 创建 `platform_admin` / `community_leader` 角色、基础菜单与字典、演示账号；后续 `V004`+ 的菜单挂载依赖 `V003` 的目录（如 2000 商品管理、2100 用户管理）。
- `V007` 创建团长中心目录 `2120`（`/leader-center`），`V010` 创建商城运营目录 `2200`（`/mall`）；`V011`~`V017` 的菜单分别挂在这两个目录下；`V019` 的工作台隐藏权限（2320/2321）依赖 `V007` 与 `V010`。
- `V008` 为 `sys_user.user_name` 增加唯一索引、统一昵称长度；执行前请按脚本末尾核对语句确认无重复账号。
- `V012` 扩展 `dd_order_item.spec_text` 并新增库存流水 `operator_type`，并迁移历史下单/取消流水操作人类型。
- `V018` 为 `user_sensitive_info` 增加仅约束「未删除且非空手机号」的函数唯一索引 `uk_user_sensitive_phone_active`。**执行前必须先运行脚本内注释的只读检查语句**（重复手机号、孤立敏感信息、孤立用户），如发现重复数据需人工核对处理，脚本不会自动删除或合并历史数据。
- `V019` 新增两个隐藏按钮权限（`dd:dashboard:platform` 仅授 `platform_admin`、`dd:dashboard:leader` 仅授 `community_leader`）及两个查询索引（`idx_order_pay_time`、`idx_refund_refund_time`）。
- 增量脚本设计为可重复执行（已存在则跳过）；**已执行的历史增量脚本不要修改**，后续数据库变更请新增 `V020__*.sql`。
- 执行新增菜单/字典的脚本后，请在后台「系统管理 → 字典管理」刷新字典缓存，并重新登录后台账号（或刷新权限缓存）使新菜单/权限生效。
- 本次收尾修复未产生新的数据库变更，无需执行新脚本。

## 四、三类角色账号配置

| 角色 | 登录入口 | 账号来源与配置方式 |
|------|----------|--------------------|
| 平台管理员 `platform_admin` | 管理端 `http://localhost:80` | `V003` 内置演示账号 `platform_admin / admin123`（BCrypt 存储）；可在「系统管理 → 用户管理」维护。默认拥有全部平台业务菜单（商品/库存/消费者/团长/自提点/入驻审核/订单/配送/异常/核销记录/退款/评价/轮播图/公告/工作台）。 |
| 社区团长 `community_leader` | 管理端 `http://localhost:80` | `V003` 内置演示账号 `community_leader / admin123`；但团长业务数据依赖 `dd_leader` 档案及 `dd_pickup_point` 自提点归属。正式流程：消费者提交团长入驻申请 → 平台管理员在「团长入驻审核」通过并配置登录账号、自提点 → 自动创建后台账号并绑定 `community_leader` 角色。也可在「团长管理 / 自提点管理」直接维护。团长仅可访问团长中心菜单（自提点、配送收货、自提订单、提货核销、异常反馈、售后记录、个人中心、工作台），无平台管理权限。 |
| 消费者 | 移动端 `jsj-uni-app`（H5/小程序/App） | 手机号 + 验证码登录，首次验证自动注册（写入 `user` + `user_sensitive_info`，来源类型 2）。开发环境验证码见下节；消费者账号可在后台「消费者管理」查询、查看详情及启停，停用后移动端立即失效。 |

> 演示账号默认密码均为 `admin123`，上线前请修改；`V003` 角色/账号创建语句幂等。

## 五、模拟支付、模拟退款与开发环境验证码

### 模拟支付（C09）

- 消费者在订单确认页提交订单后进入「模拟支付」页面（`pages/order/pay.vue`），页面明确标注「模拟支付」，不接入真实微信/支付宝，不产生真实扣款。
- 点击确认后调用 `POST /api/order/{orderId}/pay`：服务端校验订单归属、待支付未支付状态及未超过提货日期，支付金额读取订单已保存金额，成功后订单状态变为待配送、支付状态变为已支付并保存 `pay_time` 与 `paid_amount_cent`。
- 支付不重复扣减库存；重复支付幂等返回当前订单；待支付订单超过提货日期不可支付，需取消后重新下单；支付与取消通过订单行锁 + 条件更新互斥。

### 模拟退款（C12 / A14）

- 消费者在订单详情/列表对已支付订单申请整单全额退款（`pages/refund/apply.vue`，可上传最多 3 张凭证，单张 ≤5MB，仅 jpg/jpeg/png/gif/bmp，校验真实图片内容），退款金额由服务端按实付 - 已退计算。
- 平台管理员在「商城运营 → 售后退款管理」审核（通过/拒绝，拒绝必填原因），审核通过后点击「模拟退款」执行（`POST /dd/refund/{refundId}/execute`），不接入真实支付渠道。
- 退款执行规则：仅审核通过可执行；执行后退款记录状态变为已退款并记录 `refund_time`，订单状态变为已退款、支付状态变为已退款并累加已退金额；**待配送且尚未分配配送批次**的订单按明细返还真实库存（库存流水类型 6）；已分配批次但未确认收货的订单需等待团长确认收货；已收货/待自提/已完成订单退款不自动增加可售库存；重复执行已退款记录幂等返回，不重复退款、不重复写库存流水。
- 存在待审核/审核通过退款申请的订单不可加入配送批次、不可提货核销；退款凭证不公开访问，仅本人/有权限后台通过受控接口预览。

### 开发环境验证码（C01）

- 当前未接入真实短信平台，不新增外部短信依赖。
- 仅当 `jsj-mini` 以 `dev` 或 `local` profile 启动（`--spring.profiles.active=dev`）时启用「验证码日志调试模式」：调用发送验证码接口后，在 jsj-mini 控制台日志中查看：
  `[sendPhoneCode][dev] 开发环境验证码日志模式，手机号 138****1234 验证码: 123456`
- 非开发环境未配置真实短信服务时，接口明确返回「短信服务暂不可用，请稍后重试」，不会假装发送成功。
- 不设置万能验证码，接口响应不返回验证码；验证码使用 `SecureRandom` 生成 6 位数字，Redis 5 分钟有效、60 秒发送频率限制、一次性消费（先消费后校验）。

## 六、启动与运行

```bash
# 1. 后台管理后端（先启动 Redis / MySQL）
cd jsj-admin
mvn spring-boot:run                 # :8080，Swagger http://localhost:8080/swagger-ui.html

# 2. 后台管理前端
cd jsj-admin-ui
npm install
npm run dev                         # :80，/dev-api 代理到 :8080

# 3. 消费者端后端（开发环境验证码日志模式）
cd jsj-mini
mvn spring-boot:run -Dspring-boot.run.profiles=dev   # HTTP :8881，WS :9001/ws

# 4. 消费者移动端（H5 示例）
cd jsj-uni-app
npm install
npm run dev:h5                      # 或 dev:mp-weixin / dev:app

# 5. 代码生成器（可选）
cd generator
mvn javafx:run
```

> 注意：`jsj-mini` 默认端口为 **8881**；`jsj-uni-app` 的 `config/index.js` 中 `resourceUrl` 需指向可访问的 jsj-admin 静态资源地址（默认 8080）。

## 七、项目文档与验收

- [README.md](README.md)：本文件（模块架构、环境配置、SQL 执行顺序、账号、模拟支付/退款/验证码说明）。
- [doc/project-index.md](doc/project-index.md)：脚手架历史架构索引（部分端口/库名描述为早期版本，以本 README 为准）。
- [doc/acceptance-checklist.md](doc/acceptance-checklist.md)：三端联动人工验收清单（含操作步骤、预期结果与待验收状态）。
- [sql/testdata/README.md](sql/testdata/README.md)：完整业务表测试数据、测试账号与测试图片说明。
- [多多买菜_功能开发清单.csv](多多买菜_功能开发清单.csv)：43 项已完成功能与 F01 整体验收状态及交付记录。

## 八、已知限制

- 支付、退款均为模拟流程，不对接真实支付/退款渠道与真实短信服务。
- 微信登录能力保留（`/api/auth/wx-login`），需配置真实 `WX_APP_ID` / `WX_APP_SECRET` 后才能使用；当前未开发第三方账号绑定、手机号换绑、账号注销、密码登录。
- 售后仅支持整单全额退款，不支持部分商品/部分金额退款、退货物流与真实第三方退款；评价不支持追评、回复、图片、点赞。
- 本次收尾未执行编译、启动、接口/浏览器/自动化运行测试，F01 需按人工验收清单完成验证后方可标记完成。
