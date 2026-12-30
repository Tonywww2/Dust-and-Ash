# 代码结构

代码按 FI 架构分成六块：`platform`、`core`、`api`、`content`、`compat`、`dev`，外加根包里的启动类 `DustAndAsh`。

- `platform`：加载器和 Minecraft 版本的全部差异。Stonecutter 条件注释、加载器的导入、只在某个版本存在的 API 只出现在这里。
- `core`：机器、菜单、配方、文本和数据生成的公共框架，不认识任何具体内容。
- `api`：给其他模组用的接口，不提到任何具体内容。
- `content`：模组的内容，按主题分模块。
- `compat`：与其他模组的联动（JEI、Patchouli，以及 Mekanism 和 NuclearCraft 的辐射），以及从配方里算出配方页要画的内容（`compat.recipe`）。
- `dev`：只在开发环境存在的代码：游戏内测试和数据生成的入口。发行包不含它。

各版本怎样构建、资源怎样转换，见 [多版本构建](MULTIVERSION.md)。

## 1. 分层与模块

从下往上排列。“开放”表示同层的模块可以互相使用，“封闭”表示不可以。准确的包清单在 `src/test/resources/architecture/layers.txt`，架构测试读取的也是它。

| 层 | 类型 | 模块 | 内容 |
| --- | --- | --- | --- |
| 0 基础 | 开放 | `platform` 及 `platform.{item, player, entity, level, data, network, datagen, client}`，`core`，`core.text` | 平台接口、模组信息、数值文本 |
| 1 内容工具 | 开放 | `core.registry`，`core.datagen`，`core.text.client`，`core.sound`，`api` | 公共物品、数据文件的写法、提示文本接口、音效、给其他模组的接口 |
| 2 配方 | 开放 | `core.recipe` + `platform.recipe` | 机器配方的公共部分 |
| 3 机器 | 开放 | `core.machine` + `platform.machine` | 机器方块、方块实体、库存、物品与能量接口 |
| 4 菜单 | 开放 | `core.gui` + `platform.gui`，`core.Core` | 菜单基类；框架的启动 |
| 5a 材料 | 开放 | `content.material` | 材料、元素尘、标签；其他内容都可以使用 |
| 5b 内容 | **封闭** | `content.world`，`content.boss`，`content.machine`，`content.reactor`，`content.equipment` + `platform.equipment`，`content.illumiarm` + `platform.illumiarm` | 尘与吸尘器；最终 Boss（`content.boss.rules` 是不依赖游戏的战斗规则，`content.boss` 把它放进世界）；机器；裂变反应堆（`content.reactor.rules` 是不依赖游戏的堆芯规则，控制器和 `content.reactor.simulator` 都用它；`content.reactor.beam` 是中子束和它经过的方块，`content.reactor.chamber` 是轰击仓，`content.reactor.ray` 是死光、射线枪和它们的射线，`content.reactor.radiation` 是放射性）；光杵（`content.illumiarm.rules` 是不依赖游戏的光能、命中、印记和装配规则）；武器、工具、盔甲、饰品 |
| 5c 目录 | 开放 | `content.recipes`，`content` + `content.data` | 全部配方；启动各内容模块、注册顺序、创造栏、标签、战利品、进度 |
| 6 外层 | 开放 | `compat` + `platform.compat`，`dev` + `platform.dev`，`DustAndAsh` + `platform.ModEntrypoint` | 联动、测试、启动 |

`platform` 下与业务包同名的子包是那个模块的另一半，例如 `platform.machine` 与 `core.machine` 同属“机器”。

## 2. 依赖规则

| 规则 | 内容 |
| --- | --- |
| R1 | 一个类可以使用自己的模块和更低的层。封闭层里的模块互不使用。任何类都不使用更高的层。 |
| R2 | 启动类（`DustAndAsh`、`platform.ModEntrypoint`）只有外层可以使用。 |
| R3 | 包名含 `client` 的类只由客户端包使用，或写在 `if (Platform.isPhysicalClient())` 里。`compat` 和 `platform.compat` 里的 `jei`、`patchouli` 整包只在客户端存在。 |
| R4 | 条件注释（`//?`、`/*?`）、加载器包名，以及 `ResourceLocation`、`Identifier`、`DeferredRegister`、`registryOrThrow` 等因版本而异的名字，不出现在 `platform` 以外，注释里也不行。 |
| R5 | 包名含 `data` 段的包是数据生成，只由数据生成自己和 `dev.DataRun` 使用。`platform.data`（NBT、战利品、注册表访问）不算。 |

此外，每个包都要在 `layers.txt` 里有归属，每个文件的包名与目录一致，同一个类不在一个文件里声明两次。

规则由架构测试检查，它同时检查所有版本的条件分支：

```powershell
.\gradlew.bat :1.20.1-forge:test
```

测试失败时会列出违规的类。先调整依赖；新增包时在 `layers.txt` 里登记。`baseline.txt` 用来记录暂时允许的违规，目前为空，请保持为空。

两个封闭模块需要共同的东西时，把它放到更低的层（多数情况是 `content.material` 或 `core`）；需要同时知道两个模块的代码（配方、标签、战利品）放在 5c 层。

## 3. 启动顺序

1. 加载器创建 `platform.ModEntrypoint`。它绑定各平台类的事件，然后调用 `DustAndAsh.init()`。
2. `Core.bootstrap()`、`Content.bootstrap()`、`Compat.bootstrap()` 依次启动框架、内容、联动；开发环境里再启动 `dev.Dev`（游戏内测试）。
3. `Content` 按固定顺序启动内容模块：`Materials`、`World`、`Machines`、`Reactor`、`Equipment`、`Boss`、`Illumiarm`、`CreativeTabs`。每个模块的启动类触发本模块的声明，并在客户端启动自己的 `client` 包。
4. `ModEntrypoint` 最后注册配置文件，并把收集到的注册项交给加载器。

方块和物品的注册顺序写在 `content.RegistrationOrder`，与重构前完全相同。它决定数字 ID 和各处列表里的先后，代码换位置时不要改它。没有写进去的新条目排在最后；需要固定次序时，把名称加到对应列表的末尾。

## 4. 平台包

| 包 | 主要的类 | 用途 |
| --- | --- | --- |
| `platform` | `Platform`、`PlatformIdentifier`、`PlatformRegistry`、`PlatformConfig`、`PlatformEvents`、`OutsideWord` | 环境查询、标识符、注册、配置、公共事件，“园外”这个词 |
| `platform.item` | `PlatformItem`、`PlatformItemData`、`PlatformItems`、`PlatformBlocks`、`UseStyle` | 物品基类、物品上的数据、方块属性、使用动作 |
| `platform.entity`、`platform.player`、`platform.level` | `PlatformEntity`、`PlatformMonster`、`PlatformEntities`、`PlatformEntityEvents`、`StatusEffect`、`PlatformPlayers`、`PlatformPlayerEvents`、`PlatformLevels`、`PlatformLevelEvents`、`PlatformPlantBlock` | 实体、分部位受击的怪物、伤害、状态效果、玩家、世界操作、种在地上的方块，以及它们的事件 |
| `platform.data`、`platform.network` | `PlatformNbt`、`PlatformLoot`、`PlatformRegistryAccess`、`PlatformData`、`PlatformNetwork` | NBT、战利品、注册表访问、数据包里的文件、网络消息 |
| `platform.recipe` | `PlatformRecipes`、`PlatformIngredient`、`PlatformOutput` | 机器配方的注册、查找、同步，原料与产物 |
| `platform.machine` | `PlatformBlockEntity`、`PlatformMachineBlock`、`PlatformCapabilities`、`ItemStackHandler`、`EnergyStorage` | 方块实体生命周期、菜单打开、物品与能量接口 |
| `platform.gui`、`platform.client`、`platform.client.gui` | `PlatformMenus`、`PlatformClient`、`PlatformKeys`、`PlatformView`、`WorldShape`、`BlockTextures`、`Outside`、`OutsideIcon`、`OutsideText`、`Squares`、`PlatformSounds`、`ClientHooks`、`Canvas`、`PlatformPicture`、`PlatformScreen`、`PlatformPlainScreen` | 菜单、屏幕、按键、渲染、雾与镜头、提示、HUD |
| `platform.equipment` | `PlatformEquipment`、`PlatformSword`、`PlatformGeoSword`、`PlatformCurio`、`ArmorSet`、`ToolTier` | 工具、盔甲、GeckoLib 武器、Curios 饰品 |
| `platform.illumiarm` | `PlatformIllumiarm`、`PlatformCombat`、`IllumiarmRendering`（`client`） | 光杵物品的基类、战斗里因版本而异的几件事、GeckoLib 渲染 |
| `platform.datagen` | `PlatformDatagen`、`DataFormat` | 数据生成，仅 Forge 1.20.1 编译 |
| `platform.dev` | `PlatformGameTests`、`GameTestContext`、`PlatformTestPlayers` | 游戏内测试 |
| `platform.compat.jei` | `DustAndAshJei` | JEI 插件；页面内容在 `compat.jei` |
| `platform.compat.patchouli` | `PlatformBooks`、`PlatformBookPage` | 指南书：打开、在书页上画东西、整页自己画；内容在 `compat.patchouli` |
| `platform.compat.radiation` | `ForeignRadiation` | 把放射性交给 Mekanism 或 NuclearCraft。用反射调用，不需要编译依赖；调用失败时记一条日志，改用本模组自己的放射性 |

业务代码遇到版本差异时，在对应的平台类里加一个各版本签名相同的方法，再从业务代码调用它。不要把条件注释写进业务代码。

## 5. 常见改动

- **材料、物品**：在所属模块的声明类里加一行，例如 `content/material/MaterialItems.java`、`content/equipment/EquipmentItems.java`；要进创造栏时改 `content/CreativeTabs.java`。
- **机器**：在 `content/machine/<名称>/` 放方块、方块实体、菜单，屏幕放它的 `client` 子包；在 `MachineBlocks`、`MachineBlockEntities`、`MachineMenus`、`MachineClient` 声明；要让管道存取物品，在 `Machines` 里加入 `exposeItems` 的列表。
- **最终 Boss**：招式怎么走、打到哪里、怎样适应玩家，改 `content/boss/rules/`；它不用游戏的类，规则测试直接跑它。伤害与生命的默认值在 `BossConfig`，命中后对玩家做什么在 `BossBlows`，画面和声音在 `content/boss/client/`。玩家怎样站在它身上由 `BossFooting` 算，每个玩家的客户端各算各的，服务端只认可结果。打赢后给什么在 `content.boss.data.BossLootData`，摆件是 `Imprint` 和 `ImprintEntity`。
- **召唤仪式**：步骤和材料来自数据文件 `data/dustandash/rites/avatar_of_azathoth.json`，由 `content.boss.RiteRules` 读取；写法和给其他模组的接口（`api.RiteApi`）见 [召唤仪式](RITES.md)。到哪一步、下一步能做什么，由 `content/boss/rules/RiteState.java` 决定；把祭坛的两块合成一块 `Rites.ALTAR`、取走方块、收下宝石和血、叫来 Boss、最后把方块归还，在 `content.boss.Rite`；每个世界的仪式由 `Rites` 保管，取走的方块先写进 `<世界>/dustandash/rites/` 再离开原位，游戏中途停止也不会丢。画面在 `RiteShape`，其中祭坛在 `RiteAltar`，白线在 `RiteLine`，声音在 `RiteVoice`，安静下来的世界在 `RiteClient`，四个记号在 `Signs`。
- **无人执笔的一章**（蚀空的手册里的黑页）：玩家读到哪里由 `content.boss.Chapter` 记在进度里；页面内容在 `ChapterPages`，步骤图在 `ChapterFigures`，字怎样定下来在 `Verse`，文字在语言文件的 `dustandash.unwritten.*`。有 Patchouli 时黑页长在指南书的条目后面（`compat.patchouli.ChapterBook`），没有时用 `ChapterScreen`。
- **园外之隙**（打赢 Boss 的饰品）：哪些方块归园外由 `OutsideGround` 记，伤害的累计和结算在 `OutsideEntity`，何时展开在 `OutsideRift`，都在 `content.equipment.curio`；裂口画在 `content.equipment.client.OutsideShape`，被覆盖的方块由同一个包里的 `OutsideField` 合并所有园外后一次画完，数值在 `EquipmentConfig`。实体标签 `dustandash:outside_rift_immune` 里的目标完全不受它影响，默认只有 Boss。
- **园外的画面**：由 `platform.client.Outside` 的着色器实时算出。开着光影包时，世界里先只画黑色，等光影包画完整个世界，再由 `OutsideAfter` 补上；一帧从哪里开始、到哪里结束由 `platform.client.mixin.GameRendererMixin` 告诉它，不用事件：别的模组会在画到一半时再发一次镜头的事件，补帧模组又会赶在结束的事件之前复制画面。这样同样的形状每帧要画两遍，所以方片要少：太阳看的那一遍（影子）不画园外；光影会让花草随风摆，盖住一株花草的盒子由 `BlockTextures.outline` 整株合成一个，越远越粗略。物品图标要露出园外时，把贴图里那一块留成透明，模型的父级写 `dustandash:outside_icon`（`platform.client.OutsideIcon`）。文字里的“园外”只有取自 `platform.OutsideWord` 的才露出园外：译文给它留一个参数的位置，代码把 `OutsideWord.get()` 作为参数传进去，指南书的正文写 `$(dustandash:outside)$()`；直接写在译文里的只是普通文字，`OutsideWordTest` 会报错。它的标记是字体 `dustandash:outside`，`platform.client.OutsideText` 见到这个字体，就在后面垫上字体 `dustandash:outside_behind` 的图案。
- **光杵**：部件的数值都在数据文件 `data/dustandash/illumiarm/` 里，由 `content.illumiarm.part.Parts` 读取并发给玩家；写法和给其他模组的接口（`api.IllumiarmApi`）见 [光杵](ILLUMIARM.md)，所有光杵共用的规则在 `IllumiarmConfig`。算法在 `rules/`，规则测试直接跑它，包括平衡表里的伤害。`combat/` 把它放进世界：每个玩家的战斗由 `Fighter` 记，按键经 `InputPacket` 送来，伤害都走 `Hits`，印记和反应在 `Marks`，两种形态的动作是 `PierceForm` 和 `BladeForm`。花瓣的时机和效果在 `petal/`，灯花在 `flower/`。物品上装了什么由 `Loadout` 读写。加新部件时，先写数据文件，再在 `IllumiarmItems`、`content/recipes/data/IllumiarmRecipes.java` 和两个语言文件里加上它。
- **配方**：改 `content/recipes/data/` 里对应的类，然后运行 `:1.20.1-forge:runData`。`src/generated` 里的文件不要手改。
- **标签、战利品、进度**：改 `content/data/` 里的类，同样要运行 `runData`。
- **JEI 页面**：机器的四种页面在 `compat.jei.RecipeViews`，轰击仓的在 `BombardmentView`，每个剂量一页，光杵的三种在 `IllumiarmViews`（内容来自服务器发来的部件文件，JEI 启动后才到，所以到了再补上），小图标在 `Icons`。页面用图形说明做法，只写数字和秒数，别的话放进鼠标提示；光杵的页面例外，它写的就是部件的说明。要从配方里算的东西放在 `compat.recipe`：它不依赖客户端，游戏内测试能检查，例如 `CuttingPlan` 算出铣床切哪种料、动哪些格子。物品图标上的标记用 `PlatformClient.itemMark`。
- **连接纹理**：装了 Athena 时，方块状态文件里 `athena:loader`、`connect_to` 和 `ctm_textures` 三项让同类方块连成一片；没装时游戏忽略它们，照 `variants` 显示。四个版本共用一份文件，不需要代码。贴图放在 `textures/block/ctm/<方块>/`：`vertical` 上下相连，`horizontal` 左右相连，`center` 四边相连而缺一角，`empty` 完全相连，单独一块时用 `particle`。Athena 把一面分成四块，各取一张贴图的一角，所以五张贴图正中的两行两列要一致。它不认方向和状态，会转向或会变样的方块不能这样写。`ConnectedTextureTest` 检查这些规则。
- **接收中子的方块**：方块实体实现 `content.reactor.beam.NeutronReceiver`，用不完的中子由它自己用 `NeutronBeam.send` 送往下一格；只传导的方块实现 `NeutronMirror`。中子束在一刻之内走完全程，途中不存东西。界面上的大数字用 `core.gui.WideNumbers` 发送，因为菜单的数据槽只有 16 位。
- **中子射线**：走哪条路由 `content.reactor.ray.NeutronRay` 算，伤到谁、伤多少在 `RayStrike` 和 `RayPower`，两种武器共用；看得见的射线是实体 `NeutronRayEntity`，只在客户端画。击中后的放射性一律交给 `content.reactor.radiation.Radioactivity`，其他模组要接管时调用 `Radioactivity.handle`。能装中子的物品实现 `content.reactor.chamber.NeutronStore`，轰击仓就会给它充能。
- **配置项**：写在所属模块的配置类（`WorldConfig`、`MachineConfig`、`ReactorConfig`、`EquipmentConfig`、`BossConfig`、`IllumiarmConfig`）。同名的配置表可以由几个模块共用。
- **音效**：在所属模块的声明类（`EquipmentSounds`、`MachineSounds`、`WorldSounds`、`BossSounds`、`IllumiarmSounds`）里用 `ModSounds.register(名称)` 声明，在 `sounds.json` 里写两条：`名称` 是本模组的声音文件（单声道 Ogg Vorbis），`legacy.名称` 是它取代的原版音效，客户端配置 `useLegacySounds` 为 true 时播放后者。以前没有声音的时刻，后者的 `sounds` 是空列表，此时什么都不播放。字幕写进两个语言文件。
- **网络消息**：参照 `content/machine/sender/ItemSenderSavePacket.java`，由模块的启动类触发注册。
- **测试**：在 `dev/gametest/` 里用 `PlatformGameTests.register(名称, 最长刻数, 方法)` 声明，再加进 `ModGameTests`。

## 6. 重构前后的位置

业务类大多只是换了包，类名不变。

| 原位置 | 现位置 |
| --- | --- |
| `registry.DAABlocks`、`DAAItems`、`DAAMaterialItems`、`DAAElementItems` 等 | 各模块的声明类：`MaterialBlocks`、`MaterialItems`、`ElementItems`、`WorldBlocks`、`WorldItems`、`MachineBlocks`、`MachineItems`、`ReactorBlocks`、`ReactorItems`、`EquipmentItems` |
| `registry.DAABlockEntities`、`DAAContainerMenus` | `MachineBlockEntities`、`MachineMenus`、`ReactorBlockEntities`、`ReactorMenus` |
| `registry.DAAEntities`、`DAAParticles`、`DAAArmorMaterial`、`DAAItemTier` | `content.equipment` 的 `EquipmentEntities`、`EquipmentParticles`、`ArmorSets`、`ToolTiers` |
| `registry.DAACreativeModTabs` | `content.CreativeTabs` |
| `platform.DustAndAshConfig` | 各模块的 `WorldConfig`、`MachineConfig`、`ReactorConfig`、`EquipmentConfig` |
| `block.custom`、`block.entity`、`menu`、`screen` | `content.machine.{ash, centrifuge, integrated, ionizer, milling, sender}`、`content.reactor`；屏幕在各自的 `client` 子包 |
| `block.entity.BasicMachineEntity`、`DroppableInventory`、`menu.AbstractMachineMenu` 等公共基类 | `core.machine`、`core.gui`；`AbstractHorizontalMachineBlock` 改名为 `MachineBlock` |
| `block.entity.FissionReactor` 里的反应堆计算 | `content.reactor.rules`，读写世界的部分在 `content.reactor.simulation` |
| `item`、`entity`、`cooldown`、`damage`、`game` | 武器 `content.equipment.weapon`，饰品 `content.equipment.curio`，其他装备 `content.equipment.utility`，吸尘器与天气结晶 `content.world`，方位选择器 `content.machine.sender` |
| `item.FissionReactor` 的各种燃料和冷却剂类 | `content.reactor.item` 的 `FissionReactorFuelUnit`、`FissionReactorCoolingUnit`，数值在 `ReactorItems` |
| `data.recipes` | 各机器的包；公共部分在 `core.recipe`、`platform.recipe` |
| `client.*` | 各模块的 `client` 子包；提示接口在 `core.text.client` |
| `integration` | `compat.jei` 与 `platform.compat.jei` |
| `platform.datagen` 里的配方、标签、战利品、进度 | `content.recipes.data`、`content.data`、`content.world.data`，文件写法在 `core.datagen` |
| `platform.PortSmokeChecks` | `dev.gametest`（见 [多版本构建](MULTIVERSION.md)） |
| `tag.ModTags`、`loottables.ModLootTables` | `content.material.ModTags`、`content.world.VacuumLoot` |
| `platform.RegistryObject`、`DeferredRegister`、`PlatformMenuType` 等包装类 | 已删除；注册返回 `Supplier`，由 `PlatformRegistry` 和 `PlatformMenus` 完成 |

注册名、NBT 键、网络消息的内容、配置文件的名称和结构都没有改变。
