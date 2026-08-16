# IdeaMemo (Note)

IdeaMemo 是一个基于 **Jetpack Compose** 的 Android 轻量级卡片便签应用（模块 `:app`，包名
`com.ldlywt.note`）。技术栈：Compose + Material3、Hilt（依赖注入）、Room（本地数据库）、
KSP（注解处理）、Paging、WorkManager、Ktor/OkHttp/Retrofit（WebDAV / 坚果云同步）。
数据默认存本地数据库，可选上传到用户自有的 WebDAV 私有云。

## 常用命令

均从仓库根目录运行（若 `./gradlew` 报 `Permission denied`，改用 `sh ./gradlew` 或先 `chmod +x gradlew`）：

- 构建 Debug APK：`./gradlew assembleDebug` → 产物 `app/build/outputs/apk/debug/IdeaMemo-debug-2.6.2.apk`
- Lint 检查：`./gradlew lintDebug`（`app/build.gradle.kts` 中 `abortOnError=false`，报告在 `app/build/reports/lint-results-debug.html`）
- 单元测试：`./gradlew testDebugUnitTest`（当前仓库**无**单元测试源，任务为 `NO-SOURCE`）
- Release 构建需要签名密钥库，见下文 `local.properties` 说明。

## Cursor Cloud specific instructions

以下为在云端（Firecracker 微虚拟机）中开发本项目时**不显而易见**的关键事项。基础依赖（Android SDK、
JBR SDK、Gradle 用户级配置等）已由环境 update 脚本 / 快照准备好，无需重复安装。

- **必须使用 JetBrains vendor 的 JDK 21**：`gradle/gradle-daemon-jvm.properties` 强制要求
  `toolchainVendor=jetbrains, toolchainVersion=21`。系统自带的 Ubuntu OpenJDK 21 **不满足** vendor 要求。
  已安装 **JBR SDK 21** 到 `~/.jdks/jbrsdk-*`，并通过 `~/.gradle/gradle.properties` 的
  `org.gradle.java.installations.paths` 注册给 Gradle 自动发现。
  注意必须是 **jbrsdk**（完整 SDK，含 `jlink`），而不是仅运行时的 `jbr`——AGP 的 `JdkImageTransform`
  需要 `jlink` 来生成 core-for-system-modules，否则构建报 `jlink executable ... does not exist`。
- **aliyun 镜像源在云端不可靠**：`settings.gradle.kts` 把 `maven.aliyun.com` 列为首选源，但该镜像在本
  环境常返回 502，且会中断 Gradle 的依赖/插件解析（例如 KSP 插件解析失败）。已通过用户级
  `~/.gradle/init.gradle` 在 `settingsEvaluated` 阶段移除所有 aliyun 仓库，保留 Google / MavenCentral /
  jitpack / Gradle Plugin Portal。此为用户级配置，未修改仓库代码。请勿删除该 init 脚本。
- **`local.properties` 必须存在**：`app/build.gradle.kts` 的 `signingConfigs.release` 在**配置阶段**就会
  读取根目录 `local.properties`（`project.rootProject.file("local.properties").inputStream()`）。即使只构建
  debug，缺少该文件也会导致配置失败。该文件被 gitignore。update 脚本会自动写入 `sdk.dir=$HOME/android-sdk`。
  仅 Release 签名需要额外的 `key.file` / `keyAlias` / `keyPassword` / `storePassword` 字段（debug 构建不需要）。
- **无法在云端运行 Android 模拟器 / 无法端到端运行应用**：Cloud Agent 运行在 Firecracker 嵌套虚拟化中。
  官方 Android 模拟器只支持与宿主架构一致的镜像（x86_64），而 x86_64 系统镜像要求 KVM 硬件加速；在本嵌套
  环境中 guest 内核一启动即挂起（qemu CPU 占用趋近于 0、`sys.boot_completed` 永远为空、`-show-kernel` 无内核
  输出）。跨架构的 arm64 镜像则被模拟器直接拒绝（`Avd's CPU Architecture 'arm64' is not supported ... on
  x86_64 host`）。因此本环境只能构建/静态检查，**运行/交互式验证需真机或非嵌套的 KVM 主机**（如本地 Android
  Studio 连接真机/模拟器）。相应地，模拟器与系统镜像未装入快照。
- 环境变量：`ANDROID_HOME` / `ANDROID_SDK_ROOT` 及 SDK 的 `PATH` 已写入 `~/.bashrc`（交互式 shell 生效）。
  非交互式的 Gradle 调用通过 `local.properties` 定位 SDK，不依赖该环境变量。
