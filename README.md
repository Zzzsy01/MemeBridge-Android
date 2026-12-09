# MemeBridge Android

MemeBridge 是 OhMyMeme 的非官方衍生项目。它将自己保存的静态图片及 GIF、WebP 动图放入一个本地表情库，支持搜索、标签、分组、收藏和最近使用。Android 9（API 28）起可安装。

- **快捷收藏**。在来源应用选择分享图片，点「收藏到 MemeBridge」。支持单张和批量分享，显示新增、重复、跳过和失败数量。来源应用只分享链接时，可先在其客户端保存图片，再从 MemeBridge 的相册或文件入口选取。
- **跨应用使用**。点击表情打开系统分享，支持分屏拖拽的目标可接收拖入的图片。Android 10 起可从卡片菜单把原文件导出至相册的 MemeBridge 文件夹。下拉快捷设置，编辑并添加 MemeBridge 磁贴，可直接打开表情库。
- **同步**。在桌面设置开启局域网互联，手机扫码配对。也可沿用 USB 或 FTP、WebDAV、S3、R2 同步。迁移前在原应用导出 ZIP，再在 MemeBridge 空库恢复。

[下载与安装](https://github.com/Zzzsy01/MemeBridge-Android/releases) · [桌面端](https://github.com/Zzzsy01/MemeBridge) · [四平台兼容性与验收](docs/COMPATIBILITY.md) · [开发路线](docs/ROADMAP.md)

在手机打开下载的 APK，按系统提示仅为当前安装来源开启安装权限。Android 项目使用 Gradle Wrapper、JDK 17+ 和 Android SDK 36。Windows 下执行 `gradlew.bat :app:assembleDebug`，其他平台执行 `./gradlew :app:assembleDebug`，APK 位于 `app/build/outputs/apk/debug/`。正式签名见 [贡献指南](CONTRIBUTING.md)。

单个文件上限 20 MiB，任一边长上限 2560 px。小黑盒和抖音评论中的表情能否导出取决于客户端提供的分享或保存入口。系统分享、拖放和相册发送的接收行为见兼容表。

基于 [OhMyMeme-Android](https://github.com/OhMyMeme/OhMyMeme-Android)，感谢上游作者及贡献者。保留 [GPL-3.0](LICENSE) 和上游提交历史。
