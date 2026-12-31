# 私人教练

「分析 → 计划 → 生成计划」使用现有的三阶 CFOP 摘要（v22）和训练卡片。Android 端保留首次计划的 100 次有效复原门槛。只有点击生成才发送摘要，结果保存在手机上。

Android 的 `-PpersonalCoach` 现在直接调用 DeepSeek，不依赖本服务。下面的部署说明仅用于单独运行此接口。

## 部署

1. 在仓库运行 `./gradlew :coach-server:installDist`（Windows 用 `gradlew.bat`）。把 `coach-server/build/install/coach-server` 部署到有 Java 17 或更新版本的主机。
2. 给服务设置环境变量 `DEEPSEEK_API_KEY`（密钥）、`DEEPSEEK_MODEL`（账号启用的模型 ID）和 `CUBENCH_COACH_DEVICE_ID`（为 API 调用方生成一个 UUID）。设备 ID 是这个私人接口的访问凭据，不要公开贴出。密钥和设备 ID 都不要进 Git 或 APK。
3. 启动 `bin/coach-server`（Windows 用 `bin/coach-server.bat`）。服务默认监听 `127.0.0.1:8080`，可用 `COACH_BIND` 和 `PORT` 修改。由 HTTPS 反向代理转发到此进程，`GET /healthz` 可查是否启动。不要把不加密的监听端口暴露到公网，也不要在代理日志里记录 `Coach-Id` 或请求正文。
4. 调用方通过 HTTPS 发起计划请求，在 `Coach-Id` 请求头传入第 2 步配置的 ID。

接口兼容现有的 `POST /v1/plan`。服务端只把摘要发给 DeepSeek，不转发设备 ID 或分组标识，不保存请求正文。返回前使用共享模型校验数字、Case 和训练规格。该模式不请求订阅、Beta、每日练习或提醒接口。
