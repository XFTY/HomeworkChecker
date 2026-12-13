// ===== 加载动画控制 =====
(function() {
  var ls = document.getElementById('loading-screen');
  var app = document.getElementById('app');
  var bar = document.getElementById('loader-bar');
  var textEl = document.querySelector('.loader-text');
  var dots = 0;

  var dotsInterval = setInterval(function() {
    dots = (dots + 1) % 4;
    textEl.textContent = 'Loading' + '.'.repeat(dots);
  }, 400);

  anime({
    targets: bar,
    width: '100%',
    duration: 2000,
    easing: 'easeInOutCubic'
  });

  anime({
    targets: textEl,
    opacity: 1,
    duration: 500,
    delay: 300,
    easing: 'easeOutCubic'
  });

  setTimeout(function() {
    clearInterval(dotsInterval);
    anime({
      targets: '.loader-wrapper',
      opacity: 0,
      scale: 0.95,
      duration: 500,
      easing: 'easeOutCubic'
    });
    anime({
      targets: ls,
      opacity: 0,
      duration: 800,
      delay: 300,
      easing: 'easeInCubic',
      complete: function() {
        ls.style.visibility = 'hidden';
        ls.style.pointerEvents = 'none';
        app.style.opacity = '1';
        app.style.visibility = 'visible';
      }
    });
  }, 2500);
})();

// 多语言配置
const i18n = {
  zh: {
    features: '功能特性',
    screenshots: '界面展示',
    download: '下载',
    techStack: '技术栈',
    subtitle: '把今天的作业，投到教室大屏上',
    autoSave: '隐式保存',
    reminderCard: '提醒卡片',
    historyHomework: '历史作业',
    downloadNow: '立即下载',
    viewSource: '查看源码',
    coreFeatures: '核心功能',
    autoSaveTitle: '隐式保存',
    autoSaveDesc: '不用点“保存”。敲下的作业会实时写入本地数据库，并带 SHA256 校验，误关窗口或断电都不会丢内容。',
    reminderCardTitle: '提醒卡片',
    reminderCardDesc: '作业区旁边可以贴警示、通知卡片，重要事项一眼可见；勾选「常驻」后卡片不会随新的一天被清掉。',
    lockTitle: '锁定与解锁',
    lockDesc: '作业区默认锁定，课间不容易被误触改写；按 Ctrl + ~ 随时切换编辑状态。',
    dailyRefreshTitle: '每日自动刷新',
    dailyRefreshDesc: '进入新的一天自动重新开始（周六、周日除外），昨天写满的作业不需要手动清空。',
    historyHomeworkTitle: '历史作业查询',
    historyHomeworkDesc: '按星期几或指定日期翻出任意一天的历史作业，作业内容不会再随时间消失。',
    screenshotTitle: '一键截屏',
    screenshotDesc: '把当天作业一键截成图片放进剪贴板，直接粘贴到校讯通、QQ 群里。',
    interfaceShowcase: '界面展示',
    recommendTitle: '为你推荐',
    recommendNote: '按当前系统自动匹配最新版本',
    detectedHint: '已识别到你的系统',
    dlLoading: '正在识别系统并获取最新版本…',
    dlError: '暂时取不到 GitHub 上的发行信息',
    gotoReleases: '前往 GitHub Releases',
    noMatch: '没有找到适配你系统的安装包，可以在下方表格里手动选择',
    browseAll: '查看全部安装包',
    download: '下载',
    historyDownload: '历史版本下载',
    backLatest: '回到最新版本',
    latestAssetsTitle: '最新版本安装包',
    historyTitle: '历史版本',
    fileCount: '个文件',
    latestBadge: '最新',
    noVersions: '暂无可用版本',
    colHash: 'SHA-256',
    copyHash: '复制 SHA-256',
    copied: '已复制',
    apiNote: '数据来自 GitHub API，本地缓存 1 小时',
    platformUnknown: '未标注',
    archApple: 'Apple 芯片（arm64）',
    archIntel: 'Intel 芯片（x64）',
    archUnknown: '未标注',
    coreTech: '核心技术',
    devLang: '开发语言',
    uiFramework: 'UI框架',
    buildTool: '构建工具',
    keyDependencies: '关键依赖',
    jsonParse: 'JSON解析',
    httpRequest: 'HTTP请求',
    logging: '日志记录',
    markdownRender: 'Markdown渲染',
    archPattern: '架构模式',
    designPattern: '设计模式',
    businessLogic: '业务逻辑层',
    dataStorage: '数据存储',
    githubRepo: 'GitHub仓库',
    issueFeedback: '问题反馈',
    license: '开源协议：Apache License 2.0',
    mainInterfaceCaption: '主界面：左侧登记作业，右侧贴提醒卡片',
    typingCaption: '课间把作业敲进去，改完即保存',
    cardEditingCaption: '添加提醒卡片，勾选「常驻」可长期保留',
    cardHoldCaption: '常驻卡片与当天作业同屏显示',
    dailyRefreshCaption: '新的一天自动刷新，常驻卡片照旧保留',
    historyQueryCaption: '按星期几或指定日期，翻出任意一天的历史作业',
    settingsCaption: '设置：字体、语言、初始内容、数据库编辑器等'
  },
  en: {
    features: 'Features',
    screenshots: 'Screenshots',
    download: 'Download',
    techStack: 'Tech Stack',
    subtitle: 'Put today\'s homework on the classroom screen',
    autoSave: 'Implicit Save',
    reminderCard: 'Notice Cards',
    historyHomework: 'History',
    downloadNow: 'Download Now',
    viewSource: 'View Source',
    coreFeatures: 'Core Features',
    autoSaveTitle: 'Implicit Save',
    autoSaveDesc: 'No save button. Every keystroke goes straight into the local database with SHA256 integrity checks, so closing the window or a power cut costs nothing.',
    reminderCardTitle: 'Notice Cards',
    reminderCardDesc: 'Pin warning or notice cards next to the homework area. Mark a card as persistent and it survives the daily refresh.',
    lockTitle: 'Lock & Unlock',
    lockDesc: 'The homework area stays locked so it cannot be edited by accident. Press Ctrl + ~ to switch to editing mode.',
    dailyRefreshTitle: 'Daily Refresh',
    dailyRefreshDesc: 'A new day starts with a clean homework area (Saturdays and Sundays excluded), no manual clearing needed.',
    historyHomeworkTitle: 'Homework History',
    historyHomeworkDesc: 'Browse the homework of any past day by weekday or a specific date. Nothing is lost over time.',
    screenshotTitle: 'One-click Screenshot',
    screenshotDesc: 'Capture the homework of the day into the clipboard and paste it into class groups right away.',
    interfaceShowcase: 'Interface Showcase',
    recommendTitle: 'Recommended for You',
    recommendNote: 'Matched automatically to the latest release for your system',
    detectedHint: 'Your system',
    dlLoading: 'Detecting your system and fetching the latest release…',
    dlError: 'Could not load release data from GitHub',
    gotoReleases: 'Open GitHub Releases',
    noMatch: 'No package matches your system. Pick one from the table below.',
    browseAll: 'Browse all packages',
    download: 'Download',
    historyDownload: 'Older versions',
    backLatest: 'Back to latest',
    latestAssetsTitle: 'Packages in the latest release',
    historyTitle: 'Older versions',
    fileCount: 'files',
    latestBadge: 'latest',
    noVersions: 'No versions available',
    colHash: 'SHA-256',
    copyHash: 'Copy SHA-256',
    copied: 'Copied',
    apiNote: 'Data from the GitHub API, cached locally for 1 hour',
    platformUnknown: 'Unlabelled',
    archApple: 'Apple Silicon (arm64)',
    archIntel: 'Intel (x64)',
    archUnknown: 'Unlabelled',
    coreTech: 'Core Technology',
    devLang: 'Development Language',
    uiFramework: 'UI Framework',
    buildTool: 'Build Tool',
    keyDependencies: 'Key Dependencies',
    jsonParse: 'JSON Parsing',
    httpRequest: 'HTTP Requests',
    logging: 'Logging',
    markdownRender: 'Markdown Rendering',
    archPattern: 'Architecture Pattern',
    designPattern: 'Design Pattern',
    businessLogic: 'Business Logic Layer',
    dataStorage: 'Data Storage',
    githubRepo: 'GitHub Repository',
    issueFeedback: 'Issue Feedback',
    license: 'Open Source License: Apache License 2.0',
    mainInterfaceCaption: 'Main window: homework on the left, notice cards on the right',
    typingCaption: 'Type the homework during the break, saved as you type',
    cardEditingCaption: 'Add a notice card, mark it persistent to keep it',
    cardHoldCaption: 'Persistent cards shown next to the homework of the day',
    dailyRefreshCaption: 'A fresh day, with persistent cards kept',
    historyQueryCaption: 'Jump to any past day by weekday or a specific date',
    settingsCaption: 'Settings: font, language, initial content, database editor and more'
  }
};

// ===== 下载板块：GitHub Releases 数据 =====
const REPO_URL = 'https://github.com/XFTY/HomeworkChecker';
const RELEASES_PAGE_URL = REPO_URL + '/releases';
// 公开只读接口，未认证时限额 60 次/小时/IP，因此结果写入 localStorage 复用 1 小时
const RELEASES_API_URL = 'https://api.github.com/repos/XFTY/HomeworkChecker/releases?per_page=100';
const RELEASES_CACHE_KEY = 'hc_releases_cache_v1';
const RELEASES_CACHE_TTL = 60 * 60 * 1000;

// 自 1.7.0-rc2 起发布物统一命名为 HomeworkChecker-<版本>-<平台>-<架构>.<后缀>；
// 更早的版本命名各异（Setup.exe / Win64.msi / win64.zip 等），一律只列文件名、不标注平台与架构
const ASSET_NAME_PATTERN = /^HomeworkChecker-(.+)-(Windows|macOS|Linux)-([A-Za-z0-9_]+)\.([A-Za-z0-9]+)$/;

// 历史遗留：1.7.0 这个 tag 实际发布的是首个 Beta 包（资产名 HomeworkChecker-1.7.0-Beta-…），
// 展示时按真实版本号标注，tag 本身仍用于接口与展开状态
const TAG_LABEL_OVERRIDES = { '1.7.0': '1.7.0-beta' };

// 平台图标走公开 CDN（Iconify 的 Material Design Icons），按页面主题染成浅灰
const PLATFORM_ICONS = {
  windows: 'https://api.iconify.design/mdi/microsoft-windows.svg?color=%23e8e8e8',
  macos: 'https://api.iconify.design/mdi/apple.svg?color=%23e8e8e8',
  linux: 'https://api.iconify.design/mdi/linux.svg?color=%23e8e8e8',
  // 旧版本命名解析不出平台时用通用文件图标
  unknown: 'https://api.iconify.design/mdi/file-outline.svg?color=%239a9a9a'
};

/**
 * 把 GitHub 的 asset 对象整理成页面使用的结构。
 * 命名不符合规范时标记为 unknown；digest 是 GitHub 为资产计算的 SHA-256（形如 sha256:xxx）。
 */
function parseAsset(asset) {
  const matched = ASSET_NAME_PATTERN.exec(asset.name || '');
  const base = {
    name: asset.name,
    size: asset.size,
    url: asset.browser_download_url,
    sha256: String(asset.digest || '').replace(/^sha256:/, '')
  };
  if (!matched) return { ...base, os: 'unknown', arch: 'unknown', ext: '' };
  const platform = { Windows: 'windows', macOS: 'macos', Linux: 'linux' }[matched[2]];
  return { ...base, os: platform, arch: matched[3], ext: matched[4] };
}

/** 读取缓存：返回 { data, fresh }，无缓存或格式异常时返回 null */
function readReleasesCache() {
  try {
    const raw = localStorage.getItem(RELEASES_CACHE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed || !Array.isArray(parsed.data)) return null;
    return { data: parsed.data, fresh: Date.now() - Number(parsed.ts) < RELEASES_CACHE_TTL };
  } catch (error) {
    return null; // 隐私模式或缓存被清空时当作没有缓存
  }
}

/** 写入缓存，失败（如超出配额）时静默忽略 */
function writeReleasesCache(data) {
  try {
    localStorage.setItem(RELEASES_CACHE_KEY, JSON.stringify({ ts: Date.now(), data: data }));
  } catch (error) {
    // 缓存只是优化手段，写不进去不影响页面
  }
}

/** 识别访问者操作系统；无法判断时返回 unknown */
function detectOs() {
  const ua = navigator.userAgent || '';
  if (/Windows/i.test(ua)) return 'windows';
  if (/Mac OS X|Macintosh/i.test(ua)) return 'macos';
  if (/Linux|X11/i.test(ua)) return 'linux';
  return 'unknown';
}

/**
 * 判断是否为 Apple 芯片的 Mac。
 * macOS 的 UA 与 Intel 机型没有区别，只能读 WebGL 渲染器名；隐私设置下可能取不到，返回 null。
 */
function detectAppleSilicon() {
  try {
    const canvas = document.createElement('canvas');
    const gl = canvas.getContext('webgl') || canvas.getContext('experimental-webgl');
    if (!gl) return null;
    const debugInfo = gl.getExtension('WEBGL_debug_renderer_info');
    const renderer = debugInfo ? gl.getParameter(debugInfo.UNMASKED_RENDERER_WEBGL) : gl.getParameter(gl.RENDERER);
    if (!renderer) return null;
    if (/Apple\s*(M\d|GPU)/i.test(renderer)) return true;
    if (/Intel|AMD|NVIDIA|Radeon|Mali/i.test(renderer)) return false;
  } catch (error) {
    return null;
  }
  return null;
}

/** 识别 CPU 架构：macOS 区分 Apple 芯片与 Intel 芯片，其余按 UA 判断 */
function detectArch(os) {
  if (os === 'macos') {
    const silicon = detectAppleSilicon();
    if (silicon === null) return 'unknown';
    return silicon ? 'arm64' : 'x64';
  }
  const ua = navigator.userAgent || '';
  return /arm64|aarch64/i.test(ua) ? 'arm64' : 'x64';
}

/** 在资产列表里挑出与当前系统匹配的安装包，挑不到时返回 null */
function pickAssetForSystem(assets, os, arch) {
  if (os === 'windows') {
    // 暂未提供 Windows on ARM 原生包；x64 包可由系统模拟运行，因此没有精确匹配时退回 x64
    return assets.find((item) => item.os === 'windows' && item.arch === arch)
      || assets.find((item) => item.os === 'windows' && item.arch === 'x64');
  }
  if (os === 'linux') {
    // Linux 上 x64 与 arm64 的包不能混用，必须精确匹配
    const target = arch === 'arm64' ? 'arm64' : 'x64';
    return assets.find((item) => item.os === 'linux' && item.arch === target);
  }
  if (os === 'macos' && arch === 'arm64') return assets.find((item) => item.os === 'macos' && item.arch === 'Apple_Chip');
  if (os === 'macos' && arch === 'x64') return assets.find((item) => item.os === 'macos' && item.arch === 'Intel_Chip');
  return null;
}

// 表格与列表里的排列顺序：Windows → macOS → Linux，架构按 x64 → Apple → Intel
const PLATFORM_ORDER = { windows: 0, macos: 1, linux: 2, unknown: 3 };
const ARCH_ORDER = { x64: 0, Apple_Chip: 1, Intel_Chip: 2 };

/**
 * 把资产按平台、架构排好序，避免直接沿用 GitHub 返回的字母序（deb/dmg/exe 混排）。
 */
function sortAssets(assets) {
  return assets.slice().sort((a, b) => {
    const platformDiff = (PLATFORM_ORDER[a.os] ?? 9) - (PLATFORM_ORDER[b.os] ?? 9);
    if (platformDiff !== 0) return platformDiff;
    return (ARCH_ORDER[a.arch] ?? 9) - (ARCH_ORDER[b.arch] ?? 9);
  });
}

/**
 * 由 GitHub releases 构建页面使用的版本列表。
 * 收录全部非草稿版本：1.7.0-rc2 起的资产能解析出平台与架构，更早的命名各异，
 * 解析结果为 unknown，页面只列文件名、不做匹配。
 * 排序按发布时间而不是版本号：发布顺序才是「最新」的依据，正式版号可能早于 RC 发布。
 */
function buildVersionList(releases) {
  return (Array.isArray(releases) ? releases : [])
    .filter((item) => !item.draft)
    .map((item) => ({
      tag: item.tag_name,
      label: TAG_LABEL_OVERRIDES[item.tag_name] || item.tag_name,
      published_at: item.published_at,
      assets: sortAssets((item.assets || []).map(parseAsset))
    }))
    .filter((item) => item.assets.length > 0)
    .sort((a, b) => new Date(b.published_at) - new Date(a.published_at));
}

// Canvas粒子背景系统
class ParticleSystem {
  constructor() {
    this.canvas = document.getElementById('particle-bg');
    this.ctx = this.canvas.getContext('2d');
    this.particles = [];
    this.mouse = { x: null, y: null };
    this.particleCount = 80;
    this.connectionDistance = 150;
    this.mouseDistance = 200;
    
    this.init();
    this.bindEvents();
    this.animate();
  }
  
  init() {
    this.resize();
    this.createParticles();
  }
  
  resize() {
    this.canvas.width = window.innerWidth;
    this.canvas.height = window.innerHeight;
  }
  
  createParticles() {
    this.particles = [];
    for (let i = 0; i < this.particleCount; i++) {
      this.particles.push({
        x: Math.random() * this.canvas.width,
        y: Math.random() * this.canvas.height,
        vx: (Math.random() - 0.5) * 0.5,
        vy: (Math.random() - 0.5) * 0.5,
        size: Math.random() * 2 + 1
      });
    }
  }
  
  bindEvents() {
    window.addEventListener('resize', () => this.resize());
    
    window.addEventListener('mousemove', (e) => {
      this.mouse.x = e.clientX;
      this.mouse.y = e.clientY;
    });
    
    window.addEventListener('mouseleave', () => {
      this.mouse.x = null;
      this.mouse.y = null;
    });
  }
  
  drawParticle(particle) {
    this.ctx.beginPath();
    this.ctx.arc(particle.x, particle.y, particle.size, 0, Math.PI * 2);
    this.ctx.fillStyle = 'rgba(90, 156, 240, 0.5)';
    this.ctx.fill();
  }
  
  drawConnection(p1, p2) {
    const dx = p1.x - p2.x;
    const dy = p1.y - p2.y;
    const distance = Math.sqrt(dx * dx + dy * dy);
    
    if (distance < this.connectionDistance) {
      const opacity = (1 - distance / this.connectionDistance) * 0.3;
      this.ctx.beginPath();
      this.ctx.moveTo(p1.x, p1.y);
      this.ctx.lineTo(p2.x, p2.y);
      this.ctx.strokeStyle = `rgba(90, 156, 240, ${opacity})`;
      this.ctx.lineWidth = 1;
      this.ctx.stroke();
    }
  }
  
  drawMouseConnection(particle) {
    if (this.mouse.x === null || this.mouse.y === null) return;
    
    const dx = particle.x - this.mouse.x;
    const dy = particle.y - this.mouse.y;
    const distance = Math.sqrt(dx * dx + dy * dy);
    
    if (distance < this.mouseDistance) {
      const opacity = (1 - distance / this.mouseDistance) * 0.5;
      this.ctx.beginPath();
      this.ctx.moveTo(particle.x, particle.y);
      this.ctx.lineTo(this.mouse.x, this.mouse.y);
      this.ctx.strokeStyle = `rgba(90, 156, 240, ${opacity})`;
      this.ctx.lineWidth = 1.5;
      this.ctx.stroke();
    }
  }
  
  updateParticle(particle) {
    particle.x += particle.vx;
    particle.y += particle.vy;
    
    // 边界检测
    if (particle.x < 0 || particle.x > this.canvas.width) {
      particle.vx *= -1;
    }
    if (particle.y < 0 || particle.y > this.canvas.height) {
      particle.vy *= -1;
    }
  }
  
  animate() {
    this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
    
    // 绘制粒子和连接
    for (let i = 0; i < this.particles.length; i++) {
      const particle = this.particles[i];
      this.updateParticle(particle);
      this.drawParticle(particle);
      
      // 粒子间连接
      for (let j = i + 1; j < this.particles.length; j++) {
        this.drawConnection(particle, this.particles[j]);
      }
      
      // 鼠标连接
      this.drawMouseConnection(particle);
    }
    
    requestAnimationFrame(() => this.animate());
  }
}

// Element Plus Carousel Vue 应用
let mainApp = null;

document.addEventListener('DOMContentLoaded', () => {
  const { createApp } = Vue;
  
  // 创建主应用实例
  mainApp = createApp({
    data() {
      return {
        currentLang: localStorage.getItem('language') || 'zh',
        // 截图轮播：图片取自 README 的配图（docs/pic/new-readme）
        screenshots: [
          {
            image: 'pic/new-readme/title.png',
            caption: 'mainInterfaceCaption'
          },
          {
            image: 'pic/new-readme/typing.png',
            caption: 'typingCaption'
          },
          {
            image: 'pic/new-readme/cardEditing.png',
            caption: 'cardEditingCaption'
          },
          {
            image: 'pic/new-readme/card-hold.png',
            caption: 'cardHoldCaption'
          },
          {
            image: 'pic/new-readme/homeworkNew.png',
            caption: 'dailyRefreshCaption'
          },
          {
            image: 'pic/new-readme/historalHomework.png',
            caption: 'historyQueryCaption'
          },
          {
            image: 'pic/new-readme/settings.png',
            caption: 'settingsCaption'
          }
        ],
        // ===== 下载板块状态 =====
        releasesPageUrl: RELEASES_PAGE_URL,
        dlState: 'loading',      // loading | ready | error
        latest: null,            // 最新版本 { tag, published_at, assets }
        assets: [],              // 最新版本的全部安装包
        versions: [],            // 全部非草稿版本，按发布时间倒序
        showHistory: false,      // 岛二是否切换到历史版本列表
        openTags: [],            // 历史版本中展开的 tag
        detected: { os: 'unknown', arch: 'unknown' },
        recommended: null,       // 与当前系统匹配的安装包
        copiedHash: '',          // 刚刚复制成功的哈希，用于按钮反馈
        copiedTimer: null        // 反馈状态的清除定时器
      };
    },
    computed: {
      // 使用计算属性确保响应式
      i18nData() {
        return i18n[this.currentLang];
      },
      // 识别到的系统与架构文案，随语言切换
      detectedLabel() {
        const osName = this.platformLabel(this.detected.os);
        if (this.detected.os === 'unknown') return this.t('platformUnknown');
        if (this.detected.os === 'macos') {
          if (this.detected.arch === 'arm64') return `${osName} · ${this.t('archApple')}`;
          if (this.detected.arch === 'x64') return `${osName} · ${this.t('archIntel')}`;
          return osName;
        }
        return `${osName} · ${this.detected.arch}`;
      }
    },
    methods: {
      t(key) {
        return this.i18nData[key] || key;
      },
      handleLanguageChange(command) {
        this.currentLang = command;
        localStorage.setItem('language', command);
        document.documentElement.lang = command === 'zh' ? 'zh-CN' : 'en';
      },
      // ===== 下载板块 =====
      /** 平台标识转展示名（品牌名不翻译） */
      platformLabel(os) {
        const names = { windows: 'Windows', macos: 'macOS', linux: 'Linux' };
        return names[os] || this.t('platformUnknown');
      },
      /** 平台图标走公开 CDN */
      platformIcon(os) {
        return PLATFORM_ICONS[os] || PLATFORM_ICONS.unknown;
      },
      /** 文件名里的架构标识转展示文案 */
      archLabel(arch) {
        if (arch === 'Apple_Chip') return this.t('archApple');
        if (arch === 'Intel_Chip') return this.t('archIntel');
        if (arch === 'x64' || arch === 'arm64') return arch;
        return this.t('archUnknown');
      },
      /** 字节数转 MB，保留一位小数 */
      formatSize(bytes) {
        if (!bytes) return '-';
        return (bytes / 1048576).toFixed(1) + ' MB';
      },
      /** 发布日期只取年月日，避免时区差异造成歧义 */
      formatDate(iso) {
        return iso ? String(iso).slice(0, 10) : '-';
      },
      /** 哈希只展示首尾片段，完整值放在 title 与剪贴板里 */
      shortHash(hash) {
        if (!hash) return '';
        return hash.slice(0, 10) + '…' + hash.slice(-4);
      },
      /**
       * 复制完整 SHA-256。
       * 优先用 Clipboard API（需要安全上下文），http/file 场景退回 textarea + execCommand。
       */
      async copyHash(hash) {
        if (!hash) return;
        try {
          if (navigator.clipboard && window.isSecureContext) {
            await navigator.clipboard.writeText(hash);
          } else {
            const area = document.createElement('textarea');
            area.value = hash;
            area.setAttribute('readonly', '');
            area.style.position = 'fixed';
            area.style.top = '-1000px';
            area.style.opacity = '0';
            document.body.appendChild(area);
            area.select();
            document.execCommand('copy');
            document.body.removeChild(area);
          }
          this.copiedHash = hash;
          clearTimeout(this.copiedTimer);
          this.copiedTimer = setTimeout(() => { this.copiedHash = ''; }, 1600);
        } catch (error) {
          // 复制被拒绝时保持原状态，用户可以再点一次
        }
      },
      /** 拉取发行数据：优先用未过期缓存，接口失败时退回过期缓存 */
      async fetchReleases() {
        const cached = readReleasesCache();
        if (cached && cached.fresh) return cached.data;
        try {
          const response = await fetch(RELEASES_API_URL, { headers: { Accept: 'application/vnd.github+json' } });
          if (!response.ok) throw new Error('GitHub API ' + response.status);
          const data = await response.json();
          writeReleasesCache(data);
          return data;
        } catch (error) {
          if (cached) return cached.data;
          throw error;
        }
      },
      /** 整理版本列表，并按当前系统挑出推荐安装包 */
      applyReleases(releases) {
        this.versions = buildVersionList(releases);
        this.latest = this.versions[0] || null;
        this.assets = this.latest ? this.latest.assets : [];
        this.recommended = pickAssetForSystem(this.assets, this.detected.os, this.detected.arch);
      },
      /** 初始化：识别系统 + 获取发行数据 */
      async initDownload() {
        const os = detectOs();
        this.detected = { os, arch: detectArch(os) };
        try {
          this.applyReleases(await this.fetchReleases());
          this.dlState = 'ready';
        } catch (error) {
          this.dlState = 'error';
        }
      },
      /** 切到历史版本列表并滚动到岛二 */
      openHistory() {
        this.showHistory = true;
        this.scrollToAssets();
      },
      /** 岛一的按钮：在「历史版本下载」与「回到最新版本」之间切换 */
      toggleHistoryView() {
        if (this.showHistory) {
          this.backToLatest();
        } else {
          this.openHistory();
        }
      },
      /** 回到最新版本表格 */
      backToLatest() {
        this.showHistory = false;
        this.openTags = [];
      },
      scrollToAssets() {
        this.$nextTick(() => {
          const island = document.getElementById('assets-island');
          if (island) island.scrollIntoView({ behavior: 'smooth', block: 'start' });
        });
      },
      /** 展开/收起某个版本的资产列表 */
      toggleTag(tag) {
        const index = this.openTags.indexOf(tag);
        if (index >= 0) this.openTags.splice(index, 1);
        else this.openTags.push(tag);
      },
      isOpen(tag) {
        return this.openTags.includes(tag);
      }
    },
    mounted() {
      // 设置初始语言
      document.documentElement.lang = this.currentLang === 'zh' ? 'zh-CN' : 'en';
      // 识别系统并拉取最新发行信息
      this.initDownload();
    }
  });
  
  mainApp.use(ElementPlus);
  mainApp.mount('#app');
});

// Anime.js动画
document.addEventListener('DOMContentLoaded', () => {
  // 初始化粒子背景
  new ParticleSystem();
  
  // 语言切换按钮点击波纹效果
  const langSwitcher = document.querySelector('.language-switcher .el-dropdown-link');
  if (langSwitcher) {
    langSwitcher.addEventListener('click', function(e) {
      const rect = this.getBoundingClientRect();
      const x = e.clientX - rect.left;
      const y = e.clientY - rect.top;
      
      const ripple = document.createElement('span');
      ripple.classList.add('ripple');
      ripple.style.left = x + 'px';
      ripple.style.top = y + 'px';
      
      this.appendChild(ripple);
      
      setTimeout(() => ripple.remove(), 600);
    });
  }
  
  // Hero区域入场动画
  anime.timeline({
    easing: 'easeOutExpo',
    duration: 1000
  })
  .add({
    targets: '.hero-title',
    opacity: [0, 1],
    translateY: [50, 0],
    delay: 200
  })
  .add({
    targets: '.hero-subtitle',
    opacity: [0, 1],
    translateY: [30, 0],
    offset: '-600'
  })
  .add({
    targets: '.feature-tag',
    opacity: [0, 1],
    translateY: [20, 0],
    delay: anime.stagger(100),
    offset: '-400'
  })
  .add({
    targets: '.hero-buttons',
    opacity: [0, 1],
    translateY: [20, 0],
    offset: '-200'
  })
  .add({
    targets: '.hero-shot',
    opacity: [0, 1],
    translateY: [30, 0],
    offset: '-200'
  });

  // 滚动触发动画
  const observerOptions = {
    threshold: 0.1,
    rootMargin: '0px 0px -100px 0px'
  };
  
  const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        const element = entry.target;
        
        // 功能卡片动画
        if (element.classList.contains('feature-card')) {
          anime({
            targets: element,
            opacity: [0, 1],
            scale: [0.9, 1],
            translateY: [30, 0],
            duration: 800,
            easing: 'easeOutCubic'
          });
          observer.unobserve(element);
        }
        
        // 下载卡片动画
        if (element.classList.contains('download-island')) {
          anime({
            targets: element,
            opacity: [0, 1],
            translateY: [40, 0],
            duration: 1000,
            easing: 'easeOutCubic'
          });
          observer.unobserve(element);
        }
        
        // 技术卡片动画
        if (element.classList.contains('tech-card')) {
          anime({
            targets: element,
            opacity: [0, 1],
            translateX: [-30, 0],
            duration: 800,
            delay: anime.stagger(100),
            easing: 'easeOutCubic'
          });
          observer.unobserve(element);
        }
      }
    });
  }, observerOptions);
  
  // 观察所有需要动画的元素
  document.querySelectorAll('.feature-card, .download-island, .tech-card').forEach(el => {
    el.style.opacity = '0';
    observer.observe(el);
  });
  
  // 按钮悬停动画
  document.querySelectorAll('.btn').forEach(btn => {
    btn.addEventListener('mouseenter', () => {
      anime({
        targets: btn,
        scale: 1.05,
        duration: 200,
        easing: 'easeOutCubic'
      });
    });
    
    btn.addEventListener('mouseleave', () => {
      anime({
        targets: btn,
        scale: 1,
        duration: 200,
        easing: 'easeOutCubic'
      });
    });
  });
  
  // 导航栏滚动效果
  let lastScroll = 0;
  const nav = document.querySelector('.glass-nav');
  
  window.addEventListener('scroll', () => {
    const currentScroll = window.pageYOffset;
    
    if (currentScroll > 100) {
      nav.style.background = 'rgba(30, 30, 30, 0.95)';
    } else {
      nav.style.background = 'rgba(30, 30, 30, 0.8)';
    }
    
    lastScroll = currentScroll;
  });
});

// 平滑滚动增强
document.querySelectorAll('a[href^="#"]').forEach(anchor => {
  anchor.addEventListener('click', function(e) {
    e.preventDefault();
    const target = document.querySelector(this.getAttribute('href'));
    if (target) {
      const offsetTop = target.offsetTop - 80;
      window.scrollTo({
        top: offsetTop,
        behavior: 'smooth'
      });
    }
  });
});
