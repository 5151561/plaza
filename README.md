# Plaza

一个 Android 客户端，用来浏览和参与 **[bbs1org](https://bbs1.org) 论坛程序**搭建的站点。

它是**多实例**的：站点由用户自己按域名添加，App 里没有写死任何一个论坛。数据来自站点安装的
JSON API 插件（[plaza-bbs1org](https://github.com/5151561/plaza-bbs1org)），不是抓 HTML —— 添加站点时会先
探测它的 `meta` 端点，探不到就说明那个站没装插件。

> **应用标识还没定。** 项目叫 Plaza，但模块仍是 `:bbs1`、applicationId 仍是 `io.github.bbs1`，
> 启动器名称和图标也还是占位值。这不是忘了改：`io.github.plaza.*` 已经是两个库模块的命名空间，
> 把应用挪上去是「这个命名空间怎么切分」的决定，不是一次重命名。发布第一个版本之后 applicationId
> 和签名密钥都不能再改（改了等于抛弃所有已安装用户），所以打 tag 之前先定下来。

## 现在能做什么

- **站点管理** —— 按域名添加、切换、删除站点；添加时先探测插件是否可用。
- **浏览** —— 版块筛选、主题列表、主题详情与回复。
- **登录与写入** —— 每个站点单独的密码登录、发主题、回帖。

正文是客户端渲染的 Markdown。搜索、通知、编辑/删除自己的帖子是接下来的几片 —— 插件端三样都已经提供了。

## 构建

需要 JDK 21 和 Android SDK 37，用仓库里的 Gradle wrapper：

```bash
./gradlew :bbs1:assembleDebug
```

提交前跑一遍和 CI 一样的闸门：

```bash
./gradlew spotlessCheck testDebugUnitTest :bbs1:lintDebug :bbs1:assembleDebug
```

还没有发布流程 —— 没有签名密钥，也没有发布过任何版本。

## 模块

| 模块 | 内容 |
|---|---|
| `:bbs1` | 应用本身：`net/` 说插件的 `?a=api&r=<resource>` 协议，`data/` 是仓储与会话，`ui/` 是 Compose 屏幕和 ViewModel |
| `:designsys` | 与具体论坛无关的 Compose 主题、组件、Markdown 编辑器和正文渲染器 |
| `:core` | 非视觉的那一半：HTTP、时钟与调度器、富文本 AST 与 Markdown 解析 |
| `build-logic` | 三个约定插件，承载每个模块共享的 Android 配置 |

依赖方向是单向的：两个库模块看不见应用模块，所以站点相关的类型进不去 —— 这条边界由编译器保证，
不靠评审。

### `:core` 和 `:designsys` 是副本

这两个模块最早写在 [Nodyssey](https://github.com/5151561/nodyssey)（NodeSeek 客户端）仓库里，两个 App
拆成独立仓库时复制了过来。**没有自动同步机制**：两边都需要的修复要手工各打一遍。

这是权衡后的选择，而不是偷懒。共享是单向且稳定的 —— 这个 App 只消费主题和组件，不往回贡献 —— 所以
「发成 Maven 制品」或「挂 submodule」带来的常驻摩擦，比偶尔手工搬一次要贵。如果将来两份副本真的开始
双向共演化，再改用共享仓库；那时候手里有证据，现在只有猜测。

两个模块里有一部分是为另一个 App 留的，在这里是死代码（WebView cookie 桥、GitHub 更新检查、`component/`
的大半）。删掉它们没问题。要保住的是那条**边界**本身。
