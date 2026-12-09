# 开发与签名

使用 JDK 17+、Android SDK 36 和仓库内 Gradle Wrapper。提交前执行 `./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest`。Windows 下使用 `gradlew.bat`。连接设备后可执行 `./gradlew :app:connectedDebugAndroidTest`。

Debug 由构建环境的标准 Android Debug 密钥签名。不同环境生成的测试 APK 可能使用不同证书。替换不同证书的 APK 前，先从设置导出 ZIP 备份。

正式发布应长期保管独立签名文件。在本机使用仓库外的 JKS，并通过环境变量或忽略的 `keystore.properties` 配置 `KEYSTORE_PATH`、`KEYSTORE_STORE_PASSWORD`、`KEYSTORE_KEY_ALIAS` 和 `KEYSTORE_KEY_PASSWORD`，再执行 `./gradlew :app:assembleRelease`。CI 的 Android Release signing 工作流从仓库 Secrets 读取 `SIGNING_KEYSTORE_BASE64`、`SIGNING_STORE_PASSWORD`、`SIGNING_KEY_ALIAS` 和 `SIGNING_KEY_PASSWORD`。

[上游记录](docs/UPSTREAM.md) · [设计决策](docs/DECISIONS.md) · [架构](docs/ARCHITECTURE.md)

模拟器可通过 Android emulator smoke test 工作流运行，也可在本机启动 API 29 以上的模拟器后运行 `./gradlew :app:connectedDebugAndroidTest`。测试覆盖安装标识、单张及批量分享、原始 GIF 和哈希去重。
