# Changelog

All notable changes to ListPulse are documented here.

## [1.0.0] - 2026-12-14

### Added

- Clean-room ListPulse identity and package root `io.github.liuliu_qaq.listpulse`.
- Server-side Tab footer with TPS, MSPT, memory, online players and uptime.
- Adaptive footer wrapping based on the estimated Tab width.
- Optional `%ping%` footer placeholder.
- Server-side active ping/pong latency probing.
- Latency broadcast through `ClientboundPlayerInfoUpdatePacket`.
- Built-in client numeric ping renderer; BetterPingDisplay is not required.
- Client ping text format, automatic quality colors and optional ping bars.
- Optional right-side player leaderboard with ten boards and one aggregate board.
- Leaderboards: activation, flight, walk, damage, deaths, mining, fishing,
  kills, placement and trades.
- Aggregate total board that shows per-board totals only, with no player rows.
- Configurable total-board title, defaulting to `总积分榜`.
- Server-side vanilla sidebar uses 0.1-unit scores and unit hints for the hour
  and kilometre boards.
- Top-six ranking with case-insensitive name tie-breaking.
- Rank numbers disabled by default.
- Per-player board selection, visibility and rank-number preferences.
- Tab-list player name color follows the selected board.
- Flight detection for elytra, gliding, creative flight, no-gravity movement,
  levitation, modded flight effects and common flight equipment such as
  jetpacks, MekaSuit armor, Paraglider, flight tiaras and Draconic/Aether wings.
- Walk detection for walking, sprinting, swimming and riding; riding uses 3D
  movement so boats, horses, minecarts and modded mounts count.
- Raw pre-reduction damage tracking through `LivingHurtEvent`.
- Death, kill, mining, placement, fishing and villager-trade tracking.
- Optional totem trigger counting for the death board.
- FZ scoreboard import once per world, including active hours plus play-tick
  remainder and FZ's 200 cm flight unit.
- Fake-player filtering for Carpet, Curtain, Rolling Gate, BedSheet, NeoForge
  Carpet and FZ fake/shadow teams.
- World-local leaderboard storage at `data/listpulse_leaderboards.dat`.
- Per-player preferences at `config/listpulse-players.json`.
- Persistent admin whitelist at `config/listpulse-admins.json`.
- `/listpulse` clickable chat menu and `/listpulse admin:menu` admin console.
- `/listpulse view`, `ranks`, `board`, `footer` and `ping` personal commands.
- `/listpulse admin:reset`, `admin:resetall`, `admin:resetboard` and
  `admin:totem` admin commands.
- Join welcome message using the MOTD first line and the loaded mod version.
- Clickable `/listpulse` command using `SUGGEST_COMMAND`.
- Optional client settings screen opened from the Forge Mods list.
- Common config for footer, wrapping, ping, leaderboard and welcome options.
- Client config for ping text and ping bars.
- Forge server-only metadata using `displayTest="IGNORE_SERVER_VERSION"`.

### Changed

- Replaced the earlier TPS/MSPT sidebar concept with the player leaderboard.
- `boardEnabled` now controls the default leaderboard visibility.
- Replaced the custom client overlay with the server-side vanilla sidebar so the
  position, background and line style match FZ.
- Board colors now use FZ's default palette.
- Footer width estimation now includes display names and team prefix/suffix.
- The total-board title is read from config in chat buttons and the client
  settings screen.

### Notes

- This release does not include or call any `fzsd` functions, tags, storage,
  objectives or teams. FZ objectives are read only for one-time migration.
- Do not run FZ's sidebar scoreboard and ListPulse's sidebar at the same time.
- Numeric ping text requires the ListPulse client; vanilla clients see the
  normal ping bars.
- Leaderboard statistics are stored in the world save and follow the world.
- Release artifact: `ListPulse-Forge-1.20.1-1.0.0.jar`.
- Source and issue tracker: https://github.com/LiuLiu-QAQ/ListPulse
- Current license: All Rights Reserved; see `LICENSE`. The Forge MDK notice is
  kept in `LICENSE-FORGE.txt`.
- Known limitation: the trade board currently counts villager trades only;
  piglin barter is planned.
- Known limitation: some Curios-only flight items may need a dedicated adapter.

## [Unreleased]

### Added

- Piglin bartering support for the `trades` leaderboard (`includePiglinBarter` config and `/listpulse admin:piglin on|off`).
- Optional Curios API reflection adapter and expanded modded flight equipment markers in `FlightDetector`.
- Personal rank row (`showPersonalRank`) appended to the sidebar when the viewer is outside the top N.
- Configurable disabled boards list (`disabledBoards`) and `/listpulse stats [player]` detailed stats command.
- Leaderboard export command `/listpulse admin:export [json|csv]` writing to `config/listpulse-exports/`.
- Server-side localization (`language = "zh_cn"` or `"en_us"`) and client GUI lang files (`zh_cn.json`, `en_us.json`).
- Enhanced client config screen with inline Ping format, fallback color, auto-color toggle and instant validation.
- 2-step confirmation (30s window) for dangerous admin resets (`admin:resetall`, `admin:resetboard`).
- Brigadier Tab completion for `<board>`, `<player>`, and export `<format>` command arguments.
- New Tab footer/header placeholders: `%entities%`, `%chunks%`, `%dimension%`, `%time%`, `%server_time%`, plus multi-line `\n` wrapping support and configurable metric color thresholds.
- Startup conflict warnings for BetterPingDisplay (client) and active FZ sidebar objectives (server).

### Changed

- Replaced `FishingHookMixin` with Forge `ItemFishedEvent`, fixing fishing count accuracy.
- Refactored `LeaderboardDisplayService` to use pure virtual packet objectives with per-player score diffing (no `scoreboard.dat` pollution, no packet flicker, respects `updateIntervalTicks`).
- Enabled SpongePowered Mixin Gradle plugin for automatic refmap generation and replaced hardcoded SRG field names.
- Preserved existing scoreboard team prefix/suffix when coloring Tab player names (`colorTabNames` config).
- Improved `LeaderboardTracker` with `EventPriority.LOWEST`, canceled-event filtering, cached fake-player reflection, and throttled dirty marking.
- `/listpulse reload` now immediately refreshes footers, sidebars and Tab names for all online players.
- Relicensed ListPulse under GNU General Public License v3.0 (`GPL-3.0`).
- Removed unused legacy `BoardService`, `BoardEntry`, `sidebarTitle`, and duplicate player `boardEnabled` fields.

---

# 更新日志（中文翻译）

## [1.0.0] - 2026-12-14

### 新增

- ListPulse 独立项目标识，包名 `io.github.liuliu_qaq.listpulse`。
- 服务端 Tab 页脚：TPS、MSPT、内存、在线人数和运行时间。
- 根据估算 Tab 宽度自动换行。
- 可选 `%ping%` 页脚占位符。
- 服务端主动 Ping/Pong 延迟探测。
- 通过 `ClientboundPlayerInfoUpdatePacket` 广播延迟。
- 客户端内置数字 Ping 渲染器，不再需要 BetterPingDisplay。
- 客户端 Ping 文本格式、自动颜色和可选信号格。
- 右侧玩家榜单，包含 10 个分榜和 1 个总榜。
- 榜单：活跃、飞行、行走、受伤、死亡、挖掘、钓鱼、击杀、放置、交易。
- 总榜只显示各分榜总和，不显示玩家排名。
- 总榜标题可配置，默认 `总积分榜`。
- 服务端原版 sidebar 对小时/km 使用 0.1 单位分数和单位提示。
- 默认前 6 名，同分按名字不区分大小写排序。
- 排名数字默认关闭。
- 每个玩家的榜单选择、显示状态和排名偏好。
- Tab 玩家名字颜色跟随当前榜单。
- 飞行识别：鞘翅、滑翔、创造飞行、无重力、漂浮、模组飞行效果，以及
  Jetpack、MekaSuit、Paraglider、飞行头饰、龙之进化/Aether 翅膀等常见装备。
- 行走识别：行走、疾跑、游泳和骑乘；骑乘使用三维位移，船、马、矿车和模组
  坐骑都计入。
- 通过 `LivingHurtEvent` 统计减免前原始伤害。
- 死亡、击杀、挖掘、放置、钓鱼和村民交易统计。
- 可选把图腾触发计入死亡榜。
- 每个世界一次性导入 FZ 计分板数据，包括活跃小时 + play_ticks 余数，以及
  FZ 的 200cm 飞行单位。
- 过滤 Carpet、Curtain、Rolling Gate、BedSheet、NeoForge Carpet 和 FZ
  fake/shadow 假人。
- 榜单数据保存在世界存档的 `data/listpulse_leaderboards.dat`。
- 玩家偏好保存在 `config/listpulse-players.json`。
- 管理员白名单保存在 `config/listpulse-admins.json`。
- `/listpulse` 可点击聊天菜单和 `/listpulse admin:menu` 管理控制台。
- `/listpulse view`、`ranks`、`board`、`footer`、`ping` 个人命令。
- `/listpulse admin:reset`、`admin:resetall`、`admin:resetboard`、
  `admin:totem` 管理命令。
- 入服欢迎词使用 MOTD 第一行和模组实际版本号。
- `/listpulse` 使用 `SUGGEST_COMMAND`，点击后填入命令栏。
- 可选客户端设置界面，从 Forge 模组列表打开。
- 页脚、换行、Ping、榜单和欢迎词的公共配置。
- Ping 文本和信号格的客户端配置。
- Forge 服务端元数据 `displayTest="IGNORE_SERVER_VERSION"`。

### 变更

- 从早期 TPS/MSPT 侧栏方案改为玩家榜单。
- `boardEnabled` 现在控制榜单默认显示状态。
- 移除自定义客户端浮层，改用服务端原版 sidebar，使位置、背景和行样式与 FZ
  一致。
- 榜单颜色改为 FZ 默认配色。
- 页脚宽度估算现在包含显示名和队伍前后缀。
- 总榜标题从配置读取，聊天按钮和客户端设置界面同步使用。

### 说明

- 本版本不包含也不调用任何 `fzsd` 函数、标签、存储、计分项或队伍。FZ 计分项
  只用于一次性迁移读取。
- 不要同时运行 FZ 侧边栏和 ListPulse 侧边栏。
- 数字 Ping 文本需要 ListPulse 客户端；原版客户端只显示普通信号格。
- 榜单统计保存在世界存档中，跟随存档。
- 发布产物：`ListPulse-Forge-1.20.1-1.0.0.jar`。
- 源码和问题反馈：https://github.com/LiuLiu-QAQ/ListPulse
- 当前许可证：All Rights Reserved，见 `LICENSE`；Forge MDK 许可证单独保留在
  `LICENSE-FORGE.txt`。
- 已知限制：交易榜目前只统计村民交易，猪灵以物易物计划后续加入。
- 已知限制：部分仅放在 Curios 栏位的飞行道具可能还需要单独适配。

## [未发布]

### 新增

- 交易榜支持猪灵以物易物统计（`includePiglinBarter` 配置项与 `/listpulse admin:piglin on|off`）。
- 飞行识别新增 Curios 饰品栏反射兼容，并扩充常见模组飞行装备关键字。
- 新增底部“我的排名”行（`showPersonalRank`），未进入前 N 名时自动展示自身排名与分数。
- 支持通过 `disabledBoards` 禁用指定分榜，新增 `/listpulse stats [玩家]` 个人详情查询命令。
- 新增 `/listpulse admin:export [json|csv]` 榜单数据导出命令，输出至 `config/listpulse-exports/`。
- 新增服务端中英双语切换（`language = "zh_cn"` / `"en_us"`）与客户端 GUI 语言文件（`zh_cn.json`、`en_us.json`）。
- 升级客户端设置界面，支持直接编辑 Ping 格式、自定义颜色、切换自动着色并实时校验保存。
- 高危管理命令（`admin:resetall`、`admin:resetboard`）新增 30 秒二次确认防误触机制。
- 所有命令的 `<board>`、`<player>`、`<format>` 参数补齐 Tab 自动补全。
- Tab 页眉/页脚新增 `%entities%`、`%chunks%`、`%dimension%`、`%time%`、`%server_time%` 占位符，支持多行 `\n` 自动换行与自定义颜色阈值。
- 新增启动冲突检测提示（客户端 BetterPingDisplay、服务端 FZ 侧边栏）。

### 变更

- 将 `FishingHookMixin` 替换为 Forge 原生 `ItemFishedEvent`，修复正常钓鱼不计数、钩生物反计数的 Bug。
- 重构 `LeaderboardDisplayService` 为纯虚拟计分板发包 + 玩家级增量 Diff，不再污染 `scoreboard.dat`、消除闪烁并遵循 `updateIntervalTicks`。
- 引入 SpongePowered Mixin Gradle 插件自动生成 refmap，移除硬编码 SRG 字段名。
- Tab 名字染色新增 `colorTabNames` 开关，并保留玩家原有队伍前后缀。
- 优化 `LeaderboardTracker`：使用 `EventPriority.LOWEST`、过滤已取消事件、缓存假人反射查询、节流标脏。
- `/listpulse reload` 改为立即刷新全服玩家的页脚、侧边栏和 Tab 名字。
- 项目开源协议切换为 GNU General Public License v3.0（`GPL-3.0`）。
- 清理历史遗留死代码（`BoardService`、`BoardEntry`）及冗余配置字段。
