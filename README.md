# 县动物产地检疫出证系统

面向县动物卫生监督所的产地检疫申报、现场检疫、电子出证与落地监管系统。
技术栈：**Spring Boot 3 + MyBatis-Plus + H2/MySQL + JWT**（后端）、**Vue 3 + Vite + Element Plus + Pinia**（前端）。

## 一、业务流程

```
养殖户申报出栏 → 官方兽医受理 → 现场检疫登记
        │                          │
        │                     合格 ↓ 不合格 → 流程关闭(无害化处理)
        │                   种用/乳用 → 实验室检测报告
        │                          ↓
        │              规则引擎预检(可提前阻断)
        │                          ↓
        │              正式出证(规则全量把关)
        │            省内→动物B证 / 跨省→动物A证
        │                          ↓
        └────────────── 落地报告(时限内) → 跨省自动隔离观察 → 期满确认
                                   ↓
                    中途换车/分批可拆分证明；异常可作废
```

## 二、难点规则的落地方式（按《动物检疫管理办法》简化）

规则全部独立成类、实现统一接口 `QuarantineRule`，由 `RuleEngineService` 自动收集执行，
**新增规则只需加一个实现类，无需改动引擎与业务代码**。规则在「申报预检」和「正式出证」两处各跑一遍。

| 规则 | 编码 | 阻断/提示 | 实现要点 |
|------|------|-----------|----------|
| 疫区封锁限制 | R1 | 疫区阻断、受威胁区可配置 | 按产地县查 `epidemic_area`，疫区在封锁期内禁止调出，提示预计解除时间；受威胁区由参数 `threatened.area.blocked` 决定阻断或警示 |
| 跨省目的地准入 | R2 | 禁入阻断、限制提示 | 按目的省/市+动物种类匹配 `acceptance_policy`，省+市+种类优先于省级通用条款；查无政策给人工核实提示 |
| 种用乳用检测 | R3 | 阻断 | 种用/乳用必须存在结论合格的实验室检测报告，全部不合格或无报告即阻断 |
| 检疫合格前置 | R4 | 阻断 | 必须先登记现场检疫且结论合格，不合格或未检疫不能出证 |
| 运输距离有效期 | R5 | 提示 | `有效天数=ceil(距离/每日里程)`，再夹在 `[min,max]` 区间 |

其余规则化处理：

- **证明有效期按运输距离计算**：`CertValidityService`，参数 `validity.km.per.day / min / max`，默认每日 500 公里、1~7 天。
- **落地报告时限**：出证时即算好截止时间（默认 24 小时，参数 `arrival.report.hours`），报告时判定是否逾期；定时任务 + 待办接口暴露逾期未报告清单。
- **隔离观察**：跨省调运动物落地报告后自动建隔离计划，种用默认 30 天、其他 7 天（参数可配），期满兽医确认结果。
- **中途换车/分批拆分**：`CertService.split` 强制各小证数量之和等于原证数量（不允许体外循环），小证重新编号并按剩余距离核定有效期，原证置「已拆分」不可再拆。
- **A/B 证判定**：以产地县代码前两位与目的省代码比对，跨省出动物 A 证、省内出动物 B 证。

## 三、目录结构

```
.
├── backend/          # Spring Boot 后端
│   ├── src/main/java/com/aqcs
│   │   ├── rule/     # 规则引擎：接口 + 5 条规则 + 引擎
│   │   ├── service/  # 业务服务（出证、落地、有效期、参数等）
│   │   ├── controller/ / dto/ / entity/ / mapper/ / enums/ / security/
│   │   └── config/   # 安全、CORS、定时任务、种子数据
│   └── src/main/resources/schema.sql   # 12 张表 DDL，H2/MySQL 兼容
└── frontend/         # Vue 3 前端（13 个页面）
    └── src/views/    # 申报、详情、证明、落地、隔离、基础数据、规则中心
```

## 四、快速启动

### 后端（需 JDK 17+、Maven 3.8+）

```bash
cd backend
mvn spring-boot:run                      # 默认 H2 文件库，零外部依赖
# 生产用 MySQL：
# mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

启动后监听 `http://localhost:8080`（端口被占用可加 `--server.port=8088`），
自动建表并写入种子数据。生产环境务必用环境变量 `AQCS_JWT_SECRET` 覆盖默认密钥。

### 前端（需 Node 18+）

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 ，/api 已代理到 8080
npm run build      # 产物在 dist/，可交由 Nginx 托管
```

### 演示账号

| 角色 | 账号 | 密码 | 权限 |
|------|------|------|------|
| 系统管理员 | admin | admin123 | 全部，含基础数据与规则参数维护 |
| 官方兽医 | vet | vet123 | 受理、检疫、出证、隔离确认 |
| 养殖户 | farmer | farmer123 | 申报、落地报告 |

种子数据已含演示疫区（340122 封锁中、340123 受威胁区）和准入政策（32 江苏允许、33 浙江生猪禁入），可直接验证阻断规则。

## 五、主要 API（均在 `/api` 前缀下，除登录外需 Bearer Token）

- 认证：`POST /auth/login`、`GET /auth/me`
- 申报：`POST /applications`、`GET /applications`、`POST /applications/{id}/accept|reject|quarantine`、
  `POST/GET /applications/{id}/test-reports`、`GET /applications/{id}/precheck`
- 出证：`POST /certs/issue`、`POST /certs/split`、`POST /certs/{id}/revoke`、`GET /certs`
- 落地：`POST /arrivals`、`GET /arrivals`、`GET /arrivals/overdue`、
  `GET /arrivals/isolations`、`POST /arrivals/isolations/{id}/finish`
- 基础数据：`/basic/farmers|vets|areas|policies`
- 规则中心：`GET /rules`、`GET/POST /rules/configs`

统一响应包装 `{ code, message, data }`，`code=0` 成功；业务规则阻断返回非 0 码并附中文原因。

## 六、验证情况

- 后端 `mvn test`：10 个单元测试通过（有效期边界、种用检测规则）。
- 端到端冒烟：27 项断言全部通过，覆盖疫区/目的地/检测阻断、A/B 证、有效期、落地时限、
  隔离计划、拆分守恒、作废、参数热更新、JWT 鉴权。

## 七、生产化待办（当前为可运行骨架，上线前需补）

1. 证明编号接入省级电子出证平台统一号段（当前为本地规则生成）。
2. 行政区划改为标准 GB/T 2260 字典表，目的地准入对接省际调运备案系统。
3. 细化检测项目字典（按动物种类×用途维护必检项清单）并补报告附件上传。
4. 增加操作审计日志、数据权限（乡镇/片区隔离）、证明 PDF/电子签章。
5. MySQL 库表加索引与外键约束，H2 仅用于演示与测试。
