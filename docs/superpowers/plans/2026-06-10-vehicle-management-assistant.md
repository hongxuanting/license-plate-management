# Vehicle Management Assistant Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Finish the vehicle management assistant as an offline-friendly, separated backend/frontend course project without creating a new Maven project or adding dependencies.

**Architecture:** Keep the existing Spring Boot backend as the independent backend project and keep `frontend/` as the independent static web frontend. The frontend calls `http://localhost:8081/api/vehicle`; the backend keeps H2/JPA record storage, Baidu OCR integration with fallback, ZXing QR code generation, and email notification.

**Tech Stack:** Java 8, Spring Boot 2.7.18, Spring Data JPA, H2, ZXing, Spring Mail, Baidu OCR SDK, plain HTML/CSS/JavaScript.

---

## File Structure

- Modify: `frontend/index.html`
  - Remove external Google Fonts links so the frontend does not require network access.
  - Keep it as the independent static frontend entry.
- Modify: `frontend/js/config.js`
  - Keep backend URL at `http://localhost:8081`.
  - Add comments that explain how to change it if backend port changes.
- Modify: `README.md`
  - Rewrite the corrupted/obsolete README in UTF-8 Chinese.
  - Describe backend and frontend as separate projects.
  - Document H2/JPA storage, QR code generation, Baidu OCR fallback, and email notification.
  - Document offline constraints: no new Maven project, no added dependencies, no network build requirement.
- Inspect only: `src/main/resources/application.yml`
  - Confirm backend port, H2, QR code output, OCR, and mail config match README.
- Inspect only: `src/main/java/org/example/controller/VehicleController.java`
  - Confirm API paths match frontend and README.

## Task 1: Frontend Offline Independence

**Files:**
- Modify: `frontend/index.html`
- Modify: `frontend/js/config.js`

- [ ] **Step 1: Remove external font network references**

In `frontend/index.html`, remove these lines:

```html
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
```

Keep the CSS font stack. It already falls back to local system fonts:

```css
font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
```

- [ ] **Step 2: Make API config self-documenting**

Update `frontend/js/config.js` to this exact content:

```javascript
// Independent frontend API configuration.
// Keep this aligned with server.port in src/main/resources/application.yml.
const API_CONFIG = {
    BASE_URL: 'http://localhost:8081',
    TIMEOUT: 10000
};
```

- [ ] **Step 3: Verify frontend script references**

Run:

```powershell
Select-String -Path frontend\index.html -Pattern "https://fonts|js/config.js|js/app.js"
```

Expected:

- No `https://fonts` lines.
- One `js/config.js` line.
- One `js/app.js` line.

## Task 2: README Alignment

**Files:**
- Modify: `README.md`

- [ ] **Step 1: Replace README with accurate UTF-8 project documentation**

Write `README.md` with these sections:

```markdown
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
```

- [ ] **Step 2: Verify README mentions the required project requirements**

Run:

```powershell
Select-String -Path README.md -Pattern "前后端分离|H2|二维码|邮件|不新建 Maven|frontend|8081"
```

Expected: each topic appears at least once.

## Task 3: Static Consistency Verification

**Files:**
- Inspect: `src/main/resources/application.yml`
- Inspect: `src/main/java/org/example/controller/VehicleController.java`
- Inspect: `frontend/js/app.js`

- [ ] **Step 1: Confirm backend port and frontend base URL match**

Run:

```powershell
Select-String -Path src\main\resources\application.yml,frontend\js\config.js -Pattern "port: 8081|BASE_URL"
```

Expected:

- `application.yml` contains `port: 8081`.
- `frontend/js/config.js` contains `BASE_URL: 'http://localhost:8081'`.

- [ ] **Step 2: Confirm frontend API calls match controller mappings**

Run:

```powershell
Select-String -Path src\main\java\org\example\controller\VehicleController.java,frontend\js\app.js -Pattern "/api/vehicle|/entry|/entry/image|/records|/recognize/local"
```

Expected:

- Controller maps `/api/vehicle`, `/entry`, `/entry/image`, `/records`, and `/recognize/local`.
- Frontend calls `/entry`, `/entry/image`, and `/records`.

- [ ] **Step 3: Confirm no new Maven project was created**

Run:

```powershell
Get-ChildItem -Recurse -Filter pom.xml | Select-Object FullName
```

Expected:

- Only the existing root `pom.xml` is listed.

- [ ] **Step 4: Confirm no frontend package manager project was introduced**

Run:

```powershell
Get-ChildItem -Recurse -Include package.json,package-lock.json,pnpm-lock.yaml,yarn.lock | Select-Object FullName
```

Expected:

- No files are listed.

## Task 4: Final Review

**Files:**
- Inspect: `README.md`
- Inspect: `frontend/index.html`
- Inspect: `frontend/js/config.js`
- Inspect: `docs/superpowers/specs/2026-06-10-vehicle-management-assistant-design.md`

- [ ] **Step 1: Read the changed files**

Run:

```powershell
Get-Content -Encoding UTF8 README.md
Get-Content -Encoding UTF8 frontend\js\config.js
Select-String -Path frontend\index.html -Pattern "https://|js/config.js|js/app.js"
```

Expected:

- README is readable Chinese text.
- Config points to `http://localhost:8081`.
- Frontend HTML has no external `https://` dependency for fonts.

- [ ] **Step 2: Report verification limitations**

In the final response, state that Maven build was not run because the requirement is to avoid network-dependent Maven operations. Do not claim compile/test success unless an offline build is actually run successfully.
