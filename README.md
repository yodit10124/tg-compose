# TG Compose — 第三方 Telegram 客户端（Kotlin + Jetpack Compose + Material 3）

一个以「复刻官方 Telegram 手机版功能与体验」为目标的第三方 Android 客户端：
UI 使用 Google 最新框架 **Jetpack Compose + Material 3**，支持 **Material You 动态取色**
（跟随系统壁纸/主题变色），后端已接入 **TDLib**，可以登录真实账号收发消息。

两种模式，登录页和设置页都能切换，选择会记住：

- **演示模式**（默认）：内置假数据，全部界面可点、可发消息、有自动回复，不连接真实 Telegram。
- **真实模式**：通过 TDLib 登录你的真实账号。首次进入会让你填**自己**的
  `api_id` / `api_hash`（见下方「真实模式」），只保存在本机，不写死在代码里。

## 快速开始

```bash
# 需要 JDK 17 + Android SDK 35（或直接用 Android Studio 打开本目录）
./gradlew assembleDebug        # 构建 debug APK
./gradlew testDebugUnitTest    # 运行单元测试
```

APK 产物：`app/build/outputs/apk/debug/app-debug.apk`

推送到 GitHub 后，`.github/workflows/android.yml` 会自动跑单元测试 + 构建
**固定签名的 release APK**，并作为 artifact 上传（Actions 页面下载
`tg-compose-release-apk`）。本地没有签名凭据时 `assembleRelease` 会回退
debug 签名；本地想用正式签名，在项目根目录放一个未跟踪的
`keystore.properties`（`storeFile` / `storePassword` / `keyAlias` /
`keyPassword`），或设置同名环境变量 `KEYSTORE_PATH` / `KEYSTORE_PASSWORD` /
`KEY_ALIAS` / `KEY_PASSWORD`。密钥文件和密码**绝不提交到仓库**，
CI 里通过 GitHub Actions Secrets（`KEYSTORE_BASE64` 等）注入。

登录演示：任意手机号 → 任意 5 位验证码即可进入；验证码输入 `00000` 可体验两步验证界面；
登录页也有「演示模式：一键进入」和「切换到真实模式（TDLib 登录）」。

## 固定签名，修复覆盖安装失败（0.4.2）

- **问题**：之前的 APK 是 GitHub Actions 每次构建时临时生成的 debug 签名，
  每台构建机生成的密钥都不一样。手机上装了旧版再覆盖安装新版时签名对不上，
  Android 直接报「应用未安装」（Android 14 上同样如此），看起来像装不了。
- **修复**：生成一把固定的 release 签名密钥（RSA 4096，PKCS12），通过
  GitHub Actions Secrets 注入构建；从 0.4.2 起所有版本共用同一签名，
  以后新版本都可以**直接覆盖安装升级**，不用卸载、不用清数据。
  签名证书 SHA-256 指纹：
  `B2:82:8B:F5:2C:37:8C:95:73:11:A1:92:C2:26:25:A1:78:7A:9F:6D:B2:CB:89:A0:B6:3D:B4:09:0E:C6:56:1D`
- **⚠️ 仅此一次**：0.4.2 换了签名，和手机上已装的旧版（debug 签名）
  仍然对不上，所以装 0.4.2 前请先**卸载旧版一次**再安装。卸载会清掉
  应用数据：真实模式需要重新登录、重新填写 `api_id` / `api_hash`。
  之后每个新版本直接覆盖安装即可，不会再有这个问题。

## 输入栏对齐 + 玻璃透明开关（0.4.1）

- **聊天输入框图标对齐**：表情 / 附件 / 语音 / 发送统一为 44dp 触控槽 +
  24dp 图标，同一条底基线；输入框改用 `BasicTextField` 精确控制内边距，
  单行时与图标等高、文字垂直居中，多行时向上生长、图标稳在底部一行不跳动，
  语音/发送共用同一槽位切换不移位。
- **输入栏与底栏同款玻璃**：底栏、聊天输入栏、回复/编辑条、表情/贴纸/GIF
  面板共用同一个 `Modifier.liquidGlass` 共享材质（同样的模糊半径、动态取色
  色调、高光和亮边框），不会再各做各的。
- **设置 → 外观新增「玻璃透明」开关，默认关闭**：关闭时底栏和输入栏为
  不透明实色（跟随动态取色，形状/阴影/布局不变）；打开后恢复半透明
  液态玻璃毛玻璃效果。切换立即全局生效并持久化；新装和升级用户默认都是关闭。

## 动画搜索 + 贴纸 / GIF（0.4.0）

- **搜索不再占一大条**：聊天列表顶栏右边只有一个液态玻璃圆形搜索按钮，
  点一下搜索框从按钮一侧弹簧动画展开（自动聚焦弹键盘，带清除 × 和「取消」），
  返回键/取消会动画收回成按钮。搜索时跨全部对话按标题/用户名/最后一条消息
  实时过滤（忽略当前文件夹标签，标签栏会动画收起），无结果显示
  「没有找到相关对话」。长按搜索按钮打开全局搜索页。双栏布局下搜索在
  左侧列表栏内展开。
- **贴纸（表情包）**：聊天输入栏表情按钮打开玻璃面板，顶部三页签
  「表情 / 贴纸 / GIF」。真实模式从 TDLib 拉「最近使用 / 收藏 / 已安装贴纸包」
  （`GetRecentStickers` / `GetFavoriteStickers` / `GetInstalledStickerSets` +
  `GetStickerSet`，最多前 10 个包），缩略图经 `DownloadFile` 下载后显示，
  点贴纸以 `InputMessageSticker` 发送；收到的贴纸无气泡大图显示，
  时间/双勾在下方小胶囊里。动画贴纸（.tgs/.webm）暂显示静态缩略图或
  对应 emoji，不播放 Lottie 动画。演示模式内置猫猫/心情/日常三包大 emoji 贴纸。
- **GIF 动图**：GIF 页签带紧凑搜索框。真实模式走官方路线——向 @gif
  inline bot 发起 `GetInlineQueryResults` 搜索，点选以
  `SendInlineQueryResultMessage` 发送；inline 失败/无结果时回退到
  `GetSavedAnimations`（已保存动画）。缩略图下载后显示，带 GIF 角标；
  收到的 GIF 显示缩略图 + 角标，暂不播放 mp4 本体。演示模式是带关键词
  过滤的动画渐变磁贴（搜「猫 / 开心 / cat」等）。
- 图片显示用 `BitmapFactory` 解码本地 webp/png/jpeg 文件，未引入图片库。

## 液态玻璃底栏 + 屏幕尺寸适配（0.3.0）

- **底栏是苹果 iOS 26 风格的悬浮液态玻璃胶囊**：脱离屏幕边缘、圆角药丸形，
  用 Haze 库做**真实背景模糊**（Android 12+，内容从玻璃底下滚过会被磨砂；
  低版本自动降级为半透明底），带顶部高光、亮边框和柔和阴影；选中的标签
  有一颗小玻璃胶囊滑过去，未读角标保留。玻璃色调取自动态取色的 surface，
  跟随系统壁纸、深浅色自动适配。聊天页底部输入栏、回复条、表情面板
  也是同款悬浮玻璃。
- **主流手机尺寸适配**：按 Material 3 窗口断点分三档——
  紧凑（<600dp，手机竖屏，含 320dp 小屏）、中等（600–840dp，大屏手机横屏 /
  折叠屏展开 / 小平板）、展开（>840dp，平板）。
  中等/展开档自动变成**双栏布局**：左边聊天列表（360/400dp），右边对话详情，
  没选对话时显示占位。登录/设置/资料页在宽屏限宽居中，气泡宽度按屏宽比例
  计算并封顶；状态栏/手势条/键盘 insets 全部处理，横屏和大字体下可滚动不截断。

## 动态取色（跟随系统变色）怎么做的

- Android 12（API 31）及以上：`dynamicLightColorScheme()` / `dynamicDarkColorScheme()`
  从系统壁纸生成整套 Material 3 配色，壁纸一换，App 颜色跟着换。
- Android 12 以下或用户关闭开关：使用内置的 Telegram 蓝配色兜底。
- 设置页可切换：动态取色开/关、主题模式（跟随系统 / 浅色 / 深色），选择会持久化保存。
- 全部界面只使用 `MaterialTheme.colorScheme` 语义色（primary / surface / container…），
  没有写死颜色，所以动态取色对聊天列表、气泡、按钮、底栏全部生效。

实现位置：`app/src/main/java/app/tgcompose/ui/theme/Theme.kt`

## 功能对照表（vs 官方 Telegram Android）

| 功能 | 状态 |
|---|---|
| 手机号登录 / 验证码 / 两步验证 / 新号注册 | ✅ 真实模式走 TDLib 授权状态机（含错误提示、密码提示）；演示模式为假校验 |
| 聊天列表：动画搜索按钮（点开弹簧展开搜索框）、文件夹标签（全部/私聊/群组/频道/未读）、归档、置顶、未读角标、静音图标、在线圆点、长按菜单（置顶/静音/归档） | ✅ UI 完成且可交互 |
| 底部导航：聊天 / 联系人 / 通话 / 设置（未读总数角标） | ✅（官方为抽屉式；底部栏是 Telegram X 风格的现代做法，更贴合 Material 3） |
| 聊天界面：气泡、日期分隔、已发送/已读双勾、回复引用、表情反应、置顶消息条、正在输入 | ✅ UI 完成且可交互 |
| 输入栏：表情/贴纸/GIF 三页签玻璃面板、附件面板（相册/文件/位置/联系人/投票）、语音/发送切换、回复/编辑状态条 | ✅ 贴纸/GIF 真实模式已接 TDLib（见 0.4.0 说明）；附件实际发送未接 |
| 长按消息菜单：快速反应、回复、复制、转发、编辑、置顶、删除 | ✅ 回复/编辑/删除/反应真实模式已接 TDLib（转发/置顶消息为演示提示） |
| 资料页：头像、简介/用户名/电话、通知开关、媒体/文件/链接/语音标签、群成员列表 | ✅ UI 完成（真实模式显示用户名/电话/成员数；媒体内容未接） |
| 联系人、新建群组/频道入口、新消息 | ✅ UI 完成 |
| 收藏夹（Saved Messages） | ✅ |
| 全局搜索、已归档对话页 | ✅ UI 完成 |
| 设置：账号头、外观（动态取色/主题模式）、后端切换、api 凭据、通知、隐私、数据与存储、语言、退出登录 | ✅ 外观/后端/退出真实生效，其余为官方同款入口页 |
| 通话记录页 | ✅ UI 完成（真实通话 VoIP 未接，真实模式列表为空） |
| 真实聊天列表（主列表+归档、置顶、未读、静音、在线、正在输入） | ✅ TDLib 已接（LoadChats + 实时更新） |
| 真实收发文本 / 历史记录（最近 50 条）/ 已读回执 / 反应 / 编辑 / 删除 | ✅ TDLib 已接 |
| 置顶/静音/归档、联系人、收藏夹、退出登录 | ✅ TDLib 已接 |
| 贴纸 / GIF 消息 | ✅ 真实模式可收发（贴纸包列表、@gif 搜索、缩略图下载显示）；动画贴纸显示静态图/emoji，GIF 显示缩略图不播放 mp4 |
| 图片/文件/语音等其他媒体消息 | ⚠️ 收到时显示占位文字（如 `[图片] 说明`），不下载不预览；发送未接 |
| 媒体实际收发、Stories、Bot 键盘、支付、秘密聊天界面、通话 VoIP、邮箱验证码/扫码登录 | ❌ 未做，逐步补 |

## 架构

```
app/src/main/java/app/tgcompose/
├── MainActivity.kt            # 单 Activity 入口
├── AppContainer.kt            # 手工 DI：持有演示/TDLib 两个后端并切换
├── data/
│   ├── model/Models.kt        # Chat / Message / Contact / AuthState 等模型
│   ├── SettingsStore.kt       # 外观设置持久化
│   ├── ApiCredentialsStore.kt # 模式选择 + 用户自己的 api_id/api_hash（仅本机）
│   └── repository/
│       ├── TelegramRepository.kt       # 后端抽象接口（UI 只依赖它）
│       ├── FakeTelegramRepository.kt   # 演示数据后端
│       └── TdlibTelegramRepository.kt  # 真实后端：TDLib 授权/聊天/消息/更新映射
└── ui/
    ├── theme/Theme.kt         # Material 3 + 动态取色
    ├── ViewModels.kt          # MVVM：ViewModel + StateFlow
    ├── navigation/AppNav.kt   # Compose Navigation + 底部栏
    ├── components/Avatar.kt   # 首字母彩色头像（确定性配色）
    └── screens/               # 登录 / 聊天列表 / 聊天 / 资料 / 联系人 / 通话 / 设置
```

技术栈：Kotlin 2.0、Jetpack Compose（BOM 2024.12）、Material 3、Navigation Compose、
Lifecycle ViewModel、Coroutines/StateFlow；minSdk 26、target/compileSdk 35、Gradle 版本目录。

## 真实模式（TDLib 登录真实账号）

TDLib 原生库来自 Maven Central 的预编译包
[`io.github.tdlib-android:core:0.1.7`](https://central.sonatype.com/artifact/io.github.tdlib-android/core)
（`libtdjni.so` 含 arm64-v8a / armeabi-v7a / x86 / x86_64，Java API 为官方
`org.drinkless.tdlib.Client` / `TdApi`），已在 `gradle/libs.versions.toml` 声明，
构建时自动下载，不用自己编译 C++。代价是 APK 体积较大（四个 ABI 的 .so 未压缩约 86MB）；
正式分发时可用 ABI splits / App Bundle 按设备下发。

使用步骤：

1. **申请自己的 API 凭据**：登录 <https://my.telegram.org> → *API development tools* →
   创建应用，拿到 `api_id`（数字）和 `api_hash`。每个开发者必须用自己的，
   **不要**把它们写死进代码、提交到 Git 或分享给别人。
2. **在 App 里填写**：登录页点「切换到真实模式（TDLib 登录）」，首次进入会弹出
   api_id / api_hash 填写页；也可以在「设置 → 后端」里切换模式和修改凭据。
   凭据只保存在 App 私有目录的 SharedPreferences 里。已登录时改凭据需重启 App 生效。
3. **登录**：填手机号（带区号）→ 输入验证码（发到已登录的 Telegram 设备或短信）→
   如开启两步验证再输入云端密码。新号码会走注册流程（填名字）。
   登录会话由 TDLib 保存在 App 私有目录（`files/tdlib/`），下次打开自动恢复；
   「设置 → 退出登录」会注销并清除会话。
4. 切回演示模式不会退出真实账号，再切回来仍是登录状态。

安全说明：api_hash 目前以明文存在 App 沙盒内（其他 App 读不到，但 root/备份可读）；
如需更强保护，可换 EncryptedSharedPreferences / Android Keystore。TDLib 数据库未加密
（`databaseEncryptionKey = null`），同理可按需开启。

已知限制：媒体只显示占位文字、不下载；历史只拉最近 50 条；通话、Stories、
Bot 键盘未接；邮箱验证码/扫码确认的账号暂不支持登录（请先在官方客户端完成）。

## 法律与商标说明

- 本项目是**非官方**第三方客户端，与 Telegram 无关联；图标为原创纸飞机矢量图，
  未使用官方 Logo 或商标素材，应用名「TG Compose」亦为自创。
- 接入真实协议时请遵守 Telegram 的
  [API 服务条款](https://core.telegram.org/api/terms)：使用自己的 api_id、
  不得冒充官方应用、尊重用户隐私与平台规则。
- 请勿将他人的 api_id/api_hash、登录会话或聊天数据提交到仓库。

## 许可证

仅供学习与个人使用；如需开源分发，请自行选择许可证并确保符合上述条款。
