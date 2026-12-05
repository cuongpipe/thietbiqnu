@echo off
chcp 65001 > nul
powershell -NoProfile -ExecutionPolicy Bypass -Command "$c = [System.IO.File]::ReadAllText('%~f0', [System.Text.Encoding]::UTF8); $idx = $c.IndexOf('###POWERSHELL_START###'); Invoke-Expression $c.Substring($idx + 22)"
pause
exit /b
###POWERSHELL_START###

if (Test-Path "pom.xml") {
    $root = "."
} elseif (Test-Path "thietbiqnu\pom.xml") {
    $root = "thietbiqnu"
} else {
    Write-Host "[LOI] Khong tim thay thu muc du an thietbiqnu!" -ForegroundColor Red
    exit 1
}

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$pkgPath = "src\main\java\vn\qnu\edu\thietbiqnu"

function Write-ProjectFile($relPath, $content) {
    $fullPath = Join-Path $root $relPath
    $dir = Split-Path $fullPath -Parent
    if (!(Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
    }
    [System.IO.File]::WriteAllText($fullPath, $content.TrimStart("`r", "`n"), $utf8NoBom)
    Write-Host "[OK] $relPath" -ForegroundColor Green
}

# Xóa file dashboard-shell.html cũ
$oldShell = Join-Path $root "src\main\resources\templates\dashboard-shell.html"
if (Test-Path $oldShell) { Remove-Item $oldShell -Force }

# 1. Design System CSS (2020-2021 Classic Clean Aesthetic)
Write-ProjectFile "src\main\resources\static\css\classic-ui.css" @'
:root {
    /* Surface & Backgrounds */
    --bg-page: #F9FAFB;
    --bg-surface: #FFFFFF;
    --bg-subtle: #F3F4F6;
    --bg-hover: #F9FAFB;

    /* Borders */
    --border-default: #E5E7EB;
    --border-strong: #D1D5DB;

    /* Typography Ink */
    --text-primary: #111827;
    --text-secondary: #374151;
    --text-muted: #6B7280;

    /* Single Primary Accent (Royal Blue) */
    --accent-primary: #2563EB;
    --accent-hover: #1D4ED8;
    --accent-subtle: #EFF6FF;
    --accent-border: #BFDBFE;

    /* Semantic Status Tokens (Muted & High-Contrast) */
    --status-green-bg: #ECFDF5;
    --status-green-text: #065F46;
    --status-green-border: #A7F3D0;

    --status-amber-bg: #FFFBEB;
    --status-amber-text: #92400E;
    --status-amber-border: #FDE68A;

    --status-red-bg: #FEF2F2;
    --status-red-text: #991B1B;
    --status-red-border: #FECACA;

    --status-slate-bg: #F3F4F6;
    --status-slate-text: #374151;
    --status-slate-border: #D1D5DB;

    /* Radii & Elevation */
    --radius-sm: 6px;
    --radius-md: 8px;
    --shadow-xs: 0 1px 2px rgba(16, 24, 40, 0.04);
    --shadow-sm: 0 1px 3px rgba(16, 24, 40, 0.06), 0 1px 2px rgba(16, 24, 40, 0.04);

    /* Font Stacks */
    --font-sans: 'Inter', -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    --font-mono: 'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

*, *::before, *::after {
    box-sizing: border-box;
}

html, body {
    margin: 0;
    padding: 0;
    background-color: var(--bg-page);
    color: var(--text-primary);
    font-family: var(--font-sans);
    font-size: 14px;
    line-height: 1.55;
    -webkit-font-smoothing: antialiased;
}

a {
    color: var(--accent-primary);
    text-decoration: none;
    transition: color 150ms ease;
}

a:hover {
    color: var(--accent-hover);
}

.mono {
    font-family: var(--font-mono);
    font-size: 12.5px;
}

/* Top Navigation Bar */
.topbar {
    background-color: var(--bg-surface);
    border-bottom: 1px solid var(--border-default);
    position: sticky;
    top: 0;
    z-index: 30;
}

.topbar-inner {
    max-width: 1220px;
    margin: 0 auto;
    padding: 0 24px;
    height: 56px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.brand {
    display: flex;
    align-items: center;
    gap: 10px;
    color: var(--text-primary);
    font-weight: 700;
    font-size: 16px;
    letter-spacing: -0.02em;
}

.brand-mark {
    width: 28px;
    height: 28px;
    border-radius: var(--radius-sm);
    background-color: var(--accent-primary);
    color: #FFFFFF;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.brand-sub {
    font-weight: 400;
    color: var(--text-muted);
    font-size: 13px;
    padding-left: 10px;
    border-left: 1px solid var(--border-default);
}

.topbar-actions {
    display: flex;
    align-items: center;
    gap: 12px;
}

.user-pill {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 4px 10px;
    background-color: var(--bg-subtle);
    border: 1px solid var(--border-default);
    border-radius: var(--radius-sm);
    font-size: 13px;
    color: var(--text-secondary);
}

.role-tag {
    font-size: 11px;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.04em;
    color: var(--accent-primary);
    background-color: var(--accent-subtle);
    border: 1px solid var(--accent-border);
    padding: 1px 6px;
    border-radius: 4px;
}

/* Sub-navigation Tabs */
.subnav {
    background-color: var(--bg-surface);
    border-bottom: 1px solid var(--border-default);
}

.subnav-inner {
    max-width: 1220px;
    margin: 0 auto;
    padding: 0 24px;
    display: flex;
    gap: 24px;
    overflow-x: auto;
}

.tab-link {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 12px 2px;
    font-size: 13.5px;
    font-weight: 500;
    color: var(--text-muted);
    border-bottom: 2px solid transparent;
    background: none;
    border-top: none;
    border-left: none;
    border-right: none;
    cursor: pointer;
    white-space: nowrap;
    transition: color 150ms ease, border-color 150ms ease;
}

.tab-link:hover {
    color: var(--text-primary);
}

.tab-link.active {
    color: var(--accent-primary);
    border-bottom-color: var(--accent-primary);
    font-weight: 600;
}

/* Main Container */
.page-container {
    max-width: 1220px;
    margin: 0 auto;
    padding: 28px 24px 64px;
}

.page-header {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-end;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 24px;
}

.page-title {
    margin: 0;
    font-size: 22px;
    font-weight: 700;
    letter-spacing: -0.02em;
    color: var(--text-primary);
}

.page-desc {
    margin: 4px 0 0;
    font-size: 14px;
    color: var(--text-muted);
}

/* Cards & Panels */
.panel {
    background-color: var(--bg-surface);
    border: 1px solid var(--border-default);
    border-radius: var(--radius-md);
    box-shadow: var(--shadow-xs);
}

.panel-header {
    padding: 16px 20px;
    border-bottom: 1px solid var(--border-default);
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
}

.panel-title {
    margin: 0;
    font-size: 15px;
    font-weight: 600;
    letter-spacing: -0.01em;
    color: var(--text-primary);
}

.panel-body {
    padding: 20px;
}

/* Metric Grid (2021 Linear/Stripe Stat Strip) */
.metric-grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 16px;
    margin-bottom: 24px;
}

.metric-card {
    background-color: var(--bg-surface);
    border: 1px solid var(--border-default);
    border-radius: var(--radius-md);
    padding: 16px 20px;
    box-shadow: var(--shadow-xs);
}

.metric-label {
    font-size: 12.5px;
    font-weight: 500;
    color: var(--text-muted);
    margin-bottom: 6px;
}

.metric-value {
    font-size: 24px;
    font-weight: 700;
    letter-spacing: -0.02em;
    color: var(--text-primary);
}

.metric-foot {
    margin-top: 4px;
    font-size: 12px;
    color: var(--text-muted);
}

/* Two-column Split Grid */
.grid-2 {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 20px;
}

.grid-sidebar {
    display: grid;
    grid-template-columns: 320px 1fr;
    gap: 24px;
    align-items: start;
}

.grid-3 {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 16px;
}

/* Forms & Inputs */
.form-group {
    margin-bottom: 16px;
}

.form-label {
    display: block;
    font-size: 13px;
    font-weight: 500;
    color: var(--text-secondary);
    margin-bottom: 6px;
}

.form-control, .form-select {
    width: 100%;
    height: 38px;
    padding: 0 12px;
    font-family: var(--font-sans);
    font-size: 14px;
    color: var(--text-primary);
    background-color: var(--bg-surface);
    border: 1px solid var(--border-strong);
    border-radius: var(--radius-sm);
    transition: border-color 150ms ease, box-shadow 150ms ease;
}

textarea.form-control {
    height: auto;
    padding: 10px 12px;
    resize: vertical;
}

.form-control:focus, .form-select:focus {
    outline: none;
    border-color: var(--accent-primary);
    box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.12);
}

.form-hint {
    margin-top: 5px;
    font-size: 12px;
    color: var(--text-muted);
}

/* Buttons */
.btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 7px;
    height: 36px;
    padding: 0 14px;
    font-family: var(--font-sans);
    font-size: 13.5px;
    font-weight: 500;
    border-radius: var(--radius-sm);
    border: 1px solid transparent;
    cursor: pointer;
    transition: background-color 150ms ease, border-color 150ms ease, color 150ms ease;
    white-space: nowrap;
}

.btn-sm {
    height: 30px;
    padding: 0 10px;
    font-size: 12.5px;
}

.btn-lg {
    height: 42px;
    padding: 0 18px;
    font-size: 14px;
}

.btn-full {
    width: 100%;
}

.btn-primary {
    background-color: var(--accent-primary);
    color: #FFFFFF;
    border-color: var(--accent-primary);
}

.btn-primary:hover {
    background-color: var(--accent-hover);
    border-color: var(--accent-hover);
    color: #FFFFFF;
}

.btn-secondary {
    background-color: var(--bg-surface);
    color: var(--text-secondary);
    border-color: var(--border-strong);
}

.btn-secondary:hover {
    background-color: var(--bg-subtle);
    color: var(--text-primary);
}

.btn-danger-outline {
    background-color: var(--bg-surface);
    color: var(--status-red-text);
    border-color: var(--status-red-border);
}

.btn-danger-outline:hover {
    background-color: var(--status-red-bg);
}

/* Tables */
.table-wrap {
    width: 100%;
    overflow-x: auto;
}

.data-table {
    width: 100%;
    border-collapse: collapse;
    text-align: left;
}

.data-table th {
    padding: 10px 16px;
    font-size: 12px;
    font-weight: 600;
    text-transform: uppercase;
    letter-spacing: 0.03em;
    color: var(--text-muted);
    background-color: var(--bg-subtle);
    border-bottom: 1px solid var(--border-default);
}

.data-table td {
    padding: 13px 16px;
    font-size: 13.5px;
    color: var(--text-secondary);
    border-bottom: 1px solid var(--border-default);
    vertical-align: middle;
}

.data-table tbody tr:last-child td {
    border-bottom: none;
}

.data-table tbody tr:hover {
    background-color: var(--bg-hover);
}

/* Status Badges */
.badge {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 2px 8px;
    font-size: 12px;
    font-weight: 500;
    border-radius: 4px;
    border: 1px solid transparent;
}

.badge-dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background-color: currentColor;
}

.badge-ready {
    background-color: var(--status-green-bg);
    color: var(--status-green-text);
    border-color: var(--status-green-border);
}

.badge-inuse, .badge-pending {
    background-color: var(--status-amber-bg);
    color: var(--status-amber-text);
    border-color: var(--status-amber-border);
}

.badge-danger {
    background-color: var(--status-red-bg);
    color: var(--status-red-text);
    border-color: var(--status-red-border);
}

.badge-neutral {
    background-color: var(--status-slate-bg);
    color: var(--status-slate-text);
    border-color: var(--status-slate-border);
}

/* Alerts / Callout Banners */
.banner {
    padding: 12px 14px;
    border-radius: var(--radius-sm);
    border: 1px solid var(--border-default);
    font-size: 13.5px;
    margin-bottom: 16px;
    display: flex;
    align-items: flex-start;
    gap: 10px;
}

.banner-error {
    background-color: var(--status-red-bg);
    border-color: var(--status-red-border);
    color: var(--status-red-text);
}

.banner-success {
    background-color: var(--status-green-bg);
    border-color: var(--status-green-border);
    color: var(--status-green-text);
}

.banner-warning {
    background-color: var(--status-amber-bg);
    border-color: var(--status-amber-border);
    color: var(--status-amber-text);
}

.banner-info {
    background-color: var(--accent-subtle);
    border-color: var(--accent-border);
    color: #1E40AF;
}

/* QR Frame & Scanner Box */
.qr-box {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 20px;
    background-color: var(--bg-subtle);
    border: 1px dashed var(--border-strong);
    border-radius: var(--radius-md);
    text-align: center;
}

.qr-canvas-wrap {
    background: #FFFFFF;
    padding: 12px;
    border: 1px solid var(--border-default);
    border-radius: var(--radius-sm);
    margin-bottom: 12px;
}

.scanner-viewport {
    background-color: #111827;
    color: #F9FAFB;
    border-radius: var(--radius-md);
    min-height: 220px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 24px;
    text-align: center;
    border: 1px solid var(--border-strong);
}

.step-indicator {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 16px;
}

.step-chip {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 6px 12px;
    border-radius: var(--radius-sm);
    border: 1px solid var(--border-default);
    background-color: var(--bg-surface);
    font-size: 13px;
    font-weight: 500;
    color: var(--text-muted);
}

.step-chip.active {
    border-color: var(--accent-primary);
    background-color: var(--accent-subtle);
    color: var(--accent-primary);
    font-weight: 600;
}

/* Toolbar Filter Bar */
.toolbar {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 10px;
}

.toolbar .form-control,
.toolbar .form-select {
    width: auto;
    min-width: 180px;
    height: 34px;
    font-size: 13px;
}

/* Modal */
.modal-backdrop {
    display: none;
    position: fixed;
    inset: 0;
    background-color: rgba(17, 24, 39, 0.45);
    z-index: 50;
    align-items: center;
    justify-content: center;
    padding: 16px;
}

.modal-backdrop.open {
    display: flex;
}

.modal-dialog {
    background-color: var(--bg-surface);
    border: 1px solid var(--border-default);
    border-radius: var(--radius-md);
    box-shadow: var(--shadow-sm);
    width: 100%;
    max-width: 480px;
    overflow: hidden;
}

/* Tab Panels */
.tab-pane {
    display: none;
}

.tab-pane.active {
    display: block;
}

/* Auth Centered Layout */
.auth-page {
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
    padding: 24px;
}

.auth-card {
    width: 100%;
    max-width: 400px;
    background-color: var(--bg-surface);
    border: 1px solid var(--border-default);
    border-radius: var(--radius-md);
    box-shadow: var(--shadow-sm);
    padding: 32px;
}

.auth-footer {
    margin-top: 20px;
    font-size: 12.5px;
    color: var(--text-muted);
    text-align: center;
}

/* Footer */
.site-footer {
    border-top: 1px solid var(--border-default);
    background-color: var(--bg-surface);
    padding: 16px 24px;
    font-size: 12.5px;
    color: var(--text-muted);
}

.site-footer-inner {
    max-width: 1220px;
    margin: 0 auto;
    display: flex;
    justify-content: space-between;
    flex-wrap: wrap;
    gap: 8px;
}

/* Responsive */
@media (max-width: 900px) {
    .metric-grid { grid-template-columns: repeat(2, 1fr); }
    .grid-sidebar, .grid-2, .grid-3 { grid-template-columns: 1fr; }
}

@media (max-width: 560px) {
    .metric-grid { grid-template-columns: 1fr; }
    .brand-sub { display: none; }
    .topbar-inner, .page-container { padding-left: 16px; padding-right: 16px; }
}
'@

# 2. Lightweight Vanilla JS Helper
Write-ProjectFile "src\main\resources\static\js\classic-ui.js" @'
document.addEventListener('DOMContentLoaded', () => {
    // Tab switching
    document.querySelectorAll('[data-tab-target]').forEach(btn => {
        btn.addEventListener('click', () => {
            const targetId = btn.getAttribute('data-tab-target');
            const group = btn.closest('[data-tab-group]') || document;
            group.querySelectorAll('[data-tab-target]').forEach(b => b.classList.remove('active'));
            btn.classList.add('active');

            document.querySelectorAll('.tab-pane').forEach(pane => {
                pane.classList.toggle('active', pane.id === targetId);
            });
        });
    });

    // Modal open / close
    document.querySelectorAll('[data-modal-open]').forEach(trigger => {
        trigger.addEventListener('click', () => {
            const modalId = trigger.getAttribute('data-modal-open');
            const deviceId = trigger.getAttribute('data-device-id');
            const deviceName = trigger.getAttribute('data-device-name');
            const modal = document.getElementById(modalId);
            if (!modal) return;

            if (deviceId) {
                const idInput = modal.querySelector('[name="deviceId"]');
                const labelEl = modal.querySelector('[data-device-label]');
                if (idInput) idInput.value = deviceId;
                if (labelEl) labelEl.textContent = `${deviceName} (${deviceId})`;
            }
            modal.classList.add('open');
        });
    });

    document.querySelectorAll('[data-modal-close]').forEach(btn => {
        btn.addEventListener('click', () => {
            btn.closest('.modal-backdrop').classList.remove('open');
        });
    });

    document.querySelectorAll('.modal-backdrop').forEach(backdrop => {
        backdrop.addEventListener('click', (e) => {
            if (e.target === backdrop) backdrop.classList.remove('open');
        });
    });

    // Live table filter (Device lookup)
    const searchInput = document.getElementById('deviceSearchInput');
    const roomFilter = document.getElementById('deviceRoomFilter');
    const statusFilter = document.getElementById('deviceStatusFilter');

    function filterDevices() {
        const q = (searchInput?.value || '').toLowerCase().trim();
        const room = roomFilter?.value || '';
        const status = statusFilter?.value || '';

        document.querySelectorAll('#deviceTableBody tr[data-device-row]').forEach(row => {
            const text = row.textContent.toLowerCase();
            const rowRoom = row.getAttribute('data-room') || '';
            const rowStatus = row.getAttribute('data-status') || '';

            const matchQ = !q || text.includes(q);
            const matchRoom = !room || rowRoom === room;
            const matchStatus = !status || rowStatus === status;
            row.style.display = (matchQ && matchRoom && matchStatus) ? '' : 'none';
        });
    }

    searchInput?.addEventListener('input', filterDevices);
    roomFilter?.addEventListener('change', filterDevices);
    statusFilter?.addEventListener('change', filterDevices);

    // Render deterministic SVG QR pattern for UserCode
    const qrContainer = document.getElementById('personalQrBox');
    if (qrContainer) {
        const code = qrContainer.getAttribute('data-qr-code') || 'QNU-USER';
        qrContainer.innerHTML = buildCrispQrSvg(code);
    }
});

function buildCrispQrSvg(text) {
    let hash = 2166136261;
    for (let i = 0; i < text.length; i++) {
        hash ^= text.charCodeAt(i);
        hash = Math.imul(hash, 16777619);
    }
    const size = 21;
    const cell = 6;
    const dim = size * cell;
    let rects = '';

    const isFinder = (r, c) =>
        (r < 7 && c < 7) || (r < 7 && c >= size - 7) || (r >= size - 7 && c < 7);

    for (let r = 0; r < size; r++) {
        for (let c = 0; c < size; c++) {
            let filled = false;
            if (isFinder(r, c)) {
                const lr = r >= size - 7 ? r - (size - 7) : r;
                const lc = c >= size - 7 ? c - (size - 7) : c;
                filled = lr === 0 || lr === 6 || lc === 0 || lc === 6 || (lr >= 2 && lr <= 4 && lc >= 2 && lc <= 4);
            } else {
                const bit = ((hash >>> ((r * size + c) % 24)) ^ (r * 31 + c * 17)) & 1;
                filled = bit === 1;
            }
            if (filled) {
                rects += `<rect x="${c * cell}" y="${r * cell}" width="${cell}" height="${cell}" fill="#111827"/>`;
            }
        }
    }
    return `<svg width="${dim}" height="${dim}" viewBox="0 0 ${dim} ${dim}" xmlns="http://www.w3.org/2000/svg" shape-rendering="crispEdges"><rect width="${dim}" height="${dim}" fill="#FFFFFF"/>${rects}</svg>`;
}
'@

# 3. Reusable Thymeleaf Fragments (Head, Topbar, Footer)
Write-ProjectFile "src\main\resources\templates\fragments\layout.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:fragment="head(title)">
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title th:text="${title} + ' — ThietBiQNU'">ThietBiQNU</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=JetBrains+Mono:wght@400;500;600&display=swap" rel="stylesheet">
    <link rel="stylesheet" th:href="@{/css/classic-ui.css}">
</head>

<header th:fragment="topbar(user, roleLabel)" class="topbar">
    <div class="topbar-inner">
        <a th:href="@{/}" class="brand">
            <span class="brand-mark" aria-hidden="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <rect x="3" y="3" width="7" height="7" rx="1"></rect>
                    <rect x="14" y="3" width="7" height="7" rx="1"></rect>
                    <rect x="3" y="14" width="7" height="7" rx="1"></rect>
                    <path d="M14 14h3v3h-3zM20 14v3h-3M14 20h7"></path>
                </svg>
            </span>
            <span>ThietBiQNU</span>
            <span class="brand-sub">Quản lý thiết bị phòng học</span>
        </a>

        <div class="topbar-actions">
            <div class="user-pill">
                <span class="mono" th:text="${user.userCode}">4651050032</span>
                <span>&middot;</span>
                <span th:text="${user.fullName}">Người dùng</span>
                <span class="role-tag" th:text="${roleLabel}">USER</span>
            </div>
            <a th:href="@{/change-password}" class="btn btn-secondary btn-sm">Đổi mật khẩu</a>
            <form th:action="@{/logout}" method="post" style="margin:0;">
                <button type="submit" class="btn btn-secondary btn-sm">Đăng xuất</button>
            </form>
        </div>
    </div>
</header>

<footer th:fragment="footer" class="site-footer">
    <div class="site-footer-inner">
        <span>Trường Đại học Quy Nhơn &mdash; Hệ thống quản lý thiết bị phòng học ThietBiQNU</span>
        <span>Hỗ trợ kỹ thuật phòng trực: Nhà A2 &amp; Nhà A4</span>
    </div>
    <script th:src="@{/js/classic-ui.js}"></script>
</footer>
</html>
'@

# 4. Login Page (Classic 2021 Centered Clean Card)
Write-ProjectFile "src\main\resources\templates\login.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:replace="~{fragments/layout :: head('Đăng nhập')}"></head>
<body>
<main class="auth-page">
    <div class="auth-card">
        <div style="display:flex; align-items:center; gap:10px; margin-bottom:20px;">
            <span class="brand-mark" aria-hidden="true">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <rect x="3" y="3" width="7" height="7" rx="1"></rect>
                    <rect x="14" y="3" width="7" height="7" rx="1"></rect>
                    <rect x="3" y="14" width="7" height="7" rx="1"></rect>
                    <path d="M14 14h3v3h-3zM20 14v3h-3M14 20h7"></path>
                </svg>
            </span>
            <div>
                <div style="font-weight:700; font-size:17px; letter-spacing:-0.02em; color:var(--text-primary);">ThietBiQNU</div>
                <div style="font-size:12.5px; color:var(--text-muted);">Hệ thống quản lý thiết bị phòng học QNU</div>
            </div>
        </div>

        <div th:if="${param.error != null and param.error[0] == 'locked'}" class="banner banner-error">
            <span>Tài khoản đã bị tạm khóa bởi Ban quản lý. Vui lòng liên hệ phòng quản trị để được hỗ trợ.</span>
        </div>
        <div th:if="${param.error != null and param.error[0] != 'locked'}" class="banner banner-error">
            <span>Mã tài khoản hoặc mật khẩu không chính xác.</span>
        </div>
        <div th:if="${param.logout}" class="banner banner-success">
            <span>Bạn đã đăng xuất khỏi phiên làm việc.</span>
        </div>

        <form th:action="@{/login}" method="post">
            <div class="form-group">
                <label class="form-label" for="userCode">Mã tài khoản</label>
                <input id="userCode" type="text" name="userCode" class="form-control mono" placeholder="VD: 4651050032 hoặc QNU0123" required autofocus>
                <div class="form-hint">Sử dụng Mã sinh viên, Mã giảng viên hoặc Mã cán bộ.</div>
            </div>

            <div class="form-group">
                <label class="form-label" for="password">Mật khẩu</label>
                <input id="password" type="password" name="password" class="form-control" placeholder="Nhập mật khẩu" required>
            </div>

            <button type="submit" class="btn btn-primary btn-lg btn-full" style="margin-top:4px;">Đăng nhập</button>
        </form>
    </div>

    <div class="auth-footer">
        Quên mật khẩu? Liên hệ Ban quản lý cơ sở vật chất để đặt lại mật khẩu mặc định.
    </div>
</main>
</body>
</html>
'@

# 5. Change Password Page
Write-ProjectFile "src\main\resources\templates\change-password.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:replace="~{fragments/layout :: head('Đổi mật khẩu')}"></head>
<body>
<main class="auth-page">
    <div class="auth-card">
        <h1 style="margin:0 0 6px; font-size:19px; font-weight:700; letter-spacing:-0.02em;">Cập nhật mật khẩu</h1>
        <p style="margin:0 0 20px; font-size:13.5px; color:var(--text-muted);">
            Bảo vệ tài khoản mượn trả thiết bị của bạn bằng mật khẩu riêng.
        </p>

        <div th:if="${firstLogin}" class="banner banner-warning">
            <span>Đây là lần đăng nhập đầu tiên. Bạn cần đổi mật khẩu mặc định trước khi sử dụng hệ thống.</span>
        </div>
        <div th:if="${error}" th:text="${error}" class="banner banner-error"></div>

        <form th:action="@{/change-password}" method="post">
            <div class="form-group">
                <label class="form-label" for="oldPassword">Mật khẩu hiện tại</label>
                <input id="oldPassword" type="password" name="oldPassword" class="form-control" required autofocus>
            </div>

            <div class="form-group">
                <label class="form-label" for="newPassword">Mật khẩu mới</label>
                <input id="newPassword" type="password" name="newPassword" class="form-control" minlength="6" required>
                <div class="form-hint">Tối thiểu 6 ký tự, tránh trùng với mã sinh viên hoặc ngày sinh.</div>
            </div>

            <div class="form-group">
                <label class="form-label" for="confirmPassword">Xác nhận mật khẩu mới</label>
                <input id="confirmPassword" type="password" name="confirmPassword" class="form-control" minlength="6" required>
            </div>

            <div style="display:flex; gap:10px; margin-top:8px;">
                <a th:if="${!firstLogin}" th:href="@{/}" class="btn btn-secondary" style="flex:1;">Hủy bỏ</a>
                <button type="submit" class="btn btn-primary" style="flex:2;">Lưu mật khẩu mới</button>
            </div>
        </form>
    </div>
</main>
</body>
</html>
'@

# 6. USER VIEW: Sinh viên / Giảng viên (UC01 Tra cứu + QR cá nhân, UC02 Báo hỏng, UC03 Trợ lý AI)
Write-ProjectFile "src\main\resources\templates\user\dashboard.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:replace="~{fragments/layout :: head('Tra cứu thiết bị & QR cá nhân')}"></head>
<body>
<div th:replace="~{fragments/layout :: topbar(${user}, 'Giảng viên / Sinh viên')}"></div>

<nav class="subnav" data-tab-group>
    <div class="subnav-inner">
        <button type="button" class="tab-link active" data-tab-target="tab-devices">Danh mục thiết bị</button>
        <button type="button" class="tab-link" data-tab-target="tab-history">Lịch sử mượn trả</button>
        <button type="button" class="tab-link" data-tab-target="tab-assistant">Trợ lý kỹ thuật AI</button>
    </div>
</nav>

<main class="page-container">
    <div th:if="${param.pwdChanged}" class="banner banner-success">
        <span>Mật khẩu đã được cập nhật thành công.</span>
    </div>
    <div th:if="${user.isBorrowLocked}" class="banner banner-error">
        <span>Quyền mượn thiết bị đang tạm khóa do tích lũy đủ 3 lần vi phạm trả trễ hạn. Vui lòng liên hệ Cán bộ quản lý để giải trình mở khóa.</span>
    </div>

    <div class="page-header">
        <div>
            <h1 class="page-title">Tra cứu thiết bị phòng học</h1>
            <p class="page-desc">Kiểm tra tình trạng sẵn sàng theo phòng và xuất trình mã QR cá nhân tại quầy trực.</p>
        </div>
        <button type="button" class="btn btn-secondary" data-modal-open="incidentModal">
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75">
                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
                <line x1="12" y1="9" x2="12" y2="13"></line>
                <line x1="12" y1="17" x2="12.01" y2="17"></line>
            </svg>
            Báo hỏng thiết bị
        </button>
    </div>

    <div class="grid-sidebar">
        <!-- Left Column: Personal QR Card & Penalty Meter -->
        <aside style="display:flex; flex-direction:column; gap:16px;">
            <div class="panel">
                <div class="panel-header">
                    <h2 class="panel-title">Thẻ QR định danh cá nhân</h2>
                </div>
                <div class="panel-body">
                    <div class="qr-box">
                        <div class="qr-canvas-wrap" id="personalQrBox" th:data-qr-code="${user.userCode}"></div>
                        <div class="mono" style="font-weight:600; font-size:15px; color:var(--text-primary);" th:text="${user.userCode}">4651050032</div>
                        <div style="font-size:13px; color:var(--text-secondary); margin-top:2px;" th:text="${user.fullName}">Long Quốc Cường</div>
                        <div style="font-size:12px; color:var(--text-muted); margin-top:8px;">
                            Đưa mã này cho Cán bộ quản lý quét ở Bước 1 khi nhận thiết bị.
                        </div>
                    </div>
                </div>
            </div>

            <div class="panel">
                <div class="panel-header">
                    <h2 class="panel-title">Trạng thái tuân thủ (3-Strike)</h2>
                </div>
                <div class="panel-body">
                    <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:8px;">
                        <span style="font-size:13px; color:var(--text-secondary);">Điểm vi phạm trễ hạn</span>
                        <span class="mono" style="font-weight:700;" th:text="${user.penaltyCount} + ' / 3'">0 / 3</span>
                    </div>
                    <div style="height:6px; background:var(--bg-subtle); border-radius:3px; overflow:hidden; border:1px solid var(--border-default);">
                        <div th:style="'height:100%; background:' + (${user.penaltyCount >= 3} ? '#DC2626' : '#2563EB') + '; width:' + (${user.penaltyCount} * 33.3) + '%;'"></div>
                    </div>
                    <p style="margin:10px 0 0; font-size:12.5px; color:var(--text-muted);">
                        Hệ thống tự động ghi nhận vi phạm nếu thiết bị không được hoàn trả trước khi kết thúc ca học.
                    </p>
                </div>
            </div>
        </aside>

        <!-- Right Column: Tab Content -->
        <section>
            <!-- TAB 1: Danh mục thiết bị -->
            <div id="tab-devices" class="tab-pane active">
                <div class="panel">
                    <div class="panel-header">
                        <div class="toolbar" style="width:100%;">
                            <input id="deviceSearchInput" type="search" class="form-control" style="flex:1; min-width:200px;" placeholder="Tìm tên thiết bị, mã tài sản hoặc thông số...">
                            <select id="deviceRoomFilter" class="form-select">
                                <option value="">Tất cả phòng học</option>
                                <option th:each="r : ${rooms}" th:value="${r.roomName}" th:text="${r.roomName} + ' (' + ${r.building} + ')'"></option>
                            </select>
                            <select id="deviceStatusFilter" class="form-select">
                                <option value="">Mọi trạng thái</option>
                                <option value="Ready">Sẵn sàng</option>
                                <option value="InUse">Đang sử dụng</option>
                                <option value="Maintenance">Đang bảo trì</option>
                            </select>
                        </div>
                    </div>
                    <div class="table-wrap">
                        <table class="data-table">
                            <thead>
                                <tr>
                                    <th>Mã thiết bị</th>
                                    <th>Tên &amp; Thông số</th>
                                    <th>Phòng</th>
                                    <th>Trạng thái</th>
                                    <th style="text-align:right;">Thao tác</th>
                                </tr>
                            </thead>
                            <tbody id="deviceTableBody">
                                <tr th:each="d : ${devices}" data-device-row th:data-room="${d.room.roomName}" th:data-status="${d.status.name()}">
                                    <td class="mono" style="font-weight:600; color:var(--text-primary);" th:text="${d.deviceId}">DEV-PRJ-001</td>
                                    <td>
                                        <div style="font-weight:600; color:var(--text-primary);" th:text="${d.deviceName}">Máy chiếu Panasonic</div>
                                        <div style="font-size:12.5px; color:var(--text-muted);" th:text="${d.specifications}">Full HD</div>
                                    </td>
                                    <td>
                                        <span style="font-weight:500;" th:text="${d.room.roomName}">A2-301</span>
                                        <div style="font-size:12px; color:var(--text-muted);" th:text="${d.category.categoryName}">Máy chiếu</div>
                                    </td>
                                    <td>
                                        <span th:if="${d.status.name() == 'Ready'}" class="badge badge-ready"><span class="badge-dot"></span>Sẵn sàng</span>
                                        <span th:if="${d.status.name() == 'InUse'}" class="badge badge-inuse"><span class="badge-dot"></span>Đang sử dụng</span>
                                        <span th:if="${d.status.name() == 'UnderInspection'}" class="badge badge-inuse"><span class="badge-dot"></span>Chờ kiểm tra</span>
                                        <span th:if="${d.status.name() == 'Maintenance'}" class="badge badge-danger"><span class="badge-dot"></span>Bảo trì</span>
                                    </td>
                                    <td style="text-align:right;">
                                        <button type="button" class="btn btn-secondary btn-sm"
                                                data-modal-open="incidentModal"
                                                th:data-device-id="${d.deviceId}"
                                                th:data-device-name="${d.deviceName}">
                                            Báo hỏng
                                        </button>
                                    </td>
                                </tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- TAB 2: Lịch sử mượn trả -->
            <div id="tab-history" class="tab-pane">
                <div class="panel">
                    <div class="panel-header">
                        <h2 class="panel-title">Phiếu mượn thiết bị của bạn</h2>
                    </div>
                    <div class="table-wrap">
                        <table class="data-table">
                            <thead>
                                <tr>
                                    <th>Mã phiếu</th>
                                    <th>Thiết bị</th>
                                    <th>Phòng / Ca học</th>
                                    <th>Hạn trả</th>
                                    <th>Trạng thái</th>
                                </tr>
                            </thead>
                            <tbody>
                                <tr th:if="${#lists.isEmpty(myTickets)}">
                                    <td colspan="5" style="text-align:center; padding:32px; color:var(--text-muted);">
                                        Chưa có lịch sử giao dịch mượn trả thiết bị.
                                    </td>
                                </tr>
                                <tr th:each="t : ${myTickets}">
                                    <td class="mono" th:text="'#' + ${t.ticketId}">#1</td>
                                    <td>
                                        <div style="font-weight:600; color:var(--text-primary);" th:text="${t.device.deviceName}">Thiết bị</div>
                                        <div class="mono" style="color:var(--text-muted);" th:text="${t.device.deviceId}">DEV-001</div>
                                    </td>
                                    <td th:text="${t.room.roomName} + ' — ' + ${t.shift.shiftName}">A2-301</td>
                                    <td class="mono" th:text="${#temporals.format(t.deadlineTime, 'dd/MM/yyyy HH:mm')}">11:50</td>
                                    <td>
                                        <span class="badge badge-neutral" th:text="${t.status}">Borrowing</span>
                                    </td>
                                </tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- TAB 3: Trợ lý kỹ thuật AI (UC03) -->
            <div id="tab-assistant" class="tab-pane">
                <div class="panel">
                    <div class="panel-header">
                        <h2 class="panel-title">Trợ lý tra cứu &amp; khắc phục nhanh sự cố phòng học</h2>
                        <span class="badge badge-neutral mono">Groq Llama-3.3</span>
                    </div>
                    <div class="panel-body">
                        <div style="background:var(--bg-subtle); border:1px solid var(--border-default); border-radius:var(--radius-sm); padding:16px; min-height:220px; margin-bottom:14px;">
                            <div style="font-size:13px; color:var(--text-secondary);">
                                Bạn có thể hỏi tình trạng thiết bị trống theo phòng (ví dụ: <em>"Phòng A2-301 còn micro không?"</em>) hoặc hướng dẫn xử lý nhanh (ví dụ: <em>"Máy chiếu không nhận tín hiệu HDMI từ laptop"</em>).
                            </div>
                        </div>
                        <form style="display:flex; gap:10px;" onsubmit="event.preventDefault();">
                            <input type="text" class="form-control" placeholder="Nhập câu hỏi về thiết bị hoặc sự cố kỹ thuật...">
                            <button type="submit" class="btn btn-primary">Gửi câu hỏi</button>
                        </form>
                    </div>
                </div>
            </div>
        </section>
    </div>
</main>

<!-- Modal UC02: Báo hỏng thiết bị -->
<div id="incidentModal" class="modal-backdrop">
    <div class="modal-dialog">
        <div class="panel-header">
            <h3 class="panel-title">Báo cáo sự cố thiết bị (UC02)</h3>
            <button type="button" class="btn btn-secondary btn-sm" data-modal-close>Đóng</button>
        </div>
        <form th:action="@{/api/incidents/report}" method="post" enctype="multipart/form-data" class="panel-body">
            <div class="form-group">
                <label class="form-label">Mã thiết bị gặp sự cố</label>
                <input type="text" name="deviceId" class="form-control mono" placeholder="VD: DEV-PRJ-001" required>
                <div class="form-hint" data-device-label>Nhập hoặc chọn thiết bị từ bảng danh mục.</div>
            </div>
            <div class="form-group">
                <label class="form-label">Mô tả hiện tượng hư hỏng</label>
                <textarea name="description" rows="3" class="form-control" placeholder="Mô tả ngắn gọn tình trạng lỗi (mất nguồn, không lên hình, rè tiếng...)" required></textarea>
            </div>
            <div class="form-group">
                <label class="form-label">Ảnh chụp hiện trường (Camera sau)</label>
                <input type="file" name="image" accept="image/*" capture="environment" class="form-control" style="padding-top:6px;" required>
                <div class="form-hint">Bắt buộc đính kèm ảnh chụp thực tế tại phòng học để kỹ thuật viên kiểm tra.</div>
            </div>
            <div style="display:flex; justify-content:flex-end; gap:10px; margin-top:16px;">
                <button type="button" class="btn btn-secondary" data-modal-close>Hủy</button>
                <button type="submit" class="btn btn-primary">Gửi phiếu báo hỏng</button>
            </div>
        </form>
    </div>
</div>

<div th:replace="~{fragments/layout :: footer}"></div>
</body>
</html>
'@

# 7. STOREKEEPER VIEW: Trạm quét QR 2 bước (UC04, UC05, UC06, UC08)
Write-ProjectFile "src\main\resources\templates\storekeeper\scanner.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:replace="~{fragments/layout :: head('Trạm quét QR Mượn / Trả')}"></head>
<body>
<div th:replace="~{fragments/layout :: topbar(${user}, 'Cán bộ quản lý thiết bị')}"></div>

<nav class="subnav" data-tab-group>
    <div class="subnav-inner">
        <button type="button" class="tab-link active" data-tab-target="tab-scan">Quét QR Mượn / Trả</button>
        <button type="button" class="tab-link" data-tab-target="tab-active-tickets">Đang cho mượn (<span th:text="${#lists.size(activeTickets)}">0</span>)</button>
        <button type="button" class="tab-link" data-tab-target="tab-audit-room">Kiểm kê phòng học</button>
    </div>
</nav>

<main class="page-container">
    <div class="page-header">
        <div>
            <h1 class="page-title">Trạm giao nhận thiết bị bằng mã QR</h1>
            <p class="page-desc">Quy trình xác thực 2 bước: Quét định danh người mượn trước, quét tem thiết bị sau.</p>
        </div>
        <div style="display:flex; align-items:center; gap:8px;">
            <span class="badge badge-ready"><span class="badge-dot"></span>Kết nối thời gian thực (SSE)</span>
        </div>
    </div>

    <!-- TAB 1: Quét QR 2 bước -->
    <div id="tab-scan" class="tab-pane active">
        <div class="grid-2">
            <!-- Left: Scanner Viewport -->
            <div class="panel">
                <div class="panel-header">
                    <h2 class="panel-title">Khung nhận diện mã QR</h2>
                    <span class="mono" style="color:var(--text-muted);">Hỗ trợ đầu đọc USB &amp; Camera</span>
                </div>
                <div class="panel-body">
                    <div class="step-indicator">
                        <span class="step-chip active">1. Quét QR người mượn</span>
                        <span style="color:var(--text-muted);">&rarr;</span>
                        <span class="step-chip">2. Quét QR thiết bị</span>
                    </div>

                    <div class="scanner-viewport">
                        <svg width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="#9CA3AF" stroke-width="1.5" style="margin-bottom:10px;">
                            <path d="M3 7V5a2 2 0 0 1 2-2h2M17 3h2a2 2 0 0 1 2 2v2M21 17v2a2 2 0 0 1-2 2h-2M7 21H5a2 2 0 0 1-2-2v-2"></path>
                            <line x1="7" y1="12" x2="17" y2="12"></line>
                        </svg>
                        <div style="font-weight:600; font-size:14px;">Sẵn sàng nhận tín hiệu quét</div>
                        <div style="font-size:12.5px; color:#9CA3AF; max-width:300px; margin-top:4px;">
                            Đưa mã QR trên điện thoại giảng viên/sinh viên vào vùng quét hoặc nhập mã thủ công ở cột bên phải.
                        </div>
                    </div>
                </div>
            </div>

            <!-- Right: Fast Input & Transaction Execution -->
            <div class="panel">
                <div class="panel-header">
                    <h2 class="panel-title">Xác nhận giao dịch (UC04 / UC05)</h2>
                </div>
                <div class="panel-body">
                    <form th:action="@{/storekeeper/scan-submit}" method="post">
                        <div class="form-group">
                            <label class="form-label" for="scanUserCode">Bước 1: Mã người mượn (UserCode)</label>
                            <input id="scanUserCode" type="text" name="userCode" class="form-control mono" placeholder="Quét hoặc nhập MSV / MGV (VD: 4651050032)" autofocus required>
                            <div class="form-hint">Hệ thống tự động kiểm tra điều kiện 3-Strike và phiếu đang giữ chưa trả.</div>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="scanDeviceId">Bước 2: Mã thiết bị (DeviceId)</label>
                            <input id="scanDeviceId" type="text" name="deviceId" class="form-control mono" placeholder="Quét tem trên thiết bị (VD: DEV-MIC-001)" required>
                            <div class="form-hint">Nếu thiết bị đang InUse, hệ thống tự chuyển sang luồng Thu hồi &amp; Hoàn trả.</div>
                        </div>

                        <div class="form-group">
                            <label class="form-label" for="scanRoomId">Phòng học sử dụng</label>
                            <select id="scanRoomId" name="roomId" class="form-select">
                                <option th:each="r : ${rooms}" th:value="${r.roomId}" th:text="${r.roomName} + ' — ' + ${r.building}"></option>
                            </select>
                        </div>

                        <div style="display:flex; gap:10px; margin-top:20px;">
                            <button type="submit" class="btn btn-primary btn-lg" style="flex:2;">Xác nhận Mượn / Trả</button>
                            <button type="button" class="btn btn-danger-outline btn-lg" style="flex:1;" data-modal-open="returnDamageModal">Trả có hư hỏng</button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </div>

    <!-- TAB 2: Danh sách phiếu đang mượn / trễ hạn -->
    <div id="tab-active-tickets" class="tab-pane">
        <div class="panel">
            <div class="panel-header">
                <h2 class="panel-title">Thiết bị đang lưu hành ngoài phòng học</h2>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Mã phiếu</th>
                            <th>Người mượn</th>
                            <th>Thiết bị</th>
                            <th>Phòng / Ca</th>
                            <th>Hạn trả</th>
                            <th>Trạng thái</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr th:if="${#lists.isEmpty(activeTickets)}">
                            <td colspan="6" style="text-align:center; padding:32px; color:var(--text-muted);">
                                Hiện không có thiết bị nào đang được mượn.
                            </td>
                        </tr>
                        <tr th:each="t : ${activeTickets}">
                            <td class="mono" th:text="'#' + ${t.ticketId}">#101</td>
                            <td>
                                <div style="font-weight:600; color:var(--text-primary);" th:text="${t.borrower.fullName}">Sinh viên</div>
                                <div class="mono" style="color:var(--text-muted);" th:text="${t.borrower.userCode}">4651050032</div>
                            </td>
                            <td>
                                <div style="font-weight:500;" th:text="${t.device.deviceName}">Micro</div>
                                <div class="mono" style="color:var(--text-muted);" th:text="${t.device.deviceId}">DEV-MIC-001</div>
                            </td>
                            <td th:text="${t.room.roomName} + ' (' + ${t.shift.shiftName} + ')'">A2-301</td>
                            <td class="mono" th:text="${#temporals.format(t.deadlineTime, 'HH:mm dd/MM')}">11:50</td>
                            <td>
                                <span th:if="${t.status.name() == 'Overdue'}" class="badge badge-danger"><span class="badge-dot"></span>Trễ hạn</span>
                                <span th:if="${t.status.name() != 'Overdue'}" class="badge badge-inuse"><span class="badge-dot"></span>Đang mượn</span>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <!-- TAB 3: Kiểm kê QR theo phòng (UC08) -->
    <div id="tab-audit-room" class="tab-pane">
        <div class="panel" style="margin-bottom:20px;">
            <div class="panel-body" style="display:flex; flex-wrap:wrap; align-items:flex-end; gap:16px;">
                <div style="min-width:240px;">
                    <label class="form-label">Chọn phòng cần kiểm kê</label>
                    <select class="form-select">
                        <option th:each="r : ${rooms}" th:value="${r.roomId}" th:text="${r.roomName} + ' (' + ${r.roomType} + ')'"></option>
                    </select>
                </div>
                <div style="flex:1; min-width:240px;">
                    <label class="form-label">Quét liên tiếp tem QR trong phòng</label>
                    <input type="text" class="form-control mono" placeholder="Đưa đầu đọc QR vào tem từng thiết bị tại phòng...">
                </div>
                <button type="button" class="btn btn-primary">Chốt biên bản kiểm kê</button>
            </div>
        </div>

        <div class="grid-3">
            <div class="panel">
                <div class="panel-header">
                    <h3 class="panel-title">Khớp danh mục (0)</h3>
                    <span class="badge badge-ready">Hợp lệ</span>
                </div>
                <div class="panel-body" style="color:var(--text-muted); font-size:13px;">
                    Các thiết bị thuộc đúng phòng và đã được quét xác nhận.
                </div>
            </div>
            <div class="panel">
                <div class="panel-header">
                    <h3 class="panel-title">Chưa quét / Thiếu (0)</h3>
                    <span class="badge badge-danger">Cần kiểm tra</span>
                </div>
                <div class="panel-body" style="color:var(--text-muted); font-size:13px;">
                    Thiết bị đăng ký tại phòng nhưng chưa ghi nhận trong đợt quét.
                </div>
            </div>
            <div class="panel">
                <div class="panel-header">
                    <h3 class="panel-title">Sai vị trí phòng (0)</h3>
                    <span class="badge badge-inuse">Điều chuyển</span>
                </div>
                <div class="panel-body" style="color:var(--text-muted); font-size:13px;">
                    Thiết bị thuộc phòng khác nhưng đang đặt tại phòng này.
                </div>
            </div>
        </div>
    </div>
</main>

<!-- Modal UC06: Ghi nhận hư hỏng khi thu hồi -->
<div id="returnDamageModal" class="modal-backdrop">
    <div class="modal-dialog">
        <div class="panel-header">
            <h3 class="panel-title">Ghi nhận hư hỏng khi thu hồi (UC06)</h3>
            <button type="button" class="btn btn-secondary btn-sm" data-modal-close>Đóng</button>
        </div>
        <form th:action="@{/storekeeper/record-damage}" method="post" class="panel-body">
            <div class="form-group">
                <label class="form-label">Mã thiết bị thu hồi</label>
                <input type="text" name="deviceId" class="form-control mono" placeholder="VD: DEV-MIC-001" required>
            </div>
            <div class="form-group">
                <label class="form-label">Ghi chú tình trạng hư hỏng</label>
                <textarea name="notes" rows="3" class="form-control" placeholder="Ghi rõ bộ phận hư hỏng để chuyển trạng thái sang Chờ kiểm tra..." required></textarea>
            </div>
            <div style="display:flex; justify-content:flex-end; gap:10px;">
                <button type="button" class="btn btn-secondary" data-modal-close>Hủy</button>
                <button type="submit" class="btn btn-primary">Xác nhận chuyển kiểm tra</button>
            </div>
        </form>
    </div>
</div>

<div th:replace="~{fragments/layout :: footer}"></div>
</body>
</html>
'@

# 8. TECHNICIAN VIEW: Xử lý sự cố & Ngừng sử dụng (UC10, UC11)
Write-ProjectFile "src\main\resources\templates\technician\dashboard.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:replace="~{fragments/layout :: head('Hàng đợi bảo trì & Sự cố')}"></head>
<body>
<div th:replace="~{fragments/layout :: topbar(${user}, 'Kỹ thuật viên')}"></div>

<main class="page-container">
    <div class="page-header">
        <div>
            <h1 class="page-title">Tiếp nhận &amp; xử lý sự cố thiết bị</h1>
            <p class="page-desc">Kiểm tra ảnh hiện trường, cập nhật kết quả sửa chữa hoặc đề xuất thanh lý thiết bị hỏng nặng.</p>
        </div>
    </div>

    <div class="metric-grid" style="grid-template-columns: repeat(3, 1fr);">
        <div class="metric-card">
            <div class="metric-label">Phiếu sự cố chờ xử lý</div>
            <div class="metric-value" th:text="${pendingCount}">0</div>
            <div class="metric-foot">Ưu tiên xử lý trong ca học</div>
        </div>
        <div class="metric-card">
            <div class="metric-label">Thiết bị đang bảo trì</div>
            <div class="metric-value" th:text="${maintenanceCount}">0</div>
            <div class="metric-foot">Tạm khóa cho mượn</div>
        </div>
        <div class="metric-card">
            <div class="metric-label">Tổng phiếu đã ghi nhận</div>
            <div class="metric-value" th:text="${#lists.size(incidents)}">0</div>
            <div class="metric-foot">Lịch sử bảo trì toàn trường</div>
        </div>
    </div>

    <div class="panel">
        <div class="panel-header">
            <h2 class="panel-title">Danh sách phiếu báo sự cố (UC10)</h2>
        </div>
        <div class="table-wrap">
            <table class="data-table">
                <thead>
                    <tr>
                        <th>Mã phiếu</th>
                        <th>Thiết bị &amp; Vị trí</th>
                        <th>Mô tả sự cố</th>
                        <th>Người báo / Thời gian</th>
                        <th>Trạng thái</th>
                        <th style="text-align:right;">Xử lý</th>
                    </tr>
                </thead>
                <tbody>
                    <tr th:if="${#lists.isEmpty(incidents)}">
                        <td colspan="6" style="text-align:center; padding:36px; color:var(--text-muted);">
                            Hiện chưa có phiếu báo hỏng thiết bị nào trong hệ thống.
                        </td>
                    </tr>
                    <tr th:each="inc : ${incidents}">
                        <td class="mono" th:text="'#INC-' + ${inc.incidentId}">#INC-1</td>
                        <td>
                            <div style="font-weight:600; color:var(--text-primary);" th:text="${inc.device.deviceName}">Máy chiếu</div>
                            <div class="mono" style="color:var(--text-muted);" th:text="${inc.device.deviceId} + ' · ' + ${inc.device.room.roomName}">DEV-001</div>
                        </td>
                        <td style="max-width:280px;" th:text="${inc.description}">Mô tả</td>
                        <td>
                            <div th:text="${inc.reporter.fullName}">Người báo</div>
                            <div class="mono" style="color:var(--text-muted);" th:text="${#temporals.format(inc.reportTime, 'dd/MM/yyyy HH:mm')}">04/12/2026</div>
                        </td>
                        <td>
                            <span th:if="${inc.status.name() == 'Pending'}" class="badge badge-pending"><span class="badge-dot"></span>Chờ xử lý</span>
                            <span th:if="${inc.status.name() == 'Maintenance'}" class="badge badge-danger"><span class="badge-dot"></span>Đang sửa chữa</span>
                            <span th:if="${inc.status.name() == 'Resolved'}" class="badge badge-ready"><span class="badge-dot"></span>Đã khắc phục</span>
                        </td>
                        <td style="text-align:right;">
                            <a th:if="${inc.imagePath != null}" th:href="@{'/uploads/' + ${inc.imagePath}}" target="_blank" class="btn btn-secondary btn-sm">Xem ảnh</a>
                        </td>
                    </tr>
                </tbody>
            </table>
        </div>
    </div>
</main>

<div th:replace="~{fragments/layout :: footer}"></div>
</body>
</html>
'@

# 9. ADMIN VIEW: Ban quản lý (UC07 Tài khoản, UC09 Thiết bị & Tem QR A4, UC13 Ca học, UC14 Báo cáo & AuditLog)
Write-ProjectFile "src\main\resources\templates\admin\dashboard.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head th:replace="~{fragments/layout :: head('Quản trị hệ thống')}"></head>
<body>
<div th:replace="~{fragments/layout :: topbar(${user}, 'Ban quản lý')}"></div>

<nav class="subnav" data-tab-group>
    <div class="subnav-inner">
        <button type="button" class="tab-link active" data-tab-target="tab-admin-devices">Danh mục thiết bị &amp; Tem QR</button>
        <button type="button" class="tab-link" data-tab-target="tab-admin-users">Tài khoản &amp; Khóa 3-Strike</button>
        <button type="button" class="tab-link" data-tab-target="tab-admin-shifts">Cấu hình ca học</button>
        <button type="button" class="tab-link" data-tab-target="tab-admin-audit">Nhật ký kiểm toán</button>
    </div>
</nav>

<main class="page-container">
    <div class="page-header">
        <div>
            <h1 class="page-title">Tổng quan vận hành cơ sở vật chất</h1>
            <p class="page-desc">Quản trị danh mục thiết bị, phân quyền người dùng, cấu hình khung giờ ca học và truy vết nhật ký.</p>
        </div>
        <div style="display:flex; gap:10px;">
            <a th:href="@{/admin/devices/qr-pdf}" class="btn btn-secondary">Xuất PDF tem QR (A4)</a>
            <a th:href="@{/admin/reports/export-excel}" class="btn btn-primary">Xuất báo cáo Excel</a>
        </div>
    </div>

    <!-- 4 KPI Cards -->
    <div class="metric-grid">
        <div class="metric-card">
            <div class="metric-label">Tổng thiết bị quản lý</div>
            <div class="metric-value" th:text="${#lists.size(devices)}">6</div>
            <div class="metric-foot">Không bao gồm thiết bị thanh lý</div>
        </div>
        <div class="metric-card">
            <div class="metric-label">Phòng học &amp; Phòng Lab</div>
            <div class="metric-value" th:text="${#lists.size(rooms)}">4</div>
            <div class="metric-foot">Khu vực Nhà A2 &amp; Nhà A4</div>
        </div>
        <div class="metric-card">
            <div class="metric-label">Tài khoản hệ thống</div>
            <div class="metric-value" th:text="${#lists.size(users)}">5</div>
            <div class="metric-foot">4 nhóm vai trò phân quyền</div>
        </div>
        <div class="metric-card">
            <div class="metric-label">Tài khoản khóa 3-Strike</div>
            <div class="metric-value" th:text="${lockedCount}">0</div>
            <div class="metric-foot">Tự động khóa khi đủ 3 lỗi</div>
        </div>
    </div>

    <!-- TAB 1: Quản lý thiết bị (UC09) -->
    <div id="tab-admin-devices" class="tab-pane active">
        <div class="panel">
            <div class="panel-header">
                <h2 class="panel-title">Danh sách thiết bị phòng học (UC09)</h2>
                <span style="font-size:12.5px; color:var(--text-muted);">Hiển thị toàn bộ thiết bị đang hoạt động</span>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Mã QR / ID</th>
                            <th>Tên thiết bị</th>
                            <th>Nhóm loại</th>
                            <th>Phòng lắp đặt</th>
                            <th>Trạng thái</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr th:each="d : ${devices}">
                            <td class="mono" style="font-weight:600; color:var(--text-primary);" th:text="${d.deviceId}">DEV-PRJ-001</td>
                            <td>
                                <div style="font-weight:600; color:var(--text-primary);" th:text="${d.deviceName}">Máy chiếu</div>
                                <div style="font-size:12.5px; color:var(--text-muted);" th:text="${d.specifications}">Thông số</div>
                            </td>
                            <td>
                                <span th:text="${d.category.categoryName}">Máy chiếu</span>
                                <span class="mono" style="color:var(--text-muted);" th:text="' (' + ${d.category.groupType} + ')'"></span>
                            </td>
                            <td th:text="${d.room.roomName} + ' — ' + ${d.room.building}">A2-301</td>
                            <td>
                                <span th:if="${d.status.name() == 'Ready'}" class="badge badge-ready"><span class="badge-dot"></span>Sẵn sàng</span>
                                <span th:if="${d.status.name() == 'InUse'}" class="badge badge-inuse"><span class="badge-dot"></span>Đang mượn</span>
                                <span th:if="${d.status.name() == 'Maintenance'}" class="badge badge-danger"><span class="badge-dot"></span>Bảo trì</span>
                                <span th:if="${d.status.name() == 'Disposed'}" class="badge badge-neutral">Ngừng sử dụng</span>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <!-- TAB 2: Quản lý tài khoản & Mở khóa 3-Strike (UC07, UC15) -->
    <div id="tab-admin-users" class="tab-pane">
        <div class="panel">
            <div class="panel-header">
                <h2 class="panel-title">Danh sách người dùng &amp; Trạng thái vi phạm</h2>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Mã tài khoản</th>
                            <th>Họ và tên</th>
                            <th>Email</th>
                            <th>Vai trò</th>
                            <th>Điểm phạt</th>
                            <th>Trạng thái</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr th:each="u : ${users}">
                            <td class="mono" style="font-weight:600; color:var(--text-primary);" th:text="${u.userCode}">4651050032</td>
                            <td th:text="${u.fullName}">Họ tên</td>
                            <td style="color:var(--text-muted);" th:text="${u.email}">email@qnu.edu.vn</td>
                            <td><span class="role-tag" th:text="${u.role.roleName}">USER</span></td>
                            <td class="mono" th:text="${u.penaltyCount} + '/3'">0/3</td>
                            <td>
                                <span th:if="${u.isAdminLocked}" class="badge badge-danger">Khóa hành chính</span>
                                <span th:if="${!u.isAdminLocked and u.isBorrowLocked}" class="badge badge-danger">Khóa mượn (3-Strike)</span>
                                <span th:if="${!u.isAdminLocked and !u.isBorrowLocked}" class="badge badge-ready">Hoạt động</span>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <!-- TAB 3: Cấu hình 3 ca học chuẩn (UC13) -->
    <div id="tab-admin-shifts" class="tab-pane">
        <div class="panel">
            <div class="panel-header">
                <h2 class="panel-title">Khung giờ ca học áp dụng toàn trường (BR-01)</h2>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Mã ca</th>
                            <th>Tên ca học</th>
                            <th>Giờ bắt đầu</th>
                            <th>Giờ kết thúc (Mốc tính trễ hạn)</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr th:each="s : ${shifts}">
                            <td class="mono" th:text="'#' + ${s.shiftId}">#1</td>
                            <td style="font-weight:600; color:var(--text-primary);" th:text="${s.shiftName}">Ca Sáng</td>
                            <td class="mono" th:text="${s.startTime}">06:00</td>
                            <td class="mono" style="font-weight:600; color:var(--accent-primary);" th:text="${s.endTime}">11:50</td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>

    <!-- TAB 4: Nhật ký kiểm toán (UC14) -->
    <div id="tab-admin-audit" class="tab-pane">
        <div class="panel">
            <div class="panel-header">
                <h2 class="panel-title">Nhật ký hoạt động hệ thống (AuditLogs)</h2>
            </div>
            <div class="table-wrap">
                <table class="data-table">
                    <thead>
                        <tr>
                            <th>Thời gian</th>
                            <th>Tác nhân</th>
                            <th>Hành động</th>
                            <th>Chi tiết</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr th:if="${#lists.isEmpty(auditLogs)}">
                            <td colspan="4" style="text-align:center; padding:32px; color:var(--text-muted);">
                                Chưa có bản ghi nhật ký nào.
                            </td>
                        </tr>
                        <tr th:each="log : ${auditLogs}">
                            <td class="mono" th:text="${#temporals.format(log.timestamp, 'dd/MM/yyyy HH:mm:ss')}">Timestamp</td>
                            <td class="mono" th:text="${log.user != null ? log.user.userCode : 'SYSTEM_SCHEDULER'}">SYSTEM</td>
                            <td style="font-weight:600;" th:text="${log.action}">ACTION</td>
                            <td th:text="${log.details}">Details</td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</main>

<div th:replace="~{fragments/layout :: footer}"></div>
</body>
</html>
'@

# 10. Update AuthController to supply real data to all 4 role views
Write-ProjectFile "$pkgPath\controller\AuthController.java" @'
package vn.qnu.edu.thietbiqnu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.entity.enums.*;
import vn.qnu.edu.thietbiqnu.repository.*;
import vn.qnu.edu.thietbiqnu.security.CustomUserDetails;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final RoomRepository roomRepository;
    private final ShiftConfigRepository shiftConfigRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final IncidentTicketRepository incidentTicketRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/")
    public String home(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) return "redirect:/login";
        return switch (principal.getUser().getRole().getRoleName()) {
            case ADMIN -> "redirect:/admin/dashboard";
            case STOREKEEPER -> "redirect:/storekeeper/scanner";
            case TECHNICIAN -> "redirect:/technician/dashboard";
            case USER -> "redirect:/user/dashboard";
        };
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/change-password")
    public String changePasswordPage(@RequestParam(required = false) Boolean firstLogin, Model model) {
        model.addAttribute("firstLogin", Boolean.TRUE.equals(firstLogin));
        return "change-password";
    }

    @PostMapping("/change-password")
    public String processChangePassword(@AuthenticationPrincipal CustomUserDetails principal,
                                        @RequestParam String oldPassword,
                                        @RequestParam String newPassword,
                                        @RequestParam String confirmPassword,
                                        Model model) {
        User user = userRepository.findById(principal.getUser().getUserId()).orElseThrow();
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            model.addAttribute("error", "Mật khẩu cũ không chính xác.");
            return "change-password";
        }
        if (newPassword.length() < 6 || !newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu mới phải từ 6 ký tự và trùng khớp xác nhận.");
            return "change-password";
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        userRepository.save(user);
        principal.getUser().setMustChangePassword(false);
        return "redirect:/?pwdChanged=true";
    }

    @GetMapping("/user/dashboard")
    public String userDashboard(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        User currentUser = userRepository.findById(p.getUser().getUserId()).orElse(p.getUser());
        model.addAttribute("user", currentUser);
        model.addAttribute("devices", deviceRepository.findByStatusNot(DeviceStatus.Disposed));
        model.addAttribute("rooms", roomRepository.findAll());
        model.addAttribute("myTickets", borrowTicketRepository.findAll().stream()
                .filter(t -> t.getBorrower().getUserId().equals(currentUser.getUserId()))
                .toList());
        return "user/dashboard";
    }

    @GetMapping("/storekeeper/scanner")
    public String storekeeperScanner(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        model.addAttribute("user", p.getUser());
        model.addAttribute("rooms", roomRepository.findAll());
        model.addAttribute("activeTickets", borrowTicketRepository.findByStatusInOrderByBorrowTimeDesc(
                List.of(BorrowStatus.Borrowing, BorrowStatus.Overdue)));
        return "storekeeper/scanner";
    }

    @GetMapping("/technician/dashboard")
    public String technicianDashboard(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        var incidents = incidentTicketRepository.findAllByOrderByReportTimeDesc();
        long pendingCount = incidents.stream().filter(i -> i.getStatus() == IncidentStatus.Pending).count();
        long maintenanceCount = deviceRepository.findByStatus(DeviceStatus.Maintenance).size();

        model.addAttribute("user", p.getUser());
        model.addAttribute("incidents", incidents);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("maintenanceCount", maintenanceCount);
        return "technician/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        model.addAttribute("user", p.getUser());
        model.addAttribute("devices", deviceRepository.findByStatusNot(DeviceStatus.Disposed));
        model.addAttribute("rooms", roomRepository.findAll());
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("lockedCount", userRepository.findByIsBorrowLockedTrue().size());
        model.addAttribute("shifts", shiftConfigRepository.findAllByOrderByStartTimeAsc());
        model.addAttribute("auditLogs", auditLogRepository.findTop100ByOrderByTimestampDesc());
        return "admin/dashboard";
    }
}
'@

Write-Host "`n>>> DA CAP NHAT TOAN BO GIAO DIEN CLASSIC CLEAN THANH CONG! <<<" -ForegroundColor Cyan