# AircraftWar · 飞机大战（Android 迁移 + 双人联机对战）

> 把导论课的 Windows Swing 版《飞机大战》迁移到 Android，并在此之上补上本地排行榜（SQLite）、
> 双人联机对战（TCP Socket 长连接）与云排行榜（HTTP）——服务端是一个零第三方依赖的独立 Java 模块。

Java 17 · minSdk 30 / targetSdk 36 · Gradle 9.4.1 / AGP 9.2.0 · Android Studio 2025.3

## 这个项目做了什么

- **平台迁移**：`JPanel` + `javax.swing.Timer` + `repaint()` 的被动绘制，重写为 `SurfaceView` + 自建线程的游戏循环（`lockCanvas → 绘制 → unlockCanvasAndPost`），40ms 一帧
- **页面与交互**：难度选择页、排行榜页、联机大厅、云排行榜页，全部 `Activity` + XML 布局 + `Intent` 跳转
- **音频**：6 个 `res/raw` 音频，`MediaPlayer` 播 BGM（含 Boss 专属 BGM 与互斥切换）、`SoundPool` 播 4 个音效，统一由 `MusicManager` 门面管理
- **本地排行榜**：`ListView` + 自定义 `BaseAdapter`（ViewHolder 复用、第一名高亮、行末删除）+ `SQLiteOpenHelper` + DAO 接口（另有文件实现作为对照，换存储只改一行）
- **双人联机对战**：独立 Java 服务端（`ServerSocket` 8888）配对两人、实时转发双方分数、双方阵亡后裁决胜负；客户端全程子线程收发 + `Handler` 回主线程
- **云排行榜**：`HttpServer` 8080 提供 `POST/GET /api/ranks`，客户端用 `HttpURLConnection` 上传与拉取

## 架构

```
┌─────────────────────┐        ┌─────────────────────┐
│  Android 客户端 A    │        │  Android 客户端 B    │
│  BattleClient       │        │  BattleClient       │
│  （Socket + 线程）   │        │  （Socket + 线程）   │
└──────────┬──────────┘        └──────────┬──────────┘
           │  TCP 8888（一行一帧 JSON）    │
           └───────────────┬──────────────┘
                           ▼
              ┌────────────────────────────┐
              │  独立 Java 服务端（server） │
              │  BattleServer  accept/配对  │
              │  PlayerConn    每连接一线程 │
              │  BattleRoom    转发 + 结算  │
              │  RankHttpServer 8080 榜单   │
              │  RankDao → RankFileDao      │
              └────────────────────────────┘
                           ▲
                           │  HTTP 8080（JSON）
                  CloudRankClient（HttpURLConnection）
```

**一处关键设计**：`BattleServer` 只负责「连接 + 配对」，一旦房间建好，后续的 `SCORE` / `DEAD` 报文由 `PlayerConn` 直接交给 `BattleRoom`，不再经过 `BattleServer`。

## 快速开始

```powershell
# 1) 构建客户端（APK 在 app/build/outputs/apk/debug/）
.\gradlew.bat :app:assembleDebug

# 2) 启动服务端（同时监听 8888 对战 + 8080 榜单，会打印该填哪个 IP）
.\gradlew.bat :server:run

# 3) 联机
#    模拟器：大厅地址填 10.0.2.2
#    真机  ：填服务端日志里 [LAN] 那一行的地址（同一 WiFi，防火墙放行 8888/8080）
#    USB 兜底：adb reverse tcp:8888 tcp:8888 && adb reverse tcp:8080 tcp:8080，然后填 127.0.0.1
```

服务端启动日志示例：

```
[INFO]  Local IPv4 candidates:
[INFO]    [LAN] 192.168.x.x   (Realtek WiFi)
[INFO]    [virtual] 192.168.59.1   (VMware Virtual Ethernet Adapter for VMnet1)
[INFO] Cloud rank HTTP server listening on port 8080 (POST/GET /api/ranks)
[INFO] Battle server listening on port 8888
```

## 目录结构

```
app/src/main/java/edu/hitsz/
├── aircraft/ bullet/ prop/     领域层：飞机、子弹、道具（迁移自 Windows 版，几乎未改）
├── factory/ strategy/          简单工厂 / 策略（射击方式）
├── application/                BaseGame（游戏循环）+ EasyGame/NormalGame/HardGame
│                               ImageManager（BitmapFactory）+ MusicManager（音频门面）
├── music/                      MyMediaPlayer / MySoundPool 封装
├── rank/                       PlayerRecord、PlayerRecordDAO、SQLite 与文件两种实现、RankService
├── net/                        BattleClient（联机）、CloudRankClient（HTTP）、NetConfig
├── DifficultySelectActivity.java   难度选择页（入口）
├── MainActivity.java               游戏页（含联机模式分支）
├── RankActivity.java / RankAdapter.java        本地排行榜
├── BattleActivity.java             联机大厅
└── CloudRankActivity.java          云排行榜

server/src/main/java/edu/hitsz/server/
├── ServerMain.java             入口：起两个服务 + 打印候选 IP
├── Json.java / Log.java        极简 JSON 编解码、日志
├── battle/                     BattleServer、PlayerConn、BattleRoom
└── rank/                       RankHttpServer、RankDao、RankFileDao、RankRecord

docs/screenshots/               README 引用的截图（压缩后合计 <300KB）
```

## 联机协议（一行一帧 JSON）

TCP 只传字节流、没有消息边界，因此收发两端统一 `println` + `readLine`：**一行 = 一条完整报文**。

| 方向 | 报文 | 含义 |
| :--- | :--- | :--- |
| C → S | `JOIN{name}` | 进大厅、报昵称 |
| C → S | `SCORE{score}` | 分数变化（只在变化时发） |
| C → S | `DEAD` / `LEAVE` | 阵亡 / 主动退出 |
| S → C | `WAIT` | 已入队等对手 |
| S → C | `START{you,rival}` | 配对成功，双方同时开局 |
| S → C | `RIVAL_SCORE{score}` | 对手最新分数（服务端主动推） |
| S → C | `RIVAL_DEAD` / `RIVAL_LEFT` | 对手阵亡 / 掉线 |
| S → C | `RESULT{myScore,rivalScore,win,draw}` | 结算（每份按收方视角写） |

HTTP 侧：`POST /api/ranks`（`{name,score,difficulty}`）入库，`GET /api/ranks?difficulty=&limit=` 按分数降序返回。

## 几条踩过的坑

- **真机一启动就闪退**：`getInsetsController()` 写在 `setContentView()` 之前，`DecorView` 还是 null → 挪到之后并加判空
- **图片内存暴涨**：`res/drawable` 被当 mdpi，在 420dpi 设备上自动放大 2.6 倍（5 张背景占 54MB）→ `BitmapFactory.Options.inScaled = false`
- **底部一条黑边**：`min(w/512, h/768)` 居中留边 + 背景溢出碰巧盖住顶部 → 改成「宽度铺满 + 逻辑高度按屏幕比例扩展」，逐行扫描截图验证黑行从 94 行降到 0
- **主线程写 Socket 直接崩**：`NetworkOnMainThreadException` → 所有发送统一排进单线程写队列
- **真机连不上但模拟器能连**：服务端打印的是 VMware host-only 网卡地址（`192.168.59.1`），手机不可达 → 改取默认路由网卡并打印全部候选、标出 `[virtual]`
- **Windows 控制台中文乱码**：cp936 解 UTF-8 → 服务端日志改纯 ASCII

## 截图

| 难度选择 | 对局（困难模式） | 本地排行榜 |
| :---: | :---: | :---: |
| ![难度选择](docs/screenshots/01-difficulty.jpg) | ![对局](docs/screenshots/02-gameplay.jpg) | ![排行榜](docs/screenshots/03-rank.jpg) |

| 联机大厅 | 对战中实时比分 | 结算 | 云排行榜 |
| :---: | :---: | :---: | :---: |
| ![大厅](docs/screenshots/04-battle-hall.jpg) | ![实时比分](docs/screenshots/05-battle-live.jpg) | ![结算](docs/screenshots/06-battle-result.jpg) | ![云榜](docs/screenshots/07-cloud-rank.jpg) |

## 已知限制

- 服务端榜单存文件（`server/data/cloud_rank.tsv`），换 SQLite/MySQL 只需新增一个 `RankDao` 实现
- 联机固定普通难度（双方节奏一致）；一局结算后不支持同一连接直接重开，需重新匹配
- 未做断线重连、观战、双方位置同步（当前只同步分数）

## 许可

MIT License，见 [LICENSE](LICENSE)。
