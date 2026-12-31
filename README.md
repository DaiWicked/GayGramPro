<div align="center">

# ✈️ GayGramPro

**为 Android 打造的 Telegram 第三方增强客户端**  
**带 Glasmio 液态玻璃界面、扩展中心与本地增强能力**

[![License: GPL v2](https://img.shields.io/badge/License-GPL--2.0-blue.svg)](LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android-brightgreen)
![Package](https://img.shields.io/badge/Package-org.gaygram.pro-blue)
![Version](https://img.shields.io/badge/Version-5.1.0%20(7011)-orange)

[源码](https://github.com/DaiWicked/GayGramPro) · [下载](https://github.com/DaiWicked/GayGramPro/releases) · [问题反馈](https://github.com/DaiWicked/GayGramPro/issues)

</div>

---

## 关于 GayGramPro

GayGramPro 是基于 Telegram Android 开源代码（GNU GPLv2）开发的独立第三方客户端，包名为 `org.gaygram.pro`，当前版本 **5.1.0 (7011)**。

我们围绕三件事改造这个客户端：

1. **液态玻璃视觉**：用 Glasmio 把真实背景采样、折射、模糊、按压高光与回弹带进原生控件和扩展中心。
2. **本地增强体验**：扩展中心、本地关键词屏蔽、语义化触感、RTL 镜像、可配置代理与常用工具。
3. **干净可控**：不内置远程下发源、不内置代理、不自动加群加频道，API 凭据与签名只走 CI Secrets。

> **非官方声明：** GayGramPro 与 Telegram 官方无关，也不隶属于 Telegram。Telegram 名称及相关商标归其相应权利人所有。

## 下载与版本

安装包发布在 [GitHub Releases](https://github.com/DaiWicked/GayGramPro/releases)。

| 构建 | 说明 | 建议用途 |
| --- | --- | --- |
| **Release** | R8 压缩、非 debuggable、隐藏调试用「液态玻璃实验室」入口，性能最佳 | 日常使用与分发 |
| **Debug** | 可调试、保留「液态玻璃实验室」入口，便于观察玻璃效果和排查问题 | 开发与真机回归 |

- Release 与 Debug 使用**同一签名、同一包名、同一 versionCode（7011）**，可直接覆盖安装并保留账号与本地数据。
- Debug 冷启动首次进入扩展中心时可能因 ART 解释执行与 JIT 预热短暂掉帧；热态和 Release 均保持流畅。
- 当前发布标签：`v5.1.0-glass-7011`。

## 功能说明

### 1. Glasmio 液态玻璃

| 位置 | 效果 |
| --- | --- |
| **开关** | 仅在按压或横向拖拽时出现真实背景采样镜头：放大、折射、高光、阻尼跟随与松手回弹；纵向滚动不误触，回收重绑不残留镜头，未按压时保持实色外观 |
| **返回键** | 原生设置页返回键使用真实页面背景采样与 Glasmio 按压高光，按下时玻璃圆膨胀增亮，松手自然回落 |
| **设置页顶部** | Oobe 环境渐变以 20 秒周期漂移呼吸，亮色与暗色主题均生效；离开设置页暂停渲染，返回后恢复；系统关闭动画时保持静态 |
| **扩展中心** | 导航玻璃层、顶部渐隐、动态模糊、折射、按压高光、阻尼拖拽、底栏按钮与边界滑动触感；不使用静态渐变、静态灰圆或缩放冒充玻璃 |

### 2. 扩展中心

- 分类标签、搜索、分组列表、开关、跳转与弹窗操作。
- 行级 `LazyColumn`、轻量分组行和自绘行箭头，滚动时只组合可见行。
- 完整 RTL：跟随应用内语言方向，阿拉伯语等 RTL 语言下返回键、列表文字、行尾箭头、分类标签与开关全部镜像。
- Android 12（API 31）及以上使用 Glasmio Compose 页面；低版本回退原生页面。

### 3. 本地增强与触感

- 本地关键词屏蔽，不依赖云端词库。
- 仅保留用户自行配置的代理，不内置默认代理。
- 扩展中心内提供消息、隐私、媒体、自动化、外观等分组开关（如快速转发前选择账号、消息管理中心、显示下载/上传速度、清除缓存等）。
- 全局语义化触感层：聊天列表拖到边界时提供「咔哒」轻触反馈，可在扩展中心关闭。

### 4. 隐私与精简

- 无自动加群 / 自动加频道逻辑。
- 无远程公告、直链更新、云端词库、内置代理或诈骗防护远程下发源。
- `API_ID`、`API_HASH` 与签名密钥通过 GitHub Secrets 在 CI 中临时注入，不写入仓库。

## 构建

GayGramPro **只通过 GitHub Actions 构建**，不在本地编译。

1. 打开仓库 **Actions → Android Build → Run workflow**。
2. 选择分支（当前开发分支为 `feat/agp9-upgrade`）。
3. 设置输入：
   - `task`：`assembleAfatDebug` 或 `assembleAfatRelease`
   - `abis`：默认 `arm64-v8a`
4. 构建结束后在运行页面的 **Artifacts** 中下载 APK。

需要在仓库 **Settings → Secrets and variables → Actions** 中配置：

`API_ID`、`API_HASH`、`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`

详细环境、模块与签名注入方式见 [`BUILDING.md`](BUILDING.md)。

## 项目结构

| 目录 / 文件 | 作用 |
| --- | --- |
| `TMessagesProj/` | 核心库、原生页面、液态玻璃与触感组件 |
| `TMessagesProj_App/` | 应用壳、`afat` flavor、包名与版本配置 |
| `glass-ui/` | Glasmio Compose 扩展中心（`minSdk 31`） |
| `icon/` | 应用图标与品牌资源 |
| `docs/` | 项目文档与素材 |
| `.github/workflows/android.yml` | `Android Build` 工作流 |

## 兼容性与质量记录

- 最低支持 Android 5.0（API 21）。
- Release 5.1.0 (7011) 实测扩展中心滚动：790 帧、Janky 1 帧（0.13%）、p50 15ms、p90 18ms、p95 20ms、p99 27ms、Missed Vsync 0。
- 已完成真机回归：开关按压/拖拽镜头、纵向滚动防误触、返回键高光、Oobe 亮/暗动态、亮暗主题切换、RTL 镜像、扩展中心玻璃层。
- Debug 冷启动首次滚动扩展中心可能短暂掉帧，属于 ART 解释执行 + JIT 预热，不是玻璃或布局问题。

## 许可证

本项目遵循 **GNU General Public License v2.0**，详见 [`LICENSE`](LICENSE)。

- 原始 Telegram Android 代码及相关修改的版权归其各自作者所有。
- 液态玻璃组件基于 `io.github.neoruaa.glasmio`（Glasmio `0.1.7`）。
