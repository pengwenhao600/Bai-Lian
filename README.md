# 百练（Bai-Lian）

社区单文件 JSON 卡片式英语学习应用，支持倾斜卡片滑动选课、全屏展开精讲、语法点击解析、TTS 朗读、随堂测验与学习打卡。

## 构建

**前置要求：** [Android Studio](https://developer.android.com/studio) 或 Android SDK

1. 用 Android Studio 打开本目录
2. 等待 Gradle 同步完成
3. 运行应用至模拟器或真机

### 命令行构建

```bash
./gradlew assembleRelease
```

产物位于 `app/build/outputs/apk/release/`。

## 社区课程

社区课程以单文件 JSON 形式维护在本仓库的 [`courses/`](./courses) 目录下。贡献者通过 PR 修改 `courses/` 内的课程文件，合并后由 CI 自动构建发布。应用内置的默认订阅链接指向本仓库的课程目录，无需在应用内配置。

## 玻璃效果（Glasmio）

底栏「玻璃」样式与各页面顶部的圆形/胶囊按钮使用 [Glasmio](https://github.com/NEORUAA/Glasmio)（`io.github.neoruaa.glasmio:*:0.1.0`）的 `GlassSurface` 与 Regular Small 导航材质，比之前的 Kyant 透镜更薄。所有 Glasmio 调用集中在 `ui/glasmio/GlasmioBridge.kt` 与 `ui/glass/GlassDock.kt`。Glasmio 要求 Android 13（API 33）及以上，因此 `minSdk` 为 33。

## 技术栈

- Kotlin + Jetpack Compose
- Room（本地课程 / 进度持久化）
- Moshi（JSON 解析）
- 系统 TTS（英语朗读）