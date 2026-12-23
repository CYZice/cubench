# 在 GitHub 发布 Cubench

手机安装一次 GitHub 渠道 APK 后，可从 **侧边栏 → 关于与更新 → 检查更新** 查看新版本，也可从 **设置 → 检查更新** 进入。Cubench 只检查 [CYZice/cubench 的最新正式 Release](https://github.com/CYZice/cubench/releases/latest)，不检查代码提交、草稿或预发布版本。

## 第一次：准备正式签名

选定一个长期保存的 Android 发布密钥。以后覆盖安装都要用同一密钥；备份密钥库和密码，不要上传到 GitHub。将以下两项配置在 Git 忽略的项目根目录 `local.properties` 中（路径可用正斜杠），或用对应的环境变量：

| `local.properties` | 环境变量 |
| --- | --- |
| `release.storeFile` | `CUBENCH_STORE_FILE` |
| `release.keyAlias` | `CUBENCH_KEY_ALIAS` |
| `release.storePassword` | `CUBENCH_STORE_PASSWORD` |
| `release.keyPassword` | `CUBENCH_KEY_PASSWORD` |

如果手机上装的是调试版或签名不同的版本，先在旧版导出完整备份，再安装 GitHub 版并恢复。后续 GitHub 版可以直接覆盖安装，无需反复迁移。

## 每次发版

1. 在 `nanotimer/build.gradle` 提高 `versionCode`，在 `gradle.properties` 更新 `cubenchVersion`。提交这一版要发布的代码，并推送到 `origin`（`CYZice/cubench`）。
2. 在仓库根目录运行：

   ```powershell
   .\tools\build-github-apk.ps1
   ```

   脚本生成已签名的 GitHub 渠道包 `build/github-release/Cubench-<versionCode>.apk`，输出要用的 tag 和文件路径。不要改 APK 文件名，App 用其中的数字比较版本。
   如果这台机器无法下载项目要求的 Gradle，脚本也接受 `-Gradle` 指向同版本已安装的 `gradle.bat`。
3. 在你的 GitHub 仓库打开 **Releases → Draft a new release**。使用脚本给出的 tag（如 `v2.2.3`），让 tag 指向刚推送的发版提交。填写更新说明，只附上这一次生成的一个 APK，勾选 **Set as the latest release**，不要勾选 **pre-release**，然后发布。
4. 在一台装着上个 GitHub 版本的设备检查更新。点 **下载 APK**，从浏览器下载后打开文件，由 Android 确认覆盖安装。首次从所用浏览器安装时，Android 可能会要求允许此来源安装应用。

普通调试包和 Play 构建不显示 GitHub 更新入口。GitHub 渠道包默认不启用在线教练；计时、智能魔方和本地分析照常使用。

## 在 GitHub APK 接入教练

先在项目根目录的 `local.properties` 设置 `coach.url`，指向你有权限使用的 HTTPS 教练后端。服务接收客户端的 `POST /v1/plan` 并返回训练计划；按日练习等能力由对应的服务接口提供。`CoachPayload` 和 `CoachPlan` 定义数据格式，`CoachClient` 定义 Android 端的请求。

使用 `tools/build-github-apk.ps1 -GradleArgs '-PgithubCoach'` 构建。GitHub APK 只包含服务地址，不包含 `coach.token`。由服务端授权设备，或在 App 内兑换后端签发的访问码。

手机直连的手动教练用 `tools/build-github-apk.ps1 -GradleArgs '-PpersonalCoach'` 构建，无需配置教练服务。首次使用时在「分析 → 计划」填写 DeepSeek API 密钥。

只有点击「生成计划」或「更新计划」才向 DeepSeek 发送复原统计。首次需要当前分组有 100 次有效 CFOP 复原；后续按原版的一周、至少 25 次新复原和 15 分钟休息窗口判断。常驻专项、每日练习和进度在手机上计算，不需要密钥或网络；每日练习随写好的计划显示。
