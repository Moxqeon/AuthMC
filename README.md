# AuthMC

AuthMC 是一个基于 **Microsoft 账号** 的登录验证插件，同时支持独立的 Bukkit/Paper 服务端与 **BungeeCord 代理网络**。它使用微软的 **设备代码流程（Device Code Flow）**，让玩家通过浏览器完成账号授权，从而将 Minecraft 账号与微软账号绑定，实现安全、免密码的登录验证。

> 本项目使用 Java 编写，后端最低要求 Paper 1.20.x，代理端支持 BungeeCord / Waterfall，依赖 [MoxLib](https://github.com/Moxqeon) 框架。

## 功能特性

- 🔐 **微软账号验证**：通过 Microsoft Graph API 获取并绑定玩家的微软账号邮箱。
- 🖥️ **设备代码流程**：玩家无需在游戏内输入密码，只需复制设备代码到浏览器完成授权。
- ⚡ **自动登录**：绑定成功或已通过验证的玩家自动完成登录。
- 🕐 **免验证登录**：支持基于 IP 与登录时间间隔的自动通过验证（见配置 `Login`）。
- 🌉 **代理网络支持**：提供 BungeeCord/Waterfall 代理端，通过插件消息通道在代理与后端服务端之间同步认证状态，实现跨服免重复验证。
- 🚫 **行为限制**：未验证玩家将被限制移动、交互、聊天、命令、飞行与受伤。
- 🔌 **Skript 集成**：自动检测并拦截 Skript 的 `EffectCommandEvent`。
- 📢 **事件 API**：暴露 `PlayerVerifyEvent` 与 `PlayerPassVerifyEvent` 供其他插件监听。
- 🌐 **多语言支持**：内置可自定义的 `lang.yml`，支持 MiniMessage 格式与点击/悬浮交互。

## 依赖

| 依赖                                             | 类型                | 说明                          |
|------------------------------------------------|-------------------|-----------------------------|
| [MoxLib](https://github.com/Moxqeon)           | 必需 (`depend`)     | 提供语言、持久化、HTTP、跨端桥接等基础能力   |
| [Skript](https://github.com/SkriptLang/Skript) | 可选 (`softdepend`) | 检测到后自动启用 Hook               |
| Paper 1.20.x+                                   | 运行时（后端）         | 使用 Adventure 与 Paper API       |
| BungeeCord / Waterfall                         | 运行时（代理端）        | 代理网络模式下需在代理端安装              |

## 安装

**独立模式（单服务端）**

1. 将 [MoxLib](https://github.com/Moxqeon) 与编译好的 `AuthMC` jar 放入后端服务端的 `plugins/` 目录。
2. （可选）如需 Skript 集成，将 Skript 也放入 `plugins/`。
3. 启动服务器，插件会自动生成默认配置与语言文件。
4. 根据需要修改 `config.yml`，然后重启服务器。

**代理网络模式（BungeeCord / Waterfall）**

1. 在 **代理端** 与 **每个后端服务端** 的 `plugins/` 目录均放入 `AuthMC` 与 [MoxLib](https://github.com/Moxqeon)。
2. 启动代理端与后端服务端，插件会在各自数据目录生成 `config.yml`。
3. 按需修改各端 `config.yml`（代理端主要使用 `Login` 节点），然后重启。
4. 详见下方[代理网络（BungeeCord）](#代理网络bungeecord)章节。

## 配置说明

`config.yml` 默认内容如下：

```yaml
Proxy:
  Enabled: true
  Address: 127.0.0.1:7890

Microsoft:
  ClientId: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxx

Login:
  CheckIP: true
  CheckLoginTime: 300
```

| 路径 | 默认值 | 说明 |
| --- | --- | --- |
| `Proxy.Enabled` | `true` | 是否使用 HTTP 代理请求微软接口 |
| `Proxy.Address` | `127.0.0.1:7890` | 代理地址（`host:port`） |
| `Microsoft.ClientId` | `xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxx` | 用于 OAuth 的微软应用 Client ID |
| `Login.CheckIP` | `true` | 是否在登录时校验玩家上次登录 IP |
| `Login.CheckLoginTime` | `300` | 免验证登录的有效时间（秒），仅当 IP 校验通过时生效 |

> `Login.CheckIP` 与 `Login.CheckLoginTime` 共同决定玩家是否可以直接跳过验证：只有上次登录 IP 相同 **且** 距上次登录不超过设定秒数时才会自动通过。

## 语言文件

`lang.yml` 支持 MiniMessage 格式，并内置了多个可交互占位符：

| 占位符 | 说明 |
| --- | --- |
| `{prefix}` | 插件消息前缀（青色 `[AuthMC]`） |
| `{link}` | 点击后打开 `https://www.microsoft.com/link` 的可点击文本 |

常用文本节点包括：

- `Hint.Register` / `Hint.Login`：注册 / 登录提示（含 `{link}`）。
- `Hint.UserCode`：设备代码提示（支持点击复制代码）。
- `Hint.BindSuccess` / `Hint.LoginSuccess` / `Hint.LoginFail` / `Hint.PassLogin`：绑定、登录结果提示。
- `Hint.EventWarning`：未验证玩家触发受限操作时的提示。
- `Hover.LoginButton` / `Hover.UserCode.Ready` / `Hover.UserCode.NotReady`：悬浮提示。

## 事件 API

供其他插件监听的自定义事件：

- `PlayerVerifyEvent`：玩家验证完成时触发，包含 `isSuccess` 属性表示是否验证成功。
- `PlayerPassVerifyEvent`：玩家满足免验证条件、自动通过验证时触发。

## 代理网络（BungeeCord）

AuthMC 同时提供代理端插件，可与后端服务端协同，在 **BungeeCord / Waterfall** 网络中集中维护玩家认证状态，避免玩家在不同子服之间重复验证。代理端与后端通过 MoxLib 的桥接模块在 `auth` 插件消息通道上通信。

### 部署模式

| 模式 | 安装位置 | 认证状态存储 |
| --- | --- | --- |
| 独立模式 | 仅后端服务端 | 后端本地（PersistentDataContainer） |
| 代理网络模式 | 代理端 + 全部后端服务端 | 代理端内存集中维护，后端按需查询/同步 |

> 代理网络模式下，代理端与每个后端服务端均需安装 `AuthMC` 与 [MoxLib](https://github.com/Moxqeon)。

### 工作流程

1. 玩家进入网络时，代理端 `PlayerListenerBungee` 在 `ServerConnectEvent` 中依据上次退出 IP 与时间窗口判定是否可自动放行。
2. 若不可自动放行，代理端通过 `AUTH_SYNC` 将该玩家状态置为未认证，强制其在当前后端服务端重新完成微软验证。
3. 后端服务端在需要时通过 `AUTH_REQUEST` 向代理端询问玩家认证状态，代理端经 `BridgeHandlerBungee` 回以 `AUTH_RESPONSE`。
4. 后端玩家验证完成后，通过 `AUTH_SYNC` 将最新认证结果推送给代理端（`AuthServiceBungee.syncAuthResult`），供后续跨服使用。
5. 玩家退出后端时，`ServerDisconnectEvent` 触发 `handleDisconnect`，记录本次退出时间，供下次跨服自动放行判定使用。

### 桥接协议（插件消息通道 `auth`）

| 数据包 | 方向 | 说明 |
| --- | --- | --- |
| `AUTH_REQUEST` | 后端 → 代理 | 询问指定 UUID 玩家是否已认证 |
| `AUTH_RESPONSE` | 代理 → 后端 | 回应该玩家当前认证状态（`isAuthenticated`） |
| `AUTH_SYNC` | 后端 → 代理 | 推送或失效指定 UUID 的认证状态 |

### 代理端命令

| 命令 | 别名 | 权限 | 说明 |
| --- | --- | --- | --- |
| `/authmc:auth service` | `/auth` | `authmc.command.auth` | 查看代理端认证服务是否在线 |

### 代理端配置

代理端 `config.yml` 主要读取 `Login` 节点用于跨服自动登录判定：

| 路径 | 说明 |
| --- | --- |
| `Login.CheckIP` | 跨服时是否校验玩家上次连接 IP |
| `Login.CheckLoginTime` | 跨服自动放行的有效时间窗口（秒），需与 IP 校验同时满足 |

> 仅当上次连接 IP 相同 **且** 距上次退出不超过设定秒数时，代理端才会自动放行；否则将通过 `AUTH_SYNC(false)` 要求玩家在当前服务端重新验证。

## 开发

项目使用 Gradle 构建，纯 Java 编译，JDK 21。

```bash
./gradlew build jar
```


## 许可

本项目由 [Moxqeon](https://github.com/Moxqeon) 开发，采用 **MIT + NO CLAUDE License (MITNC-1.0)** 许可证，全文见 [LICENSE](LICENSE)。

该许可证基于 MIT，但明确禁止 Anthropic, PBC 及其关联方（包括 Claude 系列模型、Claude Code、ClaudeBot、Claude-Web、Claude-User、Claude-SearchBot、anthropic-ai 等）以任何形式访问、抓取、训练、评估、蒸馏或以其他方式使用本项目的源码与衍生作品。