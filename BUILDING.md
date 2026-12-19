# GayGramPro 构建说明

GayGramPro 只在 **GitHub Actions** 上构建，请勿在本地机器编译。

## 工作流

`.github/workflows/android.yml`（名称：`Android Build`）支持手动触发，任务选项：

| 任务 | 用途 |
| --- | --- |
| `assembleAfatDebug` | 生成可安装的 afat Debug APK |
| `assembleAfatRelease` | 生成签名 Release APK（R8 压缩） |
| `compileAfatDebugJavaWithJavac` | 仅验证 Java 编译（最快，用于快速定位编译错误） |

构建环境由工作流自动准备：JDK 17、Android SDK Platform 35、Build-Tools 35.0.0、NDK 21.4.7075529、CMake 3.10.2.4988404。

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