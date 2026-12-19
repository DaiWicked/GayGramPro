<div align="center">

# ✈️ GayGramPro

**基于 Telegram Android 的开源第三方增强客户端**  
**An independent, enhanced Telegram client for Android**

[![License: GPL v2](https://img.shields.io/badge/License-GPL--2.0-blue.svg)](LICENSE)
![Platform](https://img.shields.io/badge/Platform-Android-brightgreen)
![Package](https://img.shields.io/badge/Package-org.gaygram.pro-blue)

[源码 / Source](https://github.com/DaiWicked/GayGramPro) · [版本发布 / Releases](https://github.com/DaiWicked/GayGramPro/releases) · [问题反馈 / Issues](https://github.com/DaiWicked/GayGramPro/issues)

</div>

---

## 项目简介

**GayGramPro** 是基于 Telegram Android 开源代码（GPLv2）修改的独立第三方客户端，保留扩展中心、本地关键词屏蔽等实用能力，并加入触感反馈层。

> **非官方声明：** GayGramPro 不是 Telegram 官方应用，也不隶属于 Telegram。Telegram 名称及相关商标归其相应权利人所有。

## 功能概览

| 分类 | 主要能力 |
| --- | --- |
| 💬 消息与聊天 | 消息管理、历史定位、本地关键词屏蔽、快捷操作 |
| 🎨 个性与效率 | 扩展中心、设置搜索、内置主题、下载速度悬浮窗 |
| 👆 触感反馈 | 全局语义化触感层；聊天列表拖到边界时「咔哒」轻触反馈（可在扩展中心关闭） |
| 🌐 网络与代理 | 仅保留用户自行配置的代理，不包含任何内置代理或远程下发源 |

## 构建

项目**只通过 GitHub Actions 构建**，不在本地编译。手动触发 `Android Build` 工作流即可生成 APK：

1. 打开仓库 **Actions → Android Build → Run workflow**
2. 选择分支 `main` 与构建任务（`assembleAfatDebug` 或 `assembleAfatRelease`）
3. 构建完成后在运行页面的 **Artifacts** 下载 APK

详细说明、所需 Secrets 与签名/API 凭据注入方式见 [`BUILDING.md`](BUILDING.md)。

## 隐私与合规

- 不包含自动加群 / 自动加入频道逻辑
- 不包含远程公告、直链更新、云端关键词词库、内置代理或诈骗防护远程源
- API 凭据、签名密钥与 `google-services.json` 均由 GitHub Secrets 在 CI 中注入，不进入仓库

## 许可证

本项目遵循 **GNU General Public License v2.0**，详见 [`LICENSE`](LICENSE)。原始 Telegram Android 代码及相关修改的版权归其各自作者所有。