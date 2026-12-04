# XPlayer

[English](README.en.md) | 简体中文

> 源码与问题反馈：[GitHub](https://github.com/Xerome/xplayer) · [Gitee](https://gitee.com/Xerome/xplayer)

一个**完全离线**的本地音视频播放器，基于 [mpv](https://mpv.io/) 内核。

- 无网络权限，不联网上报任何数据
- 无广告、无内购、无账号体系
- 媒体库直接扫描本机文件，不上传、不索引到云端

## 功能

| 模块 | 说明 |
|---|---|
| 全部媒体 | 扫描设备上的音视频，按文件名自动识别剧集分组；单集与多集统一版式 |
| 观看记录 | 记录播放进度与百分比，文件已删除的记录自动隐藏 |
| 剧集详情 | 点开剧集进入分集列表，点某一集直接播放 |
| 播放 | libmpv 内核，支持硬件解码、字幕、音轨切换、倍速、画面比例等 |
| 自定义按钮 | 可在播放器内执行 lua 脚本，绑定到自定义按钮上 |
| 界面语言 | 简体中文与 English，首次启动跟随系统语言，可在设置内随时切换 |

### 媒体库的识别规则

- 剧集只按**文件名**分组，不依赖目录结构或缓存路径。
- 去掉集数标记后**前缀相同**且集数连续，才视为同一部剧（因此「三体」与「三体2」会合并）。
- 集数标记支持 `第N集 / 第N话 / 第N期 / 第N篇 / 第N幕 / 第N回 / 第N部 / 第N卷`、`SxxExx`、`EP01`、
  `Part N / Vol N / Chapter N`，以及文件名尾部的数字。
- 画质与版本标签（`1080p`、`高清`、`中文字幕`、`修复版` 等）视为噪声剥离。
- 至少两个不同集号才成立为剧集，否则回落到散件；剧集内的文件不会再出现在「全部媒体」里重复展示。

### 界面语言

- 只提供**简体中文**和 **English** 两种。
- 首次安装未做选择时跟随系统语言：中文系统显示中文，其他语言系统一律显示英文。
- 选择入口：**设置 → 语言**（设置页第一项）。已选语言会覆盖系统语言。
- 实现基于 AndroidX AppCompat 的 per-app language：选择会持久化，切换后当前界面立即重建；
  Android 13 及以上还会同步到系统的「应用语言」设置，两个入口始终一致。
- 字符串资源由 `values/`（英文）与 `values-zh-rCN/`（简体中文）提供，
  `res/xml/locales_config.xml` 声明支持的语言列表。

## 构建

环境要求：JDK 21、Android SDK（compileSdk 37）、Gradle Wrapper。

```bash
./gradlew :app:assembleRelease
```

产物在 `app/build/outputs/apk/release/`，按 ABI 分包：

```
xplayer-arm64-v8a-release.apk      # 主流手机
xplayer-armeabi-v7a-release.apk    # 老旧 32 位设备
xplayer-universal-release.apk      # 全架构通用
xplayer-x86-release.apk
xplayer-x86_64-release.apk
```

调试包用 `./gradlew :app:assembleDebug`，包名为 `xplayer.xerome.xr.debug`，可与正式包共存。

> release 构建开启了 R8 代码压缩与混淆。若某个问题只在 release 包出现，先用 debug 包对照，
> 通常能区分是代码被裁剪、还是业务逻辑本身的问题。

静态检查：

```bash
./gradlew :app:detekt
```

### 签名

release 与 debug 使用同一把 debug keystore，因此两者可以互相覆盖安装。
如需换成自己的密钥，在 `keystore.properties` 里填好路径与口令即可：

```properties
storeFile=keystore/xplayer-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

`keystore.properties` 与 `keystore/` 已加入 `.gitignore`，不会进入版本库。

> 换密钥后无法覆盖安装旧版本（签名不一致），需要先卸载。

## 应用图标

图标素材放在 `app/src/main/`：

- `xplayer.svg` — 矢量源文件（48×48 viewBox，线性描边）
- `xplayer.png` — 200×200 位图源，供旧版图标缩放使用

图标由三层构成：

| 层 | 位置 | 说明 |
|---|---|---|
| 自适应前景 / 单色层 | `res/drawable/ic_launcher_foreground*.xml` | 手写 VectorDrawable，任意密度都锐利 |
| 旧版方形 / 圆形 | `res/mipmap-*/ic_launcher*.webp` | 位图，API 24–25 使用 |
| 底色 | `res/values/ic_launcher_background.xml` | 白色，因为图形本身是深灰描边 |

位图部分由脚本生成（需要 Pillow）：

```bash
python tools/icon/make_icons.py \
  --master app/src/main/xplayer.png \
  --res app/src/main/res \
  --app app/src/main \
  --preview icon-preview.png
```

修改图形时，`xplayer.svg`、两个 VectorDrawable 与 `xplayer.png` 需要一起更新，再重跑脚本生成位图。

## 权限

| 权限 | 用途 |
|---|---|
| `READ_MEDIA_VIDEO` / `READ_MEDIA_AUDIO` | 读取本机媒体文件（Android 13+） |
| `READ_MEDIA_VISUAL_USER_SELECTED` | Android 14+ 的「仅允许部分照片和视频」 |
| `READ_EXTERNAL_STORAGE` | Android 12 及以下读取外部存储 |

不申请网络权限，不申请存储写入权限。

## 代码结构

```
app/src/main/java/xplayer/xerome/xr/
├── database/        Room 数据库、DAO、仓储实现
├── di/              依赖注入容器
├── domain/          仓储接口
├── preferences/     偏好定义与存储
├── presentation/    可复用的 Compose 界面、崩溃页
└── ui/
    ├── home/        全部媒体 / 观看记录 / 剧集详情
    ├── player/      libmpv 播放页与控制层
    ├── preferences/ 设置页，含语言切换（AppLanguage）
    └── theme/       主题与深色模式
```

## 致谢

- mpvKt —— 本项目基于其二次开发。XPlayer 重构了包名、界面、媒体库分组与本地化，
  并按 Apache 2.0 保留原始许可与署名
- [mpv](https://mpv.io/) —— 播放器内核
- [mpv-android](https://github.com/abdallahmehiz/mpv-android/) —— mpv 的 Android JNI 绑定
- [aboutLibraries](https://github.com/mikepenz/AboutLibraries) —— 开源许可展示

应用内「设置 → 关于 → 开源库」中保留了各依赖库的许可证全文。

## 许可证

[Apache License 2.0](LICENSE)
