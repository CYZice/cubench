# 在 GitHub 发布 Cubench

手机安装一次 GitHub 渠道 APK 后，以后打开 **设置 → 检查更新** 就能看到新版本。Cubench 只检查 [CYZice/cubench 的最新正式 Release](https://github.com/CYZice/cubench/releases/latest)，不检查代码提交、草稿或预发布版本。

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
4. 在一台装着上个 GitHub 版本的设备打开 **设置 → 检查更新**。点 **下载 APK**，从浏览器下载后打开文件，由 Android 确认覆盖安装。首次从所用浏览器安装时，Android 可能会要求允许此来源安装应用。

普通调试包和 Play 构建不显示 GitHub 更新入口。GitHub 渠道包不携带本机 Coach 服务地址、访问令牌或测试购买开关；计时、智能魔方和本地数据功能照常使用。
