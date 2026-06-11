/**
 * 前端主逻辑（无框架、无第三方库）。
 *
 * <p>依赖说明（均为浏览器原生能力）：
 * <ul>
 *   <li>Fetch API：调用后端 REST API（JSON / multipart/form-data）。</li>
 *   <li>FormData：上传图片到 /entry/image。</li>
 *   <li>FileReader：本地预览上传图片。</li>
 *   <li>DOM API：页面切换、表格渲染、事件绑定。</li>
 * </ul>
 *
 * <p>后端接口约定：
 * <ul>
 *   <li>POST {API_BASE}/entry：手动/自动车牌入场登记</li>
 *   <li>POST {API_BASE}/entry/image：图片 OCR 入场登记</li>
 *   <li>GET  {API_BASE}/records：获取记录列表</li>
 * </ul>
 */

/**
 * API 根路径：由 config.js 提供 BASE_URL，可切换为同域或指定端口。
 */
const API_BASE = `${API_CONFIG.BASE_URL}/api/vehicle`;

/**
 * 当前选中的图片文件（用于“图片识别”入场）。
 * <p>来源：文件选择框 change 或拖拽 drop。</p>
 * @type {File|null}
 */
let selectedImage = null;

/**
 * 后端返回的全部记录缓存（用于搜索过滤/统计）。
 * @type {Array<Object>}
 */
let allRecords = [];

/**
 * 将后端返回的二维码文件路径（文件系统路径）转换为可访问的 URL。
 *
 * <p>后端返回的 qrCodePath 可能包含 Windows 路径分隔符 "\"，这里统一替换为 "/"，
 * 并取最后一段文件名，然后约定从 {BASE_URL}/qrcodes/{fileName} 访问。</p>
 *
 * @param {string} qrCodePath 后端返回的二维码文件路径
 * @returns {string} 二维码图片 URL（无法构造时返回空串）
 */
function buildQRCodeUrl(qrCodePath) {
    if (!qrCodePath) return '';
    const normalizedPath = qrCodePath.replace(/\\/g, '/');
    const fileName = normalizedPath.split('/').pop();
    return `${API_CONFIG.BASE_URL}/qrcodes/${encodeURIComponent(fileName)}`;
}

/**
 * 在新窗口打开二维码图片。
 *
 * @param {string} qrCodePath 后端返回的二维码文件路径
 */
function openQRCode(qrCodePath) {
    const qrCodeUrl = buildQRCodeUrl(qrCodePath);
    if (qrCodeUrl) {
        window.open(qrCodeUrl, '_blank', 'noopener');
    }
}

/**
 * 页面切换（单页应用的“多页”实现方式）。
 *
 * <p>实现原理：
 * <ul>
 *   <li>侧边栏每个菜单项是 .nav-link，点击后调用 showPage('dashboard'/'records'/...)</li>
 *   <li>每个页面容器是 .page-content，通过添加/移除 .active 控制显示隐藏</li>
 * </ul>
 *
 * @param {string} pageId 目标页面容器的 id（例如 dashboard / records / statistics / settings）
 */
function showPage(pageId) {
    document.querySelectorAll('.nav-link').forEach(link => link.classList.remove('active'));
    document.querySelectorAll('.page-content').forEach(content => content.classList.remove('active'));
    document.querySelector(`.nav-link[onclick="showPage('${pageId}')"]`).classList.add('active');
    document.getElementById(pageId).classList.add('active');

    if (pageId === 'records') {
        loadRecordsTable();
    } else if (pageId === 'statistics') {
        updateStatistics();
    } else if (pageId === 'dashboard') {
        loadRecords();
        updateStats();
    }
}

/**
 * “车辆入场登记”卡片内部的 tab 切换（手动输入 vs 图片识别）。
 *
 * @param {string} tabName tab 容器 id（manual 或 image）
 */
function showTab(tabName) {
    document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));
    document.querySelector(`.tab-btn[onclick="showTab('${tabName}')"]`).classList.add('active');
    document.getElementById(tabName).classList.add('active');
}

/**
 * 文件选择框 change：缓存 File 对象，并用 FileReader 预览到 <img id="preview">。
 */
document.getElementById('imageFile')?.addEventListener('change', function(e) {
    const file = e.target.files[0];
    if (file) {
        selectedImage = file;
        const reader = new FileReader();
        reader.onload = function(event) {
            const preview = document.getElementById('preview');
            if (preview) {
                preview.src = event.target.result;
                preview.style.display = 'block';
            }
        };
        // readAsDataURL：将文件转为 base64 data url，便于直接设置到 img.src。
        reader.readAsDataURL(file);
    }
});

const uploadArea = document.getElementById('uploadArea');
if (uploadArea) {
    /**
     * 拖拽上传：dragover 必须 preventDefault，否则 drop 不会触发。
     */
    uploadArea.addEventListener('dragover', function(e) {
        e.preventDefault();
        uploadArea.classList.add('dragover');
    });

    uploadArea.addEventListener('dragleave', function() {
        uploadArea.classList.remove('dragover');
    });

    /**
     * drop：从 DataTransfer 中取第一张图片，并复用 FileReader 预览逻辑。
     */
    uploadArea.addEventListener('drop', function(e) {
        e.preventDefault();
        uploadArea.classList.remove('dragover');
        const file = e.dataTransfer.files[0];
        if (file && file.type.startsWith('image/')) {
            selectedImage = file;
            const reader = new FileReader();
            reader.onload = function(event) {
                const preview = document.getElementById('preview');
                if (preview) {
                    preview.src = event.target.result;
                    preview.style.display = 'block';
                }
            };
            reader.readAsDataURL(file);
        }
    });
}

/**
 * 清除当前选中的图片与预览区域（同时清空 input[type=file] 的值）。
 */
function clearImage() {
    selectedImage = null;
    const imageFile = document.getElementById('imageFile');
    if (imageFile) imageFile.value = '';
    const preview = document.getElementById('preview');
    if (preview) {
        preview.src = '';
        preview.style.display = 'none';
    }
}

/**
 * 手动入场登记：
 * <ol>
 *   <li>读取输入框 plateNumber/email</li>
 *   <li>POST /entry（JSON）</li>
 *   <li>根据 Result.code 渲染成功/失败提示，并刷新“最近记录/统计卡片”</li>
 * </ol>
 *
 * @returns {Promise<void>}
 */
async function submitEntry() {
    const plateNumber = document.getElementById('plateNumber')?.value || '';
    const email = document.getElementById('email1')?.value || '';
    const resultBox = document.getElementById('resultBox');
    const btn = event.target;

    resultBox.style.display = 'none';
    btn.disabled = true;
    btn.innerHTML = '处理中...';

    try {
        // 发送 JSON：Content-Type=application/json，body 为字符串化的请求对象。
        const response = await fetch(`${API_BASE}/entry`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ plateNumber, email })
        });

        // 后端统一返回 Result<T>：{ code, message, data }。
        const data = await response.json();

        if (data.code === '200') {
            resultBox.className = 'result-box success';
            resultBox.innerHTML = `
                <strong>✓ 登记成功</strong><br>
                车牌号：${data.data.plateNumber}<br>
                入场时间：${new Date(data.data.entryTime).toLocaleString('zh-CN')}
            `;
            document.getElementById('plateNumber').value = '';
            document.getElementById('email1').value = '';
            loadRecords();
            updateStats();
        } else {
            resultBox.className = 'result-box error';
            resultBox.innerHTML = `<strong>✗ 登记失败</strong><br>${data.message || '未知错误'}`;
        }
    } catch (error) {
        resultBox.className = 'result-box error';
        resultBox.innerHTML = `<strong>✗ 网络错误</strong><br>${error.message}`;
    }

    resultBox.style.display = 'block';
    btn.disabled = false;
    btn.innerHTML = '登记入场';
}

/**
 * 图片识别入场登记：
 * <ol>
 *   <li>确保 selectedImage 已存在</li>
 *   <li>构造 FormData（image + email）</li>
 *   <li>POST /entry/image（multipart/form-data）</li>
 *   <li>根据 Result.code 渲染提示，并刷新“最近记录/统计卡片”</li>
 * </ol>
 *
 * @returns {Promise<void>}
 */
async function submitImageEntry() {
    const email = document.getElementById('email2')?.value || '';
    const resultBox = document.getElementById('resultBox');
    const btn = event.target;

    if (!selectedImage) {
        resultBox.className = 'result-box error';
        resultBox.innerHTML = '<strong>✗ 请先选择图片</strong>';
        resultBox.style.display = 'block';
        return;
    }

    resultBox.style.display = 'none';
    btn.disabled = true;
    btn.innerHTML = '识别中...';

    try {
        // FormData 会自动设置 multipart/form-data 边界，无需手动指定 Content-Type。
        const formData = new FormData();
        formData.append('image', selectedImage);
        if (email) formData.append('email', email);

        const response = await fetch(`${API_BASE}/entry/image`, {
            method: 'POST',
            body: formData
        });

        const data = await response.json();

        if (data.code === '200') {
            resultBox.className = 'result-box success';
            resultBox.innerHTML = `
                <strong>✓ 识别成功</strong><br>
                车牌号：${data.data.plateNumber}<br>
                入场时间：${new Date(data.data.entryTime).toLocaleString('zh-CN')}
            `;
            document.getElementById('email2').value = '';
            clearImage();
            loadRecords();
            updateStats();
        } else {
            resultBox.className = 'result-box error';
            resultBox.innerHTML = `<strong>✗ 识别失败</strong><br>${data.message || '无法识别车牌，请尝试手动输入'}`;
        }
    } catch (error) {
        resultBox.className = 'result-box error';
        resultBox.innerHTML = `<strong>✗ 网络错误</strong><br>${error.message}`;
    }

    resultBox.style.display = 'block';
    btn.disabled = false;
    btn.innerHTML = '识别并登记';
}

/**
 * 加载“仪表盘”右侧最近记录列表（取前 10 条）。
 *
 * <p>同时会刷新 allRecords 缓存，供搜索/统计使用。</p>
 *
 * @returns {Promise<void>}
 */
async function loadRecords() {
    const recordsList = document.getElementById('recordsList');
    if (!recordsList) return;

    try {
        const response = await fetch(`${API_BASE}/records`);
        const data = await response.json();

        if (data.code === '200') {
            // 缓存全量记录，后续 searchRecords/updateStats/updateStatistics 都依赖它。
            allRecords = data.data;
            if (data.data.length > 0) {
                recordsList.innerHTML = data.data.slice(0, 10).map(record => `
                    <div class="record-item">
                        <div class="record-info">
                            <div class="record-plate">${record.plateNumber}</div>
                            <div class="record-time">${new Date(record.entryTime).toLocaleString('zh-CN')}</div>
                        </div>
                        <span class="record-status active">${record.status}</span>
                    </div>
                `).join('');
            } else {
                recordsList.innerHTML = `
                    <div class="empty-state">
                        <div class="empty-icon">📭</div>
                        <div class="empty-text">暂无入场记录</div>
                    </div>
                `;
            }
        } else {
            recordsList.innerHTML = `<div class="empty-state"><div class="empty-text">加载失败：${data.message}</div></div>`;
        }
    } catch (error) {
        recordsList.innerHTML = `<div class="empty-state"><div class="empty-text">加载失败：${error.message}</div></div>`;
    }
}

/**
 * 加载“入场记录”页面的表格数据。
 *
 * <p>实现方式：请求 /records 后直接拼接 <tr> HTML 字符串写入 tbody。</p>
 *
 * @returns {Promise<void>}
 */
async function loadRecordsTable() {
    const tbody = document.getElementById('recordsTableBody');
    if (!tbody) return;

    try {
        const response = await fetch(`${API_BASE}/records`);
        const data = await response.json();

        if (data.code === '200') {
            allRecords = data.data;
            if (data.data.length > 0) {
                tbody.innerHTML = data.data.map(record => `
                    <tr>
                        <td>${record.plateNumber}</td>
                        <td>${new Date(record.entryTime).toLocaleString('zh-CN')}</td>
                        <td><span class="record-status active">${record.status}</span></td>
                        <td>
                            ${record.qrCodePath ? `<button class="btn btn-outline" onclick="openQRCode('${record.qrCodePath.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}')" style="padding: 6px 12px; font-size: 12px;">查看</button>` : '-'}
                        </td>
                    </tr>
                `).join('');
            } else {
                tbody.innerHTML = `<tr><td colspan="4" style="text-align: center; padding: 40px;"><div class="empty-icon">📭</div><div class="empty-text">暂无入场记录</div></td></tr>`;
            }
        } else {
            tbody.innerHTML = `<tr><td colspan="4" style="text-align: center;">加载失败：${data.message}</td></tr>`;
        }
    } catch (error) {
        tbody.innerHTML = `<tr><td colspan="4" style="text-align: center;">加载失败：${error.message}</td></tr>`;
    }
}

/**
 * 搜索车牌号（同时作用于：
 * <ul>
 *   <li>仪表盘：最近记录列表</li>
 *   <li>入场记录：表格列表</li>
 * </ul>
 *
 * <p>搜索数据源为 allRecords（由 loadRecords/loadRecordsTable/updateStats 刷新）。</p>
 *
 * @param {string} keyword 用户输入的关键字
 */
function searchRecords(keyword) {
    const recordsList = document.getElementById('recordsList');
    const tbody = document.getElementById('recordsTableBody');

    if (!keyword.trim()) {
        loadRecords();
        loadRecordsTable();
        return;
    }

    const filtered = allRecords.filter(r => 
        r.plateNumber.toLowerCase().includes(keyword.toLowerCase())
    );

    if (recordsList) {
        if (filtered.length > 0) {
            recordsList.innerHTML = filtered.map(record => `
                <div class="record-item">
                    <div class="record-info">
                        <div class="record-plate">${record.plateNumber}</div>
                        <div class="record-time">${new Date(record.entryTime).toLocaleString('zh-CN')}</div>
                    </div>
                    <span class="record-status active">${record.status}</span>
                </div>
            `).join('');
        } else {
            recordsList.innerHTML = `<div class="empty-state"><div class="empty-text">未找到匹配的记录</div></div>`;
        }
    }

    if (tbody) {
        if (filtered.length > 0) {
            tbody.innerHTML = filtered.map(record => `
                <tr>
                    <td>${record.plateNumber}</td>
                    <td>${new Date(record.entryTime).toLocaleString('zh-CN')}</td>
                    <td><span class="record-status active">${record.status}</span></td>
                    <td>
                        ${record.qrCodePath ? `<button class="btn btn-outline" onclick="openQRCode('${record.qrCodePath.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}')" style="padding: 6px 12px; font-size: 12px;">查看</button>` : '-'}
                    </td>
                </tr>
            `).join('');
        } else {
            tbody.innerHTML = `<tr><td colspan="4" style="text-align: center;">未找到匹配的记录</td></tr>`;
        }
    }
}

/**
 * 更新仪表盘顶部四个统计卡片（今日/本周/本月/成功率）。
 *
 * <p>当前实现：直接复用 /records 结果做简单统计；成功率为演示值。</p>
 *
 * @returns {Promise<void>}
 */
async function updateStats() {
    try {
        const response = await fetch(`${API_BASE}/records`);
        const data = await response.json();

        if (data.code === '200') {
            const records = data.data;
            const today = new Date();
            const todayRecords = records.filter(r => {
                const entryDate = new Date(r.entryTime);
                return entryDate.toDateString() === today.toDateString();
            });
            
            const todayCountEl = document.getElementById('todayCount');
            const weekCountEl = document.getElementById('weekCount');
            const monthCountEl = document.getElementById('monthCount');
            const successRateEl = document.getElementById('successRate');

            if (todayCountEl) todayCountEl.textContent = todayRecords.length;
            if (weekCountEl) weekCountEl.textContent = records.length;
            if (monthCountEl) monthCountEl.textContent = records.length;
            if (successRateEl) successRateEl.textContent = '98%';
        }
    } catch (error) {
        console.error('更新统计失败:', error);
    }
}

/**
 * 更新“统计分析”页面的汇总数字并渲染近 7 天柱状图。
 *
 * @returns {Promise<void>}
 */
async function updateStatistics() {
    try {
        const response = await fetch(`${API_BASE}/records`);
        const data = await response.json();

        if (data.code === '200') {
            const records = data.data;
            const today = new Date();
            
            const todayRecords = records.filter(r => {
                const entryDate = new Date(r.entryTime);
                return entryDate.toDateString() === today.toDateString();
            });

            const totalCountEl = document.getElementById('totalCount');
            const todayCount2El = document.getElementById('todayCount2');
            const weekCount2El = document.getElementById('weekCount2');
            const activeCountEl = document.getElementById('activeCount');

            if (totalCountEl) totalCountEl.textContent = records.length;
            if (todayCount2El) todayCount2El.textContent = todayRecords.length;
            if (weekCount2El) weekCount2El.textContent = records.length;
            if (activeCountEl) activeCountEl.textContent = records.length;

            renderChart(records);
        }
    } catch (error) {
        console.error('更新统计页面失败:', error);
    }
}

/**
 * 渲染近 7 天入场数量柱状图（纯 DOM 字符串渲染，无第三方图表库）。
 *
 * <p>步骤：
 * <ol>
 *   <li>生成过去 7 天日期数组（含 count）</li>
 *   <li>找到最大值，用于按比例计算每根柱子的高度</li>
 *   <li>拼接 HTML 写入容器</li>
 * </ol>
 *
 * @param {Array<Object>} records 后端返回的入场记录列表
 */
function renderChart(records) {
    const chartContainer = document.getElementById('dailyChart');
    if (!chartContainer) return;

    const last7Days = [];
    for (let i = 6; i >= 0; i--) {
        const date = new Date();
        date.setDate(date.getDate() - i);
        last7Days.push({
            date: `${date.getMonth() + 1}/${date.getDate()}`,
            count: records.filter(r => {
                const entryDate = new Date(r.entryTime);
                return entryDate.toDateString() === date.toDateString();
            }).length
        });
    }

    const maxCount = Math.max(...last7Days.map(d => d.count), 1);

    chartContainer.innerHTML = last7Days.map(day => {
        const height = maxCount > 0 ? (day.count / maxCount) * 200 : 10;
        return `
            <div class="bar-item">
                <div class="bar-value">${day.count}</div>
                <div class="bar" style="height: ${height}px;"></div>
                <div class="bar-label">${day.date}</div>
            </div>
        `;
    }).join('');
}

/**
 * 页面加载完成：初始化最近记录与统计卡片。
 */
window.onload = function() {
    loadRecords();
    updateStats();
};
