# GayGramPro 构建说明

GayGramPro 只在 **GitHub Actions** 上构建，请勿在本地机器编译。

## 工作流

`.github/workflows/android.yml`（名称：`Android Build`）支持手动触发：

| 输入 | 说明 |
| --- | --- |
| `task` | Gradle 任务，默认 `assembleAfatDebug`；带 `:` 前缀视为完整任务名（如 `:glass-ui:assembleDebug`），否则自动加 `:TMessagesProj_App:` 前缀 |
| `abis` | 原生 ABI 列表，默认 `arm64-v8a`（第一轮只打 arm64 以缩短构建时间） |

常用任务：

| 任务 | 用途 |
| --- | --- |
| `assembleAfatDebug` | 生成可安装的 afat Debug APK |
| `assembleAfatRelease` | 生成签名 Release APK（R8 压缩） |
| `compileAfatDebugJavaWithJavac` | 仅验证 Java 编译（最快，用于快速定位编译错误） |
| `:glass-ui:assembleDebug` | 仅验证 Glasmio 液态玻璃模块 |

构建环境由工作流自动准备：JDK 21、Android SDK Platform 37.1 + 36、Build-Tools 36.0.0、NDK 27.1.12297006、CMake 3.22.1，Gradle 9.6.0 + AGP 9.4.1 + 内置 Kotlin。

## 模块与 SDK 版本

- `:TMessagesProj`：主库，`compileSdk 36` / `minSdk 21`（API 37 已移除旧 `FingerprintManager`，降一档保持兼容）
- `:TMessagesProj_App`：应用壳，`compileSdk 37.1` / `minSdk 21`，依赖 `:glass-ui`
- `:glass-ui`：Glasmio `0.1.7` 液态玻璃页面，`minSdk 31`，通过清单 `tools:overrideLibrary` 合并；仅 Android 12+ 在扩展中心显示入口
- 原生代码使用 NDK 27 + clang 集成汇编器（已移除 rlottie 的 `-fno-integrated-as`）

## 必需的 GitHub Secrets

在仓库 **Settings → Secrets and variables → Actions** 中配置：

| Secret | 说明 |
| --- | --- |
| `API_ID` | Telegram API ID（整数） |
| `API_HASH` | Telegram API Hash |
| `KEYSTORE_BASE64` | 签名 keystore 文件的 Base64 |
| `KEYSTORE_PASSWORD` | keystore 密码 |
| `KEY_ALIAS` | 签名密钥别名 |
| `KEY_PASSWORD` | 密钥密码 |

工作流会在构建前临时完成以下注入，相关文件已写入 `.gitignore`，不会进入版本库：

- `KEYSTORE_BASE64` → `TMessagesProj/config/release.keystore`
- `API_ID` / `API_HASH` → 替换 `TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java` 中对应两行
- `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` → 通过 Gradle 项目属性覆盖 `gradle.properties` 的默认签名配置

> google-services、华为 agcp 与 Crashlytics 插件已移除，不再需要 `google-services.json`。

## 应用信息

- 应用名：GayGramPro
- 包名：`org.gaygram.pro`
- 版本：`APP_VERSION_NAME` / `APP_VERSION_CODE` 位于 `gradle.properties`