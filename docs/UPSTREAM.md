# 上游基线

采用 [OhMyMeme-Android dev](https://github.com/OhMyMeme/OhMyMeme-Android/tree/f9a283aa1d55fd0735207d0ce80841a362c481dc) 的 `f9a283aa1d55fd0735207d0ce80841a362c481dc`。最新稳定版 [0.7.0](https://github.com/OhMyMeme/OhMyMeme-Android/releases/tag/0.7.0) 与 main 指向 `3feb91609b7ce6649ee3f6f6fe476ef197dcf82a`。dev 保留近期缩略图、存储迁移与构建修复。上游 Issue #8 请求悬浮窗，#11 报告同步分组重复，需实机回归。

| 候选项目 | 公开仓库状态（2026-12-09） | 复用结论 |
| --- | --- | --- |
| [SuzuEmojy_Android](https://github.com/IxinorTyan/SuzuEmojy_Android) | GPL-3.0，最近推送 2026-12-08，未归档 | 参考图片输入法的交互 |
| [MemeMeowIME](https://github.com/MemeMeow-Studio/MemeMeowIME) | GPL-3.0，最近推送 2025-05-30，未归档 | 可参考输入法设计，目标应用支持仍需实测 |
| [mako_meme](https://github.com/NetheritePickaxe/mako_meme) | 公开仓库，最近推送 2026-09-05，API 未识别许可证 | 暂不引入实现 |

当前变更未复用候选项目源码。未经修改的上游本机构建先后遇到 Gradle 缓存写入限制、外网 DNS 及 Gradle 9.1 下载超时。
