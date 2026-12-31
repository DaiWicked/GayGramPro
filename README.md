<div align="center">

# ✈️ GayGramPro

**基于 Telegram Android 的第三方增强客户端 · 液态玻璃界面**  
**An independent, enhanced Telegram client for Android with Glasmio liquid glass**

[![License: GPL v2](https://img.shields.io/badge/License-GPL--2.0-blue.svg)](LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android-brightgreen)
![Package](https://img.shields.io/badge/Package-org.gaygram.pro-blue)
![Version](https://img.shields.io/badge/Version-5.1.0%20(7011)-orange)

[源码 / Source](https://github.com/DaiWicked/GayGramPro) · [版本发布 / Releases](https://github.com/DaiWicked/GayGramPro/releases) · [问题反馈 / Issues](https://github.com/DaiWicked/GayGramPro/issues)

</div>

---

## 项目简介

**GayGramPro** 是基于 Telegram Android 开源代码（GNU GPLv2）修改的独立第三方客户端，包名为 `org.gaygram.pro`，当前版本为 **5.1.0 (7011)**。

项目在保留原版聊天体验的基础上，接入 **Glasmio 液态玻璃**视觉与触感层，并整理扩展中心、本地关键词屏蔽、语义化触感反馈等本地增强能力，同时移除原项目中的远程下发源与内置代理。

> **非官方声明：** GayGramPro 不是 Telegram 官方应用，也不隶属于 Telegram。Telegram 名称及相关商标归其相应权利人所有。

## 版本与安装包

安装包统一发布在 [GitHub Releases](https://github.com/DaiWicked/GayGramPro/releases) 页面：

| 构建类型 | 特点 | 适用场景 |
| --- | --- | --- |
| **Release** | R8 压缩、非 debuggable；隐藏调试用「液态玻璃实验室」入口；滚动与冷启动性能最佳 | 日常使用、分发 |
| **Debug** | 可调试；保留「液态玻璃实验室」入口；便于验证新效果与排查问题 | 开发、真机回归 |

- 两个包使用**相同签名、相同包名、相同 versionCode（7011）**，可以直接通过 `adb install -r` 或系统安装器互相覆盖并保留数据。
- Debug 包首次冷启动进入扩展中心时，可能因 ART 解释执行与 JIT 预热出现短暂掉帧；热态与 Release 包均流畅。

## 核心特性

### Glasmio 液态玻璃

- **开关镜头**：开关仅在按压或横向拖拽时显示真实背景采样镜头，带有放大、折射、高光与松手回弹；纵向滚动不会误触，列表回收重绑后不残留镜头，未按压时保持原版实色外观。
- **返回键**：原生设置页返回键使用真实页面背景采样与 Glasmio 按压高光，按下时玻璃圆膨胀增亮，松手自然回落。
- **Oobe 环境渐变**：设置页顶部使用动态漂移的 Oobe 渐变背景，亮色与暗色主题均生效；离开页面自动暂停渲染，返回后恢复。
- **扩展中心玻璃层**：保留动态模糊、折射、渐隐、按压高光、阻尼拖拽、底栏按钮与边界滑动触感；行级懒加载与轻量行组件优化滚动性能，不使用静态渐变或静态灰圆冒充玻璃效果。

### 扩展中心与本地增强

- **扩展中心**：分类与搜索、开关/跳转/弹窗等扩展管理入口；Android 12（API 31）及以上使用 Glasmio Compose 页面，低版本回退原生页面。
- **RTL 适配**：扩展中心跟随应用内语言方向，阿拉伯语等 RTL 语言下整页镜像（返回键、列表、箭头、分类标签、开关均正确布局）。
- **消息与效率**：本地关键词屏蔽、扩展中心分组管理、消息与下载相关增强开关。
- **触感反馈**：全局语义化触感层；聊天列表拖到边界时提供「咔哒」轻触反馈，可在扩展中心关闭。

### 隐私与精简

- 不包含自动加群 / 自动加入频道逻辑
- 不包含远程公告、直链更新、云端关键词词库、内置代理或诈骗防护远程源
- 仅保留用户自行配置的代理设置与本地关键词屏蔽
- API 凭据、签名密钥均由 GitHub Secrets 在 CI 中临时注入，不进入仓库

## 构建

项目**只通过 GitHub Actions 构建**，不在本地编译。

1. 打开仓库 **Actions → Android Build → Run workflow**
2. 选择分支（当前开发分支为 `feat/agp9-upgrade`）
3. 填写构建输入：
   - `task`：`assembleAfatDebug`（Debug APK）或 `assembleAfatRelease`（Release APK）
   - `abis`：默认 `arm64-v8a`
4. 构建完成后在运行页面下载 **Artifacts** 中的 APK

必需的 Secrets：`API_ID`、`API_HASH`、`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`。无需 `google-services.json`。

详细构建说明、模块与 SDK 版本见 [`BUILDING.md`](BUILDING.md)。

## 项目结构

| 路径 | 说明 |
| --- | --- |
| `TMessagesProj/` | Telegram 核心库、原生页面、液态玻璃与触感组件 |
| `TMessagesProj_App/` | 应用壳、包名、版本号与签名配置（`afat` flavor） |
| `glass-ui/` | Glasmio Compose 扩展中心（`minSdk 31`） |
| `icon/` | 应用图标与品牌素材 |
| `.github/workflows/android.yml` | GitHub Actions 构建工作流（`Android Build`） |

## 兼容性与已知说明

- 最低支持 Android 5.0（API 21）；Glasmio Compose 扩展中心仅 Android 12（API 31）及以上启用，低版本回退原生页面。
- 系统关闭动画时，设置页 Oobe 环境渐变保持静态。
- Debug 包冷启动首次滚动扩展中心可能短暂掉帧，属于 ART 解释执行 + JIT 预热行为，不是玻璃效果或布局问题。
- 目前已完成亮/暗主题、RTL、开关镜头、返回键高光、Oobe 动态渐变与滚动性能的真机回归。

## 许可证与致谢

本项目遵循 **GNU General Public License v2.0**，详见 [`LICENSE`](LICENSE)。

- 原始 Telegram Android 代码及相关修改的版权归其各自作者所有。
- 液态玻璃组件基于 `io.github.neoruaa.glasmio`（Glasmio `0.1.7`）。
