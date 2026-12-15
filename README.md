# ListPulse

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green.svg)](https://www.minecraft.net/)
[![Forge](https://img.shields.io/badge/Forge-47.4.0+-orange.svg)](https://files.minecraftforge.net/)

**English** | [中文](#列表脉搏中文翻译)

ListPulse is a Forge 1.20.1 mod for server-side Tab metrics and a clean-room
player leaderboard. The server install is required. The client install is
optional and adds a built-in numeric ping renderer and a settings screen in the
Forge Mods list. The right-side leaderboard itself is always the server-side
vanilla sidebar, styled and positioned like FZ.

## Download

- Release jar: `ListPulse-Forge-1.20.1-1.0.0.jar`
- Source: https://github.com/LiuLiu-QAQ/ListPulse
- Issues: https://github.com/LiuLiu-QAQ/ListPulse/issues
- Release checklist: [PUBLISHING.md](PUBLISHING.md)

## Features

- Tab footer with TPS, MSPT, memory, online players and uptime.
- Adaptive footer wrapping based on the estimated Tab width, including the
  vanilla/FZ list-health column when present.
- Server-side active latency probes and latency broadcast to every client.
- Built-in numeric ping text on ListPulse clients; vanilla clients still see
  the normal ping bars.
- Clean-room leaderboard sidebar with ten player boards and one aggregate board.
- Server-side vanilla sidebar rendering: right side, vertically centered, with
  the standard translucent Minecraft background.
- FZ-style default board colors: aqua, light purple, yellow, red, gray, blue,
  dark red, dark blue, dark green and dark aqua.
- Per-player board selection, visibility and rank-number preference.
- Tab-list name color follows the board selected by that player.
- FZ scoreboard data can be imported once per world when FZ objectives exist.
- Fake players from Carpet, Curtain, Rolling Gate, BedSheet, NeoForge Carpet and
  FZ fake/shadow teams are excluded.
- Leaderboard data is stored in the world save, not in a global config file.
- Clickable `/listpulse` chat menu and an optional client settings screen.

## Leaderboards

| ID | Display name | Statistic | Unit |
| --- | --- | --- | --- |
| `activation` | 活跃榜 | Online wall-clock time; AFK still counts | hours, 1 decimal |
| `flight` | 飞行榜 | Elytra, gliding, creative flight and modded flight effects | km, 1 decimal |
| `walk` | 行走榜 | Walking, sprinting, swimming and riding | km, 1 decimal |
| `damage` | 受伤榜 | Raw damage before armor/resistance/shield reduction | count |
| `deaths` | 死亡榜 | Death count; totem triggers optional | count |
| `mining` | 挖掘榜 | All broken blocks, including modded tools and empty hand | count |
| `fishing` | 钓鱼榜 | Caught fish | count |
| `kills` | 击杀榜 | Player kills, including pet/friendly kills | count |
| `placement` | 放置榜 | Placed blocks | count |
| `trades` | 交易榜 | Villager trades | count |
| `total` | 总积分榜 | Per-board totals only; no player ranking | mixed |

Each player board shows the board title, that board's total, and the top six
players by default. The total board shows only the per-board totals, never a
player ranking. The total board title is configurable and defaults to
`总积分榜`.

Rank numbers are off by default. Ties are sorted by player name using
case-insensitive alphabetical order. Player statistics are keyed by UUID and
the stored player name is updated when the player changes their name.

### Flight and walk definitions

- Flight includes `isFallFlying`, the `FALL_FLYING` pose, creative flight,
  no-gravity movement, levitation, and active effects whose names contain
  `flight`, `fly`, `glide` or `levitation`.
- Airborne players using common flight equipment are also detected, including
  Iron Jetpacks/Create Jetpack-style items, Mekanism MekaSuit body armor,
  Paraglider, Botania flight tiaras, Draconic chestpieces, Aether wings and
  angel/ring-of-flight items.
- Walking uses horizontal distance. Riding uses full 3D movement so boats,
  horses, minecarts, pigs, striders, camels and modded mounts are all counted.
- Spectators are excluded. Dimension changes and jumps larger than 64 blocks
  are treated as teleports and are not counted.

### Damage and death rules

- Damage is captured from Forge `LivingHurtEvent`, before armor, resistance,
  shields and absorption reduce it.
- Totem triggers are not counted as deaths by default. An admin can enable it
  with `/listpulse admin:totem on`.
- Deaths count every death. Kills count every kill credited to the player,
  including kills by tamed pets or friendly entities.

## Fake players

ListPulse filters fake players before recording statistics or showing rankings.
It checks:

- a reflective `isFakePlayer()` method when a Carpet port exposes one;
- player/connection class names containing Carpet, Curtain, Rolling Gate,
  BedSheet, fake-player or shadow-player markers;
- FZ `fzsd.module.scoreboard.fake` and `fzsd.module.scoreboard.shadow` teams;
- FZ aggregate row names beginning with `总`.

## FZ data import

ListPulse is a clean-room implementation. It does not ship, call or overwrite
any `fzsd` function, tag, storage, objective or team.

When a world is loaded and FZ objectives are present, ListPulse reads the FZ
scoreboard values once and imports them into its own world data:

- active hours plus the `fzsd.event.play_ticks` remainder;
- flight distance converted from FZ's 200 cm display unit;
- damage, deaths, mining, fishing, kills, placement and trade counts.

FZ fake and shadow rows are skipped. The import flag is stored in the world
data, so restarting the server does not import the same values twice. If no FZ
data is present, ListPulse starts from zero.

Do not run the FZ sidebar scoreboard and ListPulse's sidebar at the same time.
Both control the right-side scoreboard display and will fight for it.

## Installation

1. Install Forge 1.20.1.
2. Put `ListPulse-Forge-1.20.1-1.0.0.jar` into the server `mods` folder.
3. Start the server once to generate `config/listpulse-common.toml`.
4. Optionally put the same jar into a client `mods` folder.

The mod metadata uses `displayTest="IGNORE_SERVER_VERSION"`, so a vanilla
client can join a ListPulse server without installing the mod.

## Commands

```text
/listpulse
/listpulse menu
/listpulse status
/listpulse view <board>
/listpulse ranks on|off
/listpulse board on|off
/listpulse footer on|off
/listpulse ping on|off

/listpulse admin:menu
/listpulse admin:addwhitelist <player>
/listpulse admin:removewhitelist <player>
/listpulse admin:reset <player> <board>
/listpulse admin:resetall <player>
/listpulse admin:resetboard <board>
/listpulse admin:totem on|off
/listpulse reload
```

`/listpulse` and `/listpulse menu` open the public clickable menu and require no
permission and no cheats. `/listpulse view`, `ranks`, `board`, `footer` and
`ping` are personal settings.

`/listpulse admin:menu` is available to OPs and to players in the ListPulse
admin whitelist. `/listpulse admin:addwhitelist` and
`/listpulse admin:removewhitelist` require OP-level permission. The whitelist is
stored in `config/listpulse-admins.json`.

The admin menu includes buttons for the totem rule and for resetting one
player's board, one player's full data, or a whole board.

Board IDs are:

```text
activation flight walk damage deaths mining fishing kills placement trades total
```

## Configuration

Common config path:

```text
config/listpulse-common.toml
```

Important options:

```toml
enabled = true
updateIntervalTicks = 20
useColors = true
headerFormat = ""
footerFormat = "TPS: %tps% | MSPT: %mspt% | Mem: %mem% | Players: %online%/%max_players%"
autoWrap = true
wrapWidthPixels = 0
wrapSeparator = " | "
activePing = true
pingProbeIntervalTicks = 20
pingBroadcastIntervalTicks = 20
boardEnabled = true
totalLeaderboardTitle = "总积分榜"
leaderboardTopCount = 6
includeTotemDeaths = false
welcomeEnabled = true
welcomeMessage = "欢迎游玩%server_name%，本服已经安装 %listpulse_link%\n请输入 %menu_command% 打开配置菜单"
welcomeLinkUrl = "https://github.com/LiuLiu-QAQ/ListPulse"
```

`leaderboardTopCount` controls how many player rows the server-side sidebar
shows. The vanilla sidebar limit is 13 because the title and total row also use
lines. This applies to every client, including ListPulse clients.

Vanilla scoreboards can only display integers. For the hour and kilometre
boards, the vanilla sidebar therefore uses 0.1-unit scores and adds a unit hint
such as `(0.1h)` or `(0.1km)` to the title or total-board row. The hint is shown
for every client because the sidebar is rendered by the server.

Client config path:

```text
config/listpulse-client.toml
```

Client options:

```toml
pingTextEnabled = true
pingTextFormat = "%dms"
pingTextAutoColor = true
pingTextColor = "#A0A0A0"
showPingBars = false
```

`pingTextFormat` must contain `%d`. Automatic colors are green up to 50 ms,
yellow up to 150 ms and red above that. `showPingBars` controls whether the
vanilla signal bars are also drawn.

### Footer placeholders

- `%tps%`
- `%mspt%`
- `%mem%`
- `%mem_used%`
- `%mem_max%`
- `%mem_percent%`
- `%ping%`
- `%online%`
- `%max_players%`
- `%uptime%`

When `autoWrap` is true and `wrapWidthPixels` is `0`, ListPulse estimates the
Tab width from the player list, display names, team prefix/suffix and the list
health render type. Long footers are split on `wrapSeparator`; short footers
stay on one line. Set `wrapWidthPixels` to a fixed GUI-pixel width if the
estimate is not suitable for a custom Tab layout.

## Client UI

Install the same jar on the client and open the ListPulse entry from the Forge
Mods list. The screen provides:

- a command console for `/listpulse ...` actions;
- personal footer, board, rank and active-ping toggles;
- local numeric-ping and ping-bar toggles;
- a leaderboard settings screen with every board button and rank toggles.

The chat menu and the client UI send the same server commands, so personal
settings remain consistent. Footer and active-ping preferences are stored by
UUID in `config/listpulse-players.json`; leaderboard selection, rank numbers and
visibility are stored per player in the world data. Changing one player's
settings never changes another player's settings. A global `/listpulse reload`
does not reset them.

The right-side scoreboard is not drawn by the client. It is the server-side
vanilla sidebar, so its position, background and line style are the same as FZ
and do not depend on the client's screen size. The built-in ping renderer
replaces BetterPingDisplay for ListPulse clients. Do not run both at the same
time.

## Data locations

Leaderboard statistics follow the world save:

```text
saves/<world>/data/listpulse_leaderboards.dat
world/data/listpulse_leaderboards.dat
```

The exact path depends on whether the world is a single-player save or a
dedicated server world. The file contains player stats, names, selected board,
rank preference, visibility and the FZ import flag.

Server-side preference and admin files:

```text
config/listpulse-players.json
config/listpulse-admins.json
```

## Build

```powershell
$env:JAVA_HOME='C:\Program Files\Zulu\zulu-17'
.\gradlew.bat clean build
```

The jar is written to:

```text
build/libs/ListPulse-Forge-1.20.1-1.0.0.jar
```

## Release files

Upload the jar as a GitHub Release / Modrinth / CurseForge asset:

```text
ListPulse-Forge-1.20.1-1.0.0.jar
```

Upload the source repository files listed in [PUBLISHING.md](PUBLISHING.md).
Do not upload `build/`, `run/`, `.gradle/`, `.analysis/`, `*.jar.old`,
`TEMPscoreboard.txt`, `TEMPserverscoreboard.txt`, local worlds, logs or
`config/` files.

## Known limitations

- Do not run the FZ sidebar scoreboard and ListPulse's sidebar at the same time.
- Vanilla sidebars only display integers; hour/km boards use 0.1-unit scores
  with a unit hint.
- The trade board currently counts villager trades. Piglin barter is planned.
- Some Curios-only flight items may still need a dedicated adapter.
- Numeric ping text requires the ListPulse client; vanilla clients see bars.

## License

ListPulse is licensed under the GNU General Public License v3.0 (GPL-3.0); see
[LICENSE](LICENSE). The Forge MDK license notice is kept separately in
[LICENSE-FORGE.txt](LICENSE-FORGE.txt).

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

---

# 列表脉搏（中文翻译）

**English** | [中文](#列表脉搏中文翻译)

列表脉搏是一个 Forge 1.20.1 服务端模组，提供 Tab 页脚指标和独立的玩家榜单。
服务端必装；客户端选装。安装客户端后会获得数字 Ping 和 Forge 模组列表里的
设置界面，不需要绑定热键。右侧榜单本身始终由服务端使用原版 sidebar 绘制，
位置、背景和行样式与 FZ 一致。

## 下载

- 发布 jar：`ListPulse-Forge-1.20.1-1.0.0.jar`
- 源码：https://github.com/LiuLiu-QAQ/ListPulse
- 问题反馈：https://github.com/LiuLiu-QAQ/ListPulse/issues
- 发布清单：[PUBLISHING.md](PUBLISHING.md)

## 功能

- Tab 页脚显示 TPS、MSPT、内存、在线人数和运行时间。
- 根据估算的 Tab 宽度自动换行，并计入原版/FZ 的 Tab 血条列宽。
- 服务端主动 Ping/Pong 延迟探测，并向所有客户端广播延迟。
- ListPulse 客户端内置数字 Ping 文本；原版客户端仍显示普通信号格。
- 独立实现的玩家榜单，包含 10 个分榜和 1 个总榜。
- 右侧使用原版 sidebar：垂直居中、标准半透明背景，和 FZ 一致。
- 使用 FZ 默认配色：aqua、light_purple、yellow、red、gray、blue、
  dark_red、dark_blue、dark_green、dark_aqua。
- 每个玩家可独立选择榜单、显示开关和排名数字开关。
- Tab 玩家名字颜色跟随该玩家当前选择的榜单。
- 世界内存在 FZ 计分项时，可一次性导入 FZ 数据。
- 排除 Carpet、Curtain、Rolling Gate、BedSheet、NeoForge Carpet 以及 FZ
  fake/shadow 队伍的假人。
- 榜单数据保存在存档内，不放在全局配置文件中。
- 支持 `/listpulse` 可点击聊天菜单和可选客户端设置界面。

## 榜单

| ID | 显示名称 | 统计内容 | 单位 |
| --- | --- | --- | --- |
| `activation` | 活跃榜 | 在线真实时间，挂机也计入 | 小时，保留 1 位 |
| `flight` | 飞行榜 | 鞘翅、滑翔、创造飞行和模组飞行效果 | km，保留 1 位 |
| `walk` | 行走榜 | 行走、疾跑、游泳和骑乘 | km，保留 1 位 |
| `damage` | 受伤榜 | 护甲/抗性/盾牌减免前的原始伤害 | 次数 |
| `deaths` | 死亡榜 | 死亡次数，可选计入图腾触发 | 次数 |
| `mining` | 挖掘榜 | 所有被破坏的方块，包括模组工具和空手 | 次数 |
| `fishing` | 钓鱼榜 | 钓到的鱼/物品 | 次数 |
| `kills` | 击杀榜 | 玩家击杀，包括宠物/友军击杀 | 次数 |
| `placement` | 放置榜 | 放置的方块 | 次数 |
| `trades` | 交易榜 | 村民交易 | 次数 |
| `total` | 总积分榜 | 只显示各分榜总和，不显示玩家排名 | 混合 |

每个分榜默认显示：榜单标题、该分榜总和、前 6 名玩家。总榜只显示各分榜总和，
不显示任何玩家排名。总榜标题可配置，默认 `总积分榜`。

排名数字默认关闭。同分时按玩家名字母顺序、不区分大小写排序。玩家数据按 UUID
绑定，玩家改名后会更新存储的名字。

### 飞行和行走口径

- 飞行包括 `isFallFlying`、`FALL_FLYING` 姿态、创造飞行、无重力移动、
  漂浮效果，以及名称包含 `flight`、`fly`、`glide`、`levitation` 的效果。
- 空中使用常见飞行装备也会识别，包括 Iron Jetpacks/Create Jetpack 类物品、
  Mekanism MekaSuit 胸甲、Paraglider、Botania 飞行头饰、龙之进化胸甲、
  Aether 翅膀和天使环/飞行戒指类物品。
- 行走使用水平位移。骑乘使用完整三维位移，因此船、马、矿车、猪、炽足兽、
  骆驼和模组坐骑都会计入。
- 旁观者不计入。切换维度和单次位移超过 64 格视为传送，不计入。

### 伤害和死亡规则

- 伤害来自 Forge `LivingHurtEvent`，是护甲、抗性、盾牌和吸收减免前的数值。
- 图腾触发默认不计入死亡榜。管理员可用 `/listpulse admin:totem on` 开启。
- 死亡榜记录所有死亡。击杀榜记录所有归功于该玩家的击杀，包括驯服宠物或
  友方实体造成的击杀。

## 假人过滤

ListPulse 在记录统计和显示排名前会过滤假人，检查：

- Carpet 移植版暴露的反射 `isFakePlayer()` 方法；
- 玩家/连接类名中包含 Carpet、Curtain、Rolling Gate、BedSheet、
  fake-player 或 shadow-player 标记；
- FZ 的 `fzsd.module.scoreboard.fake` 和 `fzsd.module.scoreboard.shadow` 队伍；
- FZ 以 `总` 开头的汇总行。

## FZ 数据导入

ListPulse 是独立实现，不包含、不调用也不覆盖任何 `fzsd` 函数、标签、存储、
计分项或队伍。

世界加载时如果存在 FZ 计分项，ListPulse 会读取一次 FZ 数据并写入自己的存档：

- 活跃整小时数 + `fzsd.event.play_ticks` 余数；
- 飞行距离按 FZ 的 200cm 显示单位换算；
- 受伤、死亡、挖掘、钓鱼、击杀、放置和交易次数。

FZ 的 fake/shadow 行会被跳过。导入标记保存在世界数据中，重启不会重复导入。
如果没有 FZ 数据，则从零开始统计。

不要同时运行 FZ 侧边栏和 ListPulse 侧边栏，两者都会控制右侧计分板显示。

## 安装

1. 安装 Forge 1.20.1。
2. 把 `ListPulse-Forge-1.20.1-1.0.0.jar` 放进服务端 `mods` 文件夹。
3. 启动一次服务器，生成 `config/listpulse-common.toml`。
4. 可选：把同一个 jar 放进客户端 `mods` 文件夹。

模组元数据使用 `displayTest="IGNORE_SERVER_VERSION"`，原版客户端无需安装模组
也可以进入 ListPulse 服务器。

## 命令

```text
/listpulse
/listpulse menu
/listpulse status
/listpulse view <board>
/listpulse ranks on|off
/listpulse board on|off
/listpulse footer on|off
/listpulse ping on|off

/listpulse admin:menu
/listpulse admin:addwhitelist <player>
/listpulse admin:removewhitelist <player>
/listpulse admin:reset <player> <board>
/listpulse admin:resetall <player>
/listpulse admin:resetboard <board>
/listpulse admin:totem on|off
/listpulse reload
```

`/listpulse` 和 `/listpulse menu` 打开公开可点击菜单，不需要权限，也不需要作弊。
`/listpulse view`、`ranks`、`board`、`footer`、`ping` 都是个人设置。

`/listpulse admin:menu` 对 OP 和 ListPulse 管理员白名单开放。
`/listpulse admin:addwhitelist` 和 `/listpulse admin:removewhitelist` 需要 OP
权限。白名单保存在 `config/listpulse-admins.json`。

管理菜单包含图腾开关，以及重置单个玩家单项、单个玩家全部数据、全服单项的按钮。

榜单 ID：

```text
activation flight walk damage deaths mining fishing kills placement trades total
```

## 配置

公共配置路径：

```text
config/listpulse-common.toml
```

重要选项：

```toml
enabled = true
updateIntervalTicks = 20
useColors = true
headerFormat = ""
footerFormat = "TPS: %tps% | MSPT: %mspt% | Mem: %mem% | Players: %online%/%max_players%"
autoWrap = true
wrapWidthPixels = 0
wrapSeparator = " | "
activePing = true
pingProbeIntervalTicks = 20
pingBroadcastIntervalTicks = 20
boardEnabled = true
totalLeaderboardTitle = "总积分榜"
leaderboardTopCount = 6
includeTotemDeaths = false
welcomeEnabled = true
welcomeMessage = "欢迎游玩%server_name%，本服已经安装 %listpulse_link%\n请输入 %menu_command% 打开配置菜单"
welcomeLinkUrl = "https://github.com/LiuLiu-QAQ/ListPulse"
```

`leaderboardTopCount` 控制服务端 sidebar 显示多少名玩家。原版 sidebar 最多
13 行玩家，因为标题和总和行也占行。该设置对所有客户端生效。

原版计分板只能显示整数。因此小时/km 榜使用 0.1 单位分数，并在标题或总榜行
标注 `(0.1h)`、`(0.1km)`。因为 sidebar 由服务端绘制，所有客户端都会看到该标注。

客户端配置路径：

```text
config/listpulse-client.toml
```

客户端选项：

```toml
pingTextEnabled = true
pingTextFormat = "%dms"
pingTextAutoColor = true
pingTextColor = "#A0A0A0"
showPingBars = false
```

`pingTextFormat` 必须包含 `%d`。自动颜色规则：≤50ms 绿色，≤150ms 黄色，
更高为红色。`showPingBars` 控制是否同时绘制原版信号格。

### 页脚占位符

- `%tps%`
- `%mspt%`
- `%mem%`
- `%mem_used%`
- `%mem_max%`
- `%mem_percent%`
- `%ping%`
- `%online%`
- `%max_players%`
- `%uptime%`

当 `autoWrap=true` 且 `wrapWidthPixels=0` 时，ListPulse 会根据玩家列表、显示名、
队伍前后缀和 Tab 血条渲染类型估算宽度。长页脚按 `wrapSeparator` 拆行，短页脚
保持一行。如果估算不适合自定义 Tab 布局，可把 `wrapWidthPixels` 设为固定像素宽。

## 客户端 UI

客户端安装同一个 jar 后，从 Forge 模组列表打开 ListPulse 条目。界面提供：

- `/listpulse ...` 命令控制台；
- 个人页脚、榜单、排名、主动 Ping 开关；
- 本地数字 Ping 和信号格开关；
- 榜单设置界面，包含所有榜单按钮和排名开关。

聊天菜单和客户端 UI 发送同一套服务端命令，因此个人设置保持一致。页脚和主动
Ping 偏好按 UUID 保存在 `config/listpulse-players.json`；榜单选择、排名和显示
状态按玩家保存在世界数据中。修改一个玩家的设置不会影响其他玩家。全局
`/listpulse reload` 不会重置这些个人设置。

右侧计分板不是客户端绘制的，而是服务端原版 sidebar，因此位置、背景和行样式
与 FZ 一致，也不依赖客户端窗口大小。ListPulse 客户端内置的 Ping 渲染器可替代
BetterPingDisplay，不要同时安装两者。

## 数据位置

榜单统计跟随存档：

```text
saves/<world>/data/listpulse_leaderboards.dat
world/data/listpulse_leaderboards.dat
```

具体路径取决于单人存档还是专用服务器世界。文件包含玩家统计、名字、当前榜单、
排名偏好、显示状态和 FZ 导入标记。

服务端偏好和管理员文件：

```text
config/listpulse-players.json
config/listpulse-admins.json
```

## 构建

```powershell
$env:JAVA_HOME='C:\Program Files\Zulu\zulu-17'
.\gradlew.bat clean build
```

jar 输出：

```text
build/libs/ListPulse-Forge-1.20.1-1.0.0.jar
```

## 发布文件

把 jar 作为 GitHub Release / Modrinth / CurseForge 附件上传：

```text
ListPulse-Forge-1.20.1-1.0.0.jar
```

源码仓库上传文件见 [PUBLISHING.md](PUBLISHING.md)。不要上传 `build/`、`run/`、
`.gradle/`、`.analysis/`、`*.jar.old`、`TEMPscoreboard.txt`、
`TEMPserverscoreboard.txt`、本地世界、日志或 `config/` 文件。

## 已知限制

- 不要同时运行 FZ 侧边栏和 ListPulse 侧边栏。
- 原版 sidebar 只能显示整数；小时/km 榜使用 0.1 单位并附带单位提示。
- 交易榜目前只统计村民交易，猪灵以物易物计划后续加入。
- 部分仅放在 Curios 栏位的飞行道具可能还需要单独适配。
- 数字 Ping 文本需要 ListPulse 客户端；原版客户端只显示信号格。

## 许可证

ListPulse 遵循 GNU General Public License v3.0（GPL-3.0）开源协议，详见
[LICENSE](LICENSE)。Forge MDK 的许可证文本单独保留在
[LICENSE-FORGE.txt](LICENSE-FORGE.txt)。

## 更新日志

见 [CHANGELOG.md](CHANGELOG.md)。
