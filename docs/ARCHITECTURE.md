# 代码结构

代码按 FI 架构分成五块：`platform`、`core`、`content`、`compat`、`dev`，外加根包里的启动类 `DustAndAsh`。

- `platform`：加载器和 Minecraft 版本的全部差异。Stonecutter 条件注释、加载器的导入、只在某个版本存在的 API 只出现在这里。
- `core`：机器、菜单、配方、文本和数据生成的公共框架，不认识任何具体内容。
- `content`：模组的内容，按主题分模块。
- `compat`：与其他模组的联动（目前是 JEI）。
- `dev`：只在开发环境存在的代码：游戏内测试和数据生成的入口。发行包不含它。

各版本怎样构建、资源怎样转换，见 [多版本构建](MULTIVERSION.md)。

## 1. 分层与模块

从下往上排列。“开放”表示同层的模块可以互相使用，“封闭”表示不可以。准确的包清单在 `src/test/resources/architecture/layers.txt`，架构测试读取的也是它。

| 层 | 类型 | 模块 | 内容 |
| --- | --- | --- | --- |
| 0 基础 | 开放 | `platform` 及 `platform.{item, player, entity, level, data, network, datagen, client}`，`core`，`core.text` | 平台接口、模组信息、数值文本 |
| 1 内容工具 | 开放 | `core.registry`，`core.datagen`，`core.text.client` | 公共物品、数据文件的写法、提示文本接口 |
| 2 配方 | 开放 | `core.recipe` + `platform.recipe` | 机器配方的公共部分 |
| 3 机器 | 开放 | `core.machine` + `platform.machine` | 机器方块、方块实体、库存、物品与能量接口 |
| 4 菜单 | 开放 | `core.gui` + `platform.gui`，`core.Core` | 菜单基类；框架的启动 |
| 5a 材料 | 开放 | `content.material` | 材料、元素尘、标签；其他内容都可以使用 |
| 5b 内容 | **封闭** | `content.world`，`content.machine`，`content.reactor`，`content.equipment` + `platform.equipment` | 尘与吸尘器；机器；裂变反应堆；武器、工具、盔甲、饰品 |
| 5c 目录 | 开放 | `content.recipes`，`content` + `content.data` | 全部配方；启动各内容模块、注册顺序、创造栏、标签、战利品、进度 |
| 6 外层 | 开放 | `compat` + `platform.compat`，`dev` + `platform.dev`，`DustAndAsh` + `platform.ModEntrypoint` | 联动、测试、启动 |

`platform` 下与业务包同名的子包是那个模块的另一半，例如 `platform.machine` 与 `core.machine` 同属“机器”。

## 2. 依赖规则

| 规则 | 内容 |
| --- | --- |
| R1 | 一个类可以使用自己的模块和更低的层。封闭层里的模块互不使用。任何类都不使用更高的层。 |
| R2 | 启动类（`DustAndAsh`、`platform.ModEntrypoint`）只有外层可以使用。 |
| R3 | 包名含 `client` 的类只由客户端包使用，或写在 `if (Platform.isPhysicalClient())` 里。`compat.jei` 和 `platform.compat.jei` 整包只在客户端存在。 |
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
3. `Content` 按固定顺序启动内容模块：`Materials`、`World`、`Machines`、`Reactor`、`Equipment`、`CreativeTabs`。每个模块的启动类触发本模块的声明，并在客户端启动自己的 `client` 包。
4. `ModEntrypoint` 最后注册配置文件，并把收集到的注册项交给加载器。

方块和物品的注册顺序写在 `content.RegistrationOrder`，与重构前完全相同。它决定数字 ID 和各处列表里的先后，代码换位置时不要改它。没有写进去的新条目排在最后；需要固定次序时，把名称加到对应列表的末尾。

## 4. 平台包

| 包 | 主要的类 | 用途 |
| --- | --- | --- |
| `platform` | `Platform`、`PlatformIdentifier`、`PlatformRegistry`、`PlatformConfig`、`PlatformEvents` | 环境查询、标识符、注册、配置、公共事件 |
| `platform.item` | `PlatformItem`、`PlatformItemData`、`PlatformItems`、`PlatformBlocks`、`UseStyle` | 物品基类、物品上的数据、方块属性、使用动作 |
| `platform.entity`、`platform.player`、`platform.level` | `PlatformEntity`、`PlatformEntities`、`PlatformEntityEvents`、`StatusEffect`、`PlatformPlayers`、`PlatformLevels` | 实体与伤害、状态效果、玩家、世界操作 |
| `platform.data`、`platform.network` | `PlatformNbt`、`PlatformLoot`、`PlatformRegistryAccess`、`PlatformNetwork` | NBT、战利品、注册表访问、网络消息 |
| `platform.recipe` | `PlatformRecipes`、`PlatformIngredient`、`PlatformOutput` | 机器配方的注册、查找、同步，原料与产物 |
| `platform.machine` | `PlatformBlockEntity`、`PlatformMachineBlock`、`PlatformCapabilities`、`ItemStackHandler`、`EnergyStorage` | 方块实体生命周期、菜单打开、物品与能量接口 |
| `platform.gui`、`platform.client`、`platform.client.gui` | `PlatformMenus`、`PlatformClient`、`ClientHooks`、`Canvas`、`PlatformScreen` | 菜单、屏幕、渲染、提示、HUD |
| `platform.equipment` | `PlatformEquipment`、`PlatformSword`、`PlatformGeoSword`、`PlatformCurio`、`ArmorSet`、`ToolTier` | 工具、盔甲、GeckoLib 武器、Curios 饰品 |
| `platform.datagen` | `PlatformDatagen`、`DataFormat` | 数据生成，仅 Forge 1.20.1 编译 |
| `platform.dev` | `PlatformGameTests`、`GameTestContext` | 游戏内测试 |
| `platform.compat.jei` | `DustAndAshJei` | JEI 插件；页面内容在 `compat.jei` |

业务代码遇到版本差异时，在对应的平台类里加一个各版本签名相同的方法，再从业务代码调用它。不要把条件注释写进业务代码。

## 5. 常见改动

- **材料、物品**：在所属模块的声明类里加一行，例如 `content/material/MaterialItems.java`、`content/equipment/EquipmentItems.java`；要进创造栏时改 `content/CreativeTabs.java`。
- **机器**：在 `content/machine/<名称>/` 放方块、方块实体、菜单，屏幕放它的 `client` 子包；在 `MachineBlocks`、`MachineBlockEntities`、`MachineMenus`、`MachineClient` 声明；要让管道存取物品，在 `Machines` 里加入 `exposeItems` 的列表。
- **配方**：改 `content/recipes/data/` 里对应的类，然后运行 `:1.20.1-forge:runData`。`src/generated` 里的文件不要手改。
- **标签、战利品、进度**：改 `content/data/` 里的类，同样要运行 `runData`。
- **配置项**：写在所属模块的配置类（`WorldConfig`、`MachineConfig`、`ReactorConfig`、`EquipmentConfig`）。同名的配置表可以由几个模块共用。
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
| `block.entity.FissionReactor` 里的反应堆计算 | `content.reactor.simulation` |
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
