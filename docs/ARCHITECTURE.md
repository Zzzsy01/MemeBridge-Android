# Android 架构

Kotlin、AppCompat、RecyclerView 构成主界面，MemeDb 使用 SQLite WAL。原图按 SHA-256 进入 cache，缩略图以完整 SHA-256 命名。StoragePaths 和 StorFile 兼容应用目录与用户选定的 SAF 目录。分组、标签、收藏和最近使用存于现有关系表。

ShareImportActivity 在收到系统授予的 Content URI 后复用 MemeImporter，在后台写现有文件库。普通 GIF、WebP 使用原始字节。上游 STG3 GIF 的还原逻辑继续生效。相册导出通过 MediaStore 复制已有文件，原库记录不变。

CloudSync 沿用 FTP、S3、R2、WebDAV 与 meme-index.json。LanClient 保留局域网和 USB 的配对、连接与加密传输。
