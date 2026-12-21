# 私人键盘 网络审计（2026-12-21，siya-custom）

范围：`intlFast` 变体（GitHub 渠道 + Google SDK，非 Play、非 F-Droid）。依据：合并后的 APK 清单（`aapt2 dump badging`）、源码中的 URL/主机（`git grep`）、上游的 `NetSource` 枚举（每个联网调用点都要登记一个来源，写入“网络活动”日志）、以及上游文档 `docs/src/content/docs/privacy/network.mdx`（逐项列出所有请求）。

总体结论：上游本身**没有**统计/分析 SDK、没有崩溃上报、没有广告；ML Kit 的使用上报在构建时已被上游切掉（`wmkeyboard.mlkit-no-telemetry`）。打字引擎（预测、纠错、RIME、九宫格）没有任何联网代码。联网的都是“工具”，绝大多数只在你主动打开/按下时才请求。真正“没人要求就自己联网”的只有几处，本次已关掉。

## 一、清单里的网络相关权限

| 权限 | 来源/用途 | 处理 | 原因 |
|---|---|---|---|
| `INTERNET` | AI（通义千问 DashScope）、模型/方案下载、各在线工具 | **保留** | AI 整理/AI 功能必须联网；去掉则 AI、所有下载（语音模型、功能库）、在线工具全部失效 |
| `ACCESS_NETWORK_STATE` | 下载前判断是否计费网络（流量节省） | 保留 | 不联网本身；去掉后 `ConnectivityManager` 调用会抛 SecurityException 导致崩溃 |
| `REQUEST_INSTALL_PACKAGES` | GitHub 自更新：下载新版 APK 并安装 | **已删除**（二进制清单补丁 + 源码 `src/github/AndroidManifest.xml`） | 自更新已整体关闭；上游的发布是另一个包名/另一把签名，本来也装不上 |
| `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | 同上（静默更新） | **已删除** | 同上 |
| `CHANGE_WIFI_MULTICAST_STATE`、`ACCESS_WIFI_STATE` | KDE Connect 局域网发现、电视遥控 SSDP/mDNS | 保留 | 仅局域网、仅在你打开这些工具时使用；去掉后打开工具会崩溃。属于非必需功能，但不会自己联网 |
| `NEARBY_WIFI_DEVICES`、`CHANGE_WIFI_STATE`、`CHANGE_NETWORK_STATE` | “发送文件”工具的 Wi-Fi 直连/本地热点；悬浮按钮的 Wi-Fi 开关 | 保留 | 同上，仅在用到时；普通权限 |
| `BLUETOOTH`、`BLUETOOTH_ADMIN`（≤Android 11） | 悬浮按钮的蓝牙开关 | 保留 | 不联网 |
| `com.google.android.apps.aicore.service.BIND_SERVICE` | 设备端 Gemini Nano（AICore） | 保留 | 设备端，不经本应用联网 |

## 二、代码里的联网点（按功能）

| 主机 / 端点 | 功能 | 何时触发 | 分类 | 处理 |
|---|---|---|---|---|
| `dashscope.aliyuncs.com/compatible-mode/v1`（OpenAI 兼容） | AI 改写/回复/建议；语音“AI 整理”（`aiTidy`，默认关） | 只有你按 AI 动作、或打开 AI 整理后说话时；未填 API Key 前什么都不发 | 需要（可选） | 保留；AI 整理默认关 |
| 其他 AI 服务商（api.openai.com、api.anthropic.com、generativelanguage.googleapis.com、api.deepseek.com、api.x.ai、openrouter 等） | AI 服务商可选项 | 只有你切换到该服务商并填 Key 后 | 非必需，但不会自己联网 | 保留（未配置即不发） |
| 系统 `SpeechRecognizer`（不是本应用的代码） | 语音输入（长按空格说话，默认引擎 `system`） | 说话时 | 需要 | 保留。**是否联网取决于手机自带的识别服务**（多数国产/谷歌识别器会联网；Android 12+ 若装了离线包可离线）。本应用不需要 INTERNET 也能用这条路 |
| `huggingface.co`（Whisper/Sherpa/Qwen3-ASR/Parakeet 等模型） | 完全离线语音引擎的模型下载 | 只有你在“语音输入”里按下载 | 可选（想要真离线语音时需要一次） | 保留。注意：国内常连不上 HF |
| `github.com/…/wmkeyboard-data`、`raw.githubusercontent.com` | 词库、n-gram、emoji 关键词、CJK 表、RIME 方案、功能原生库（natives） | 功能首次使用 / 按钮；语言数据原来会**自动**下载 | 部分需要（功能库）/部分非必需 | RIME+雾凇已内置不再需要下载；**语言数据自动下载已默认关**（`autoDownloadLanguageData=false`，可在“语言”里手动下） |
| `api.github.com`（releases）、`github.com`、`raw.githubusercontent.com`（更新说明） | 检查更新（设置 App 打开时每 6 小时一次）+ 下载 APK | **自动** | 非必需 | **已关闭**（`UpdateChannel.SIYA_NO_SELF_UPDATE`，`rememberAppUpdater()` 返回 `NoAppUpdater`），连同两条安装权限 |
| Play 服务字体提供者 `com.google.android.gms.fonts`（Google Fonts） | 非拉丁文字的 Noto 字体、主题编辑器里的 Google 字体 | 首次需要某文字的字体时**自动** | 非必需（系统字体可替代） | **已关闭**（`PlayServices.hasFontProvider()` 恒为 false），回落到系统字体（含中文字体）；主题里的 Google 字体列表随之隐藏 |
| `open.er-api.com`、`api.frankfurter.dev`、`api.coinbase.com` 等 | 汇率/加密货币智能条 | 原来在你**打字时**遇到金额就自动拉汇率 | 非必需 | **改为默认不自动拉**（`RateSourceSettings.autoFetch=false`，点一下条目才请求）；打开汇率面板时仍会拉 |
| `api.open-meteo.com`、`geocoding-api.open-meteo.com` | 天气智能条/面板 | 原来打字时自动 | 非必需 | **改为默认不自动拉**（`WeatherSettings.autoFetch=false`） |
| `api.klipy.com`、`api.giphy.com`、`gifcities.archive.org` | GIF / 贴纸搜索 | 原来一打开面板就请求“热门” | 非必需 | **默认改为打开“最近”**（`GifSettings.openOn=RECENT_GIFS`），打开面板不再发请求；搜索时才请求 |
| `translate.googleapis.com`、DeepL、`dl.google.com`、Mozilla/HF 翻译模型 | 翻译 | 打开翻译面板并输入时 / 按下载 | 非必需，用户触发 | 保留 |
| `api.languagetool.org` | 语法检查（LanguageTool） | 默认关 | 非必需 | 保留（默认关） |
| `kaikki.org`、`en.wiktionary.org`、`api.dictionaryapi.dev`、`api.datamuse.com`、`wikipedia.org` | 词典、近义词、维基 | 打开对应工具时 | 非必需，用户触发 | 保留 |
| 内置浏览器（WebView） | 浏览器工具 | 打开网页时；WebView 自带 Google 安全浏览 | 非必需，用户触发 | 保留 |
| `api.search.brave.com`、Tavily | 网页/图片搜索 | 提交搜索时 | 非必需，用户触发 | 保留 |
| `api.unsplash.com`、`api.pexels.com` | 照片背景 | 选图/轮换（默认无） | 非必需 | 保留（默认不启用） |
| 剪贴板/二维码链接预览 | 复制链接后抓网页标题 | 默认关 | 非必需 | 保留（默认关） |
| `fonts.gstatic.com` | 动态 emoji（长按有动态版本的 emoji） | 长按时 | 非必需，用户触发 | 保留 |
| `raw.githubusercontent.com/wasi-master/wmkeyboard-addon-repository` 等 | 插件/主题仓库 | 打开“插件”页时 | 非必需，用户触发 | 保留 |
| 智能家居（Home Assistant/SmartThings/Hue/Tuya/SwitchBot…）、Immich、Paperless、备份（Drive/Dropbox/OneDrive/WebDAV…）、KDE Connect、电视遥控、测速、识曲、Telegram/Signal 贴纸 | 各自工具 | 只有你配置/打开后 | 非必需 | 保留（未配置即不联网） |
| ML Kit | 手写、OCR、扫码等的模型下载 | 用到该功能时 | 非必需 | 保留；使用上报已由上游在构建时切断 |
| 统计 / 分析 / 崩溃上报 / 广告 | — | — | — | **源码中不存在**（无 Firebase Analytics/Crashlytics/Sentry/ACRA 等） |

## 三、仍可能“自己”联网的地方（未改，说明）

- **功能原生库首次使用时下载**（GitHub `natives` 发布 / `dl.google.com` / Maven Central）：例如第一次用某个离线语音引擎、扫码、手写时。RIME 的 `libwmrime.so` 已内置，不需要下载。
- **系统语音识别**：长按空格说话走手机自带识别服务，联网与否由该服务决定，不受本应用权限控制。
- **WebView 的 Google 安全浏览**：仅在使用内置浏览器时。

## 四、如果删除 INTERNET 会坏什么

AI 全部功能（含 AI 整理、通义千问）、所有模型/词库/功能库下载（离线语音模型无法获得）、翻译/词典/搜索/GIF/天气/汇率等所有在线工具、备份到云端。九宫格 RIME 打字、长按空格调用系统语音识别**不受影响**。上游支持 `-Pwmkb.noInternet=true` 构建无网络权限版本，如需要可以另出一个包。
