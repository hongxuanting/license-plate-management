# 车辆管理助手

综合项目实践项目，集成车牌识别、记录保存、二维码生成、邮件通知和独立 Web 前端。

## 项目要求对应关系

- 多模块整合：后端统一编排车牌识别、记录保存、二维码生成、邮件通知。
- 前后端分离：后端是当前 Spring Boot 项目，前端是 `frontend/` 下的独立静态 Web 项目。
- 记录保存：当前使用 Spring Data JPA + H2 内存数据库。
- 二维码生成：使用 ZXing 生成 PNG 二维码到 `data/qrcodes`。
- 通知方式：使用 Spring Mail 发送邮件通知，短信不启用。
- 离线约束：不新建 Maven 项目，不新增依赖，不要求联网构建。

## 项目结构

```text
javazonghe/
├── src/main/java/org/example/          # 后端源码
├── src/main/resources/application.yml  # 后端配置
├── frontend/                           # 独立 Web 前端
├── data/qrcodes/                       # 二维码输出目录
├── docs/superpowers/                   # 设计和实现计划文档
└── pom.xml                             # 已存在的 Maven 配置，不新建 Maven 项目
```

## 后端模块

- `VehicleController`：提供车辆登记、图片识别登记、记录查询接口。
- `VehicleServiceImpl`：编排识别、二维码、保存、邮件通知。
- `PlateRecognitionServiceImpl`：调用百度 OCR；失败时生成模拟车牌，保证演示流程可继续。
- `RecordStorageServiceImpl`：通过 JPA 保存和查询 `VehicleRecord`。
- `QRCodeServiceImpl`：生成包含车牌号、入场时间、记录 ID 的二维码。
- `EmailServiceImpl`：发送车辆入场通知邮件并附加二维码。

## 前端模块

前端位于 `frontend/`：

- `frontend/index.html`：页面入口。
- `frontend/js/config.js`：配置后端地址，默认 `http://localhost:8081`。
- `frontend/js/app.js`：调用后端 API，完成登记、图片上传、记录列表和统计展示。

前端不依赖 npm，不需要构建，作为静态页面运行。

## API

后端基础路径：`http://localhost:8081/api/vehicle`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/entry` | 手动登记车辆入场 |
| POST | `/entry/image` | 上传图片识别车牌并登记 |
| GET | `/records` | 查询全部入场记录 |
| GET | `/recognize/local` | 调试用本地图片路径识别 |

## 运行方式

后端使用已有 Spring Boot 项目运行。由于课程要求不新建 Maven 项目且避免联网，后续不要新增依赖；如果本机已有依赖缓存，可以使用离线方式运行。

前端直接打开：

```text
frontend/index.html
```

如果浏览器对本地文件请求有限制，也可以用任意本地静态服务器打开 `frontend/`，不需要 npm。

## 配置说明

关键配置在 `src/main/resources/application.yml`：

- `server.port: 8081`
- `spring.datasource.url: jdbc:h2:mem:vehicledb`
- `app.qrcode.output-dir: data/qrcodes`
- `spring.mail.*`：邮件发送配置
- `app.ocr.baidu.*`：百度 OCR 配置

当前 H2 是内存数据库，后端重启后记录会清空。`data/records.json` 是旧版 JSON 存储遗留文件，当前主流程不读取。

## 业务流程

手动登记：

1. 前端提交车牌号和邮箱。
2. 后端创建车辆记录。
3. 生成二维码。
4. 保存到 H2。
5. 邮箱非空时发送邮件通知。

图片识别登记：

1. 前端上传车辆图片和邮箱。
2. 后端校验图片并调用 OCR。
3. OCR 失败时生成模拟车牌，保证演示不中断。
4. 生成二维码、保存记录、可选发送邮件。

## 注意事项

- 不要新建 Maven 项目。
- 不要新增 Maven 依赖。
- 不要依赖联网字体、npm 包或外部前端资源。
- 如需真实邮件通知，必须将 `spring.mail.username` 和 `spring.mail.password` 改为可用 SMTP 配置。
- 如需真实 OCR，必须配置有效的百度 OCR key。
