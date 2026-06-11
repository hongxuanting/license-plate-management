/**
 * 前端运行配置（独立前端版本）。
 *
 * <p>用途：统一管理后端访问地址与超时配置，供 app.js 拼装 API URL。</p>
 *
 * <p>对接方式：
 * <ul>
 *   <li>BASE_URL：后端服务根地址（需与 application.yml 中 server.port 对齐）。</li>
 *   <li>TIMEOUT：预留字段，若后续封装 fetch 可用于超时控制。</li>
 * </ul>
 */
const API_CONFIG = {
    BASE_URL: 'http://localhost:8081',
    TIMEOUT: 10000
};
