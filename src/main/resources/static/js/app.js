/**
 * 前端主逻辑（部署在 Spring Boot static 目录下的版本）。
 *
 * <p>与 frontend/js/app.js 的区别：
 * <ul>
 *   <li>默认使用同域访问（config.js 中 BASE_URL 为空字符串），适合后端托管静态资源的部署方式。</li>
 *   <li>图片识别请求中启用了 credentials: 'include'（如未来接入登录态/cookie 可复用）。</li>
 * </ul>
 *
 * <p>依赖说明（均为浏览器原生能力，无第三方库）：
 * Fetch、FormData、FileReader、DOM API。</p>
 */

/**
 * API 根路径：由 config.js 提供 BASE_URL；在同域部署时 BASE_URL 为空字符串。
 */
const API_BASE = `${API_CONFIG.BASE_URL}/api/vehicle`;

/**
 * 当前选中的图片文件（用于“图片识别”入场）。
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
 * 页面切换（通过 .page-content 的 active 类控制显示隐藏）。
 *
 * @param {string} pageId 页面容器 id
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
 * “车辆入场登记”区域 tab 切换（手动输入 vs 图片识别）。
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
 * 手动入场登记：POST /entry（JSON）。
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
 * 图片识别入场登记：POST /entry/image（multipart/form-data）。
 *
 * <p>这里使用 credentials: 'include'：当后端未来引入 Cookie 登录态时可直接复用。</p>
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
            body: formData,
            credentials: 'include'
        });

        if (!response.ok) {
            throw new Error(`HTTP error! status: ${response.status}`);
        }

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
        console.error('图片识别请求失败:', error);
        resultBox.className = 'result-box error';
        resultBox.innerHTML = `<strong>✗ 请求失败</strong><br>${error.message || '网络连接失败，请检查服务器是否正常运行'}`;
    }

    resultBox.style.display = 'block';
    btn.disabled = false;
    btn.innerHTML = '识别并登记';
}

/**
 * 加载“仪表盘”右侧最近记录列表（取前 10 条），并刷新 allRecords 缓存。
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
 * 加载“入场记录”页面表格数据（直接拼接 <tr> 写入 tbody）。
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
 * 搜索车牌号（同时过滤仪表盘列表与记录表格）。
 *
 * @param {string} keyword 搜索关键字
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
 * 更新仪表盘统计卡片（今日/本周/本月/成功率）。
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
 * 更新统计页面的汇总数字并渲染近 7 天柱状图。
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
 * 渲染近 7 天入场数量柱状图（纯 DOM 渲染，无第三方图表库）。
 *
 * @param {Array<Object>} records 入场记录列表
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
