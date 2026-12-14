# Publishing

This file is the release checklist for ListPulse 1.0.0.

## Release artifact

Build with:

```powershell
$env:JAVA_HOME='C:\Program Files\Zulu\zulu-17'
.\gradlew.bat clean build
```

Upload this file as the release asset:

```text
build/libs/ListPulse-Forge-1.20.1-1.0.0.jar
```

The same jar is copied to the project root for convenience, but the canonical
output is `build/libs/`.

## Files to upload to the source repository

Commit these source and documentation files to GitHub:

```text
src/
gradle/wrapper/gradle-wrapper.jar
gradle/wrapper/gradle-wrapper.properties
gradlew
gradlew.bat
build.gradle
gradle.properties
settings.gradle
README.md
CHANGELOG.md
PUBLISHING.md
LICENSE
LICENSE-FORGE.txt
CREDITS.txt
.gitignore
.gitattributes
```

`gradle-wrapper.jar` is a small binary launcher and should be committed so
other people can run `gradlew` without installing a matching Gradle version.

## Files not to upload

Do not commit or upload these local test/build artifacts:

```text
build/
run/
.gradle/
.analysis/
*.jar.old
*TEMPscoreboard.txt
*TEMPserverscoreboard.txt
ListPulse-Forge-*.jar
```

The jar is a release asset, not source. `.gitignore` already excludes these
paths. Local worlds, logs, player preferences and admin files must not be
published.

## GitHub Release

Create a release such as:

```text
Tag: v1.0.0
Title: ListPulse 1.0.0
Asset: ListPulse-Forge-1.20.1-1.0.0.jar
```

Use the `1.0.0` section of `CHANGELOG.md` as the release notes. GitHub can also
generate a source ZIP automatically; that ZIP should contain the source files
listed above, not `build/`, `run/` or local test data.

## Modrinth / CurseForge

Use these fields:

```text
Name: ListPulse / 列表脉搏
Version: 1.0.0
Minecraft: 1.20.1
Loader: Forge
Environment: Server required; client optional
File: ListPulse-Forge-1.20.1-1.0.0.jar
Source: https://github.com/LiuLiu-QAQ/ListPulse
Issues: https://github.com/LiuLiu-QAQ/ListPulse/issues
```

Suggested short description:

```text
Server-side Tab metrics, active ping sync and a clean-room player leaderboard
rendered as a vanilla sidebar. The client install is optional and adds numeric
ping plus a settings screen.
```

Do not upload the FZ data pack, the old `listpulse-1.0.0.jar.old`, BetterPingDisplay,
or any local `config/` and `run/` folders. ListPulse is a standalone mod; FZ is
not bundled and must not be loaded alongside its sidebar.

## Pre-release checklist

- [ ] `gradle.properties` version is `1.0.0`.
- [ ] `CHANGELOG.md` has the matching release section.
- [ ] `README.md` installation and command names are current.
- [ ] `clean build` succeeds.
- [ ] `build/libs/ListPulse-Forge-1.20.1-1.0.0.jar` exists.
- [ ] Server-only launch reaches `Done` without exceptions.
- [ ] Client-only launch works and the Mods list shows the config screen.
- [ ] A vanilla client can join the server (`IGNORE_SERVER_VERSION`).
- [ ] Leaderboard data persists after `/save-all` and restart.
- [ ] FZ is not loaded together with ListPulse's sidebar.
- [ ] License decision is final (`LICENSE` currently says All Rights Reserved).

## Release notes template

```markdown
## ListPulse 1.0.0

Forge 1.20.1 server-side Tab metrics, active latency sync and a clean-room
player leaderboard.

### Highlights

- Tab footer: TPS, MSPT, memory, players and uptime.
- Right-side vanilla sidebar leaderboard, styled and positioned like FZ.
- Ten player boards plus an aggregate total board.
- Flight, walk/riding, damage, death, mining, fishing, kill, placement and trade
  statistics.
- Fake-player filtering and one-time FZ scoreboard import.
- Optional client install: numeric ping and settings screen.

### Install

Put `ListPulse-Forge-1.20.1-1.0.0.jar` in the server `mods` folder.
The same jar is optional on the client.

### Notes

- Do not run the FZ sidebar and ListPulse's sidebar at the same time.
- Numeric ping text requires the ListPulse client; vanilla clients see bars.
- Leaderboard data is stored in the world save.
```

---

# 发布指南（中文翻译）

本文是 ListPulse 1.0.0 的发布检查清单。

## 发布产物

构建：

```powershell
$env:JAVA_HOME='C:\Program Files\Zulu\zulu-17'
.\gradlew.bat clean build
```

作为 Release 附件上传：

```text
build/libs/ListPulse-Forge-1.20.1-1.0.0.jar
```

项目根目录的同名 jar 只是为了方便取用，正式产物以 `build/libs/` 为准。

## 源码仓库需要上传的文件

提交到 GitHub：

```text
src/
gradle/wrapper/gradle-wrapper.jar
gradle/wrapper/gradle-wrapper.properties
gradlew
gradlew.bat
build.gradle
gradle.properties
settings.gradle
README.md
CHANGELOG.md
PUBLISHING.md
LICENSE
LICENSE-FORGE.txt
CREDITS.txt
.gitignore
.gitattributes
```

`gradle-wrapper.jar` 是小型启动器二进制，应该提交，方便其他人直接运行
`gradlew`，不需要额外安装对应版本的 Gradle。

## 不要上传的文件

不要提交或上传这些本地测试/构建产物：

```text
build/
run/
.gradle/
.analysis/
*.jar.old
*TEMPscoreboard.txt
*TEMPserverscoreboard.txt
ListPulse-Forge-*.jar
```

jar 是 Release 附件，不是源码。`.gitignore` 已经排除了这些路径。本地世界、日志、
玩家偏好和管理员名单都不要发布。

## GitHub Release

建议创建：

```text
Tag: v1.0.0
Title: ListPulse 1.0.0
Asset: ListPulse-Forge-1.20.1-1.0.0.jar
```

Release Notes 直接使用 `CHANGELOG.md` 的 `1.0.0` 部分。GitHub 也可以自动生成
源码 ZIP；该 ZIP 应只包含上面的源码文件，不应包含 `build/`、`run/` 或本地测试数据。

## Modrinth / CurseForge

使用以下字段：

```text
Name: ListPulse / 列表脉搏
Version: 1.0.0
Minecraft: 1.20.1
Loader: Forge
Environment: Server required; client optional
File: ListPulse-Forge-1.20.1-1.0.0.jar
Source: https://github.com/LiuLiu-QAQ/ListPulse
Issues: https://github.com/LiuLiu-QAQ/ListPulse/issues
```

建议短描述：

```text
服务端 Tab 指标、主动 Ping 同步，以及用原版 sidebar 绘制的独立玩家榜单。
客户端选装，安装后提供数字 Ping 和设置界面。
```

不要上传 FZ 数据包、旧版 `listpulse-1.0.0.jar.old`、BetterPingDisplay，或本地
`config/`、`run/` 文件夹。ListPulse 是独立模组，不内置 FZ，也不要和 FZ 侧边栏
同时加载。

## 发布前检查

- [ ] `gradle.properties` 版本为 `1.0.0`。
- [ ] `CHANGELOG.md` 有对应的发布段落。
- [ ] `README.md` 的安装说明和命令名是最新的。
- [ ] `clean build` 成功。
- [ ] `build/libs/ListPulse-Forge-1.20.1-1.0.0.jar` 存在。
- [ ] 仅服务端启动能到达 `Done`，没有异常。
- [ ] 仅客户端启动正常，模组列表能打开配置界面。
- [ ] 原版客户端可以进服（`IGNORE_SERVER_VERSION`）。
- [ ] `/save-all` 后重启，榜单数据仍然存在。
- [ ] FZ 没有和 ListPulse 侧边栏同时加载。
- [ ] 许可证已最终确认（当前 `LICENSE` 为 All Rights Reserved）。

## Release Notes 模板

```markdown
## ListPulse 1.0.0

Forge 1.20.1 服务端 Tab 指标、主动延迟同步和独立玩家榜单。

### 亮点

- Tab 页脚：TPS、MSPT、内存、在线人数和运行时间。
- 右侧原版 sidebar 榜单，位置和样式与 FZ 一致。
- 10 个玩家分榜和 1 个总榜。
- 飞行、行走/骑乘、受伤、死亡、挖掘、钓鱼、击杀、放置和交易统计。
- 假人过滤和一次性 FZ 计分板导入。
- 客户端选装：数字 Ping 和设置界面。

### 安装

把 `ListPulse-Forge-1.20.1-1.0.0.jar` 放进服务端 `mods` 文件夹。
同一个 jar 可选放进客户端。

### 注意

- 不要同时运行 FZ 侧边栏和 ListPulse 侧边栏。
- 数字 Ping 文本需要 ListPulse 客户端；原版客户端只显示信号格。
- 榜单数据保存在存档内。
```
