# 多版本构建

项目用 Stonecutter 维护一套源码，生成四个目标。代码怎样分层、版本差异写在哪里，见 [代码结构](ARCHITECTURE.md)。

| 目标 | 构建后端 | Java | 加载器 | GeckoLib | Curios | JEI | Patchouli |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `1.20.1-forge` | Architectury Loom | 17 | Forge 47.3.22 | 4.4.4 | 5.14.1 | 15.20.0.105 | 84 |
| `1.21.1-neoforge` | ModStitch + ModDevGradle | 21 | NeoForge 21.1.233 | 4.9.2 | 9.5.1 | 19.25.0.322 | 92 |
| `26.1.2-neoforge` | ModStitch + ModDevGradle | 25 | NeoForge 26.1.2.130 | 5.5.3 | 15.0.1 | 29.54.0.123 | 94（测试版） |
| `26.4.1-neoforge` | ModStitch + ModDevGradle | 25 | NeoForge 26.4.1.5-beta | 5.6 | 18.0.0-beta.2 | 32.5.0.18（测试版） | 没有 |

版本号集中在 `versions/<目标>/gradle.properties`。Gradle 自身使用 Java 25（`gradle/gradle-daemon-jvm.properties`），与各目标编译和运行用的 Java 无关；首次构建会下载缺少的 JDK 和 Minecraft 开发依赖。

26.4.1 的 NeoForge、Curios 和 JEI 目前只有测试版，它们更新时可能需要跟着修改代码。Patchouli 没有 26.4.1 的版本，所以这个目标没有指南书；书的合成配方带有“已安装 Patchouli”的条件，不会报错。蚀空的手册在这里用纯暗和普通的书合成，打开的是模组自带的界面。

## 构建与运行

```powershell
# 一次构建全部目标
.\gradlew.bat buildAllVersions

# 单个目标
.\gradlew.bat :26.4.1-neoforge:build
.\gradlew.bat :26.4.1-neoforge:runClient
.\gradlew.bat :26.4.1-neoforge:runServer
```

发行包在 `versions/<目标>/build/libs/`。

各目标的运行目录互相独立，因为旧版本打不开新版本的存档：Forge 用 `run/`，1.21.1 用 `run/neoforge/`，之后的版本用 `run/neoforge-<版本>/`。可以用 `'-Pdustandash.runDir=相对项目根目录的路径'` 另行指定。

发布见 [发布说明](PUBLISHING.md)。

## 源码与版本

`1.20.1-forge` 是 Stonecutter 的活动版本，源码里直接可见的就是它的代码；其他版本的代码写在条件注释里，并且只写在 `platform` 包中。各目标编译的源码由 Stonecutter 生成到 `versions/<目标>/build/generated/stonecutter/`，不要修改那里的文件。

条件的写法：`forge`、`neoforge` 判断加载器，`>=26.1`、`<26.1`、`>=26.4` 判断版本。

## 资源

资源只有一份，采用 Forge 1.20.1 的格式：手写的在 `src/main/resources`，生成的在 `src/generated/resources`。生成的文件由 `:1.20.1-forge:runData` 更新，数据生成只在这个目标存在。

构建 NeoForge 目标时，`gradle/neoforge-resources.gradle.kts` 转换打包用的副本，不改动来源：

- 数据目录改为单数，`pack.mcmeta` 换成对应版本的格式号。
- 公共标签从 `forge` 改到 `c`，其中 `cobblestone`、`glass`、`gravel`、`obsidian`、`sand`、`stone` 换成新的复数名称。
- 改名的原版物品：`grass`、`scute`，26.1 起还有 `chain`。
- 配方结果的 `item` 改为 `id`，切石机配方的数量移进结果；条件配方改为 `neoforge:conditions`。
- 进度图标的 `item` 改为 `id`，附带的 NBT 改为组件。
- 要求物品 NBT 的原料改为组件原料；中子数量这种只看一部分数据的原料改为本模组的 `dustandash:custom_data`。
- 指南书的合成配方改为普通无序配方，并加上“已安装 Patchouli”的条件；以指南书为原料时，按组件 `patchouli:book` 认出是哪一本。

从 26.1 起另外：

- 原料改用简写，例如 `"#c:ingots"`。
- 每个物品生成一个 `items/<名称>.json`，每套盔甲生成一个 `equipment/<名称>.json`。
- GeckoLib 的模型和动画移到 `geckolib/`。
- 进度背景改用不带 `textures/` 和 `.png` 的写法。
- 检查模型：面的 UV 超出贴图（0 到 16）时构建报错，因为新版本不载入这样的模型。

着色器不转换，因为各版本声明输入的写法不同。画面的算法只有一份，在 `shaders/include/outside.glsl`；`shaders/core` 里的外壳各版本一套：`outside`（1.20.1 和 1.21.1）、`outside_26_1`、`outside_26_4`，由 `platform.client.Outside` 选用。界面上的洞同样只有一份算法，在 `outside_hole.glsl`，外壳是 `outside_hole`、`outside_hole_26_1`、`outside_hole_26_4`。物品图标用的 `outside_icon` 只有 1.20.1 和 1.21.1 需要，26.x 沿用方块的外壳。

父级是 `dustandash:outside_icon` 的物品模型，在 1.20.1 和 1.21.1 由同名的几何加载器读取；从 26.1 起，构建脚本把它们写成同名的物品模型类型，并把父级换回 `minecraft:item/generated`。

蚀空的手册没有自己的条目文件：`gradle/unwritten-book.gradle.kts` 在每个目标打包时复制指南书的条目，再给其中六篇加上黑页。只属于它的一篇在 `patchouli_books/unwritten_book`。

新增带 NBT 的配方时，如果转换脚本不认识这种 NBT，构建会报错，需要在脚本的 `components` 里补上对应的组件。

`placeholder` 的配方一次产出 2 个，而物品本身不可堆叠。NeoForge 会拒绝这样的结果，所以脚本给它加上 `minecraft:max_stack_size=2`。

## 游戏内测试

测试在真正的服务器里运行，写在 `dev/gametest`，四个目标使用同一套：

```powershell
.\gradlew.bat :1.20.1-forge:runGameTestServer
.\gradlew.bat :1.21.1-neoforge:runGameTestServer
.\gradlew.bat :26.1.2-neoforge:runGameTestServer
.\gradlew.bat :26.4.1-neoforge:runGameTestServer
```

服务器在 `run/gametest/<目标>/` 里建立空白世界，跑完自动退出，有测试失败时 Gradle 任务也失败。它取代了以前的 `-Pdustandash.smokeChecks`，不需要准备 `eula.txt`，也不会留在发行包里。

| 测试 | 检查的内容 |
| --- | --- |
| `recipe/*` | 四种机器共 123 个配方全部载入，经网络往返后不变，展示的物品确实能用；工作台配方能用展示的物品合成；饰品的电解配方不用剑 |
| `item/*` | 武器计数、中子数量、不可破坏 |
| `equipment/*` | 连续命中、附魔、饰品属性、纳米机器能改造什么；GeckoLib 武器的动画齐全、互不牵动；疾風迅雷的射击与释放、鲜血君王的充能消耗和产出，闪电特效会自行消失；园外之隙打够伤害才展开，每个目标只有一次，使里面的人变慢并定时结算，佩戴者不受影响，走过的地方留着，存档后接着来，目标死后消失；名字和死亡消息里的“园外”用的是专门的组件 |
| `machine/*` | 各机器的库存经存档恢复后不变；聚合方块自动收集什么；物品发送器送出物品而留下占位符，送出后所在区块会存档 |
| `centrifuge/*` | 四档加速器的六面邻接、取最高档、实际加工时长；存档后接着加工，加工途中拆除时掉落原料 |
| `recycler/*` | 回收器的连接方向、收集范围、满库存、六面存取、按钮、存档、掉落 |
| `reactor/*` | 最小反应堆的结构判定、可用的墙体、燃料与冷却剂槽位、中子槽、光、黑、无之结晶的制作、运行、能量接口 |
| `boss/*` | 最终 Boss 只在有方块的地方被打中，环境伤害无效而 `/kill` 有效；一击最多打空一个阶段，四个阶段能走到底；存档后从原来的阶段接着打；发给客户端的招式能还原；附近没人时不行动也不消失；每招伤害按“固定值＋攻击力百分比”计算，盾牌挡得住正面的一击；飞着的玩家被打中会坠下，片刻后能再飞；弯地使人变慢，合边能从一边走到对面；死亡消息按阶段不同，击倒它的人得到进度；限制了召唤维度时，在名单以外的维度不会出现，已经在场的不受影响；多一名对手就多一份生命，有人离开也不减；它的身体踩得住，站在上面的人不会被服务端踢出去，出手时被甩下来 |
| `rite/*` | 祭坛齐了仪式才开始，刚搭好就重启也不漏；祭坛的两块合成一块，中途拆掉就各自回来；沿白线走完一圈，地面以上清空、坑洼填平，箱子留在原位；游戏中途停止后从原来的一步接着来，方块不丢也不多；没人理会就自行结束，宝石和结晶掉回来；收拢的圈要跳过去；赢了方块全部归还，献出的宝石、结晶和灰尘源不再回来，祭坛只剩一块黑曜石；输了只需重新献血和刻名；两场仪式不能靠得太近；数据包能换材料、删步骤、加步骤，其他模组的步骤和监听器都会被叫到，写错的文件不会被采用；每个参战的人各得一份奖励，造出来的东西缩成摆件，能放下也能收回；游戏升级到新版本以后，收走的方块仍认得出来 |
| `chapter/*` | 没有蚀空的手册就读不到黑页；六页读完、带着锋利的燧石片才能献血，只能献一次，扣血并留下染血的燧石片 |
| `sound/*` | 代码里声明的音效和 `sounds.json` 一一对应；“使用旧音效”要播放的原版音效在这个版本里都存在 |

改动代码后还应运行架构测试：`.\gradlew.bat :1.20.1-forge:test`。

测试不覆盖画面。发布前仍需在客户端里检查机器界面、GeckoLib 武器、盔甲和饰品的外观、HUD、JEI 和指南书，并实际联机。

## 各版本的差别

- 26.4.1 没有指南书。
- 从 1.21.1 起，物品能接受哪些附魔由标签决定，盔甲也因此可以加锻造纹饰。
- 26.4.1 的加载器把 `common` 类配置改名为 `local`；本模组仍使用 `dustandash-common.toml`，各版本的配置文件名称一致。

## 新增一个版本

1. 在 `settings.gradle.kts` 里加上目标，在 `versions/<目标>/gradle.properties` 里填写依赖版本、版本范围和资源格式号（`vers.packFormat`，26.1 起写成 `资源..数据`）。没有 Patchouli 时把 `deps.patchouli` 留空。
2. 运行 `:<目标>:compileJava`，在 `platform` 里补上缺少的分支。
3. 运行 `:<目标>:runGameTestServer`，再启动客户端检查画面。
4. 更新本文件、[发布说明](PUBLISHING.md) 和 `CHANGELOG.md`。
