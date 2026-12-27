# 尘与烬 · MC 百科维护记录

**[0.4.0 校阅稿](mcmod/0.4.0.md)** · [百科主条目](https://www.mcmod.cn/class/16749.html) · [资料目录](https://www.mcmod.cn/item/list/16749-1.html) · [编辑规范](https://help.mcmod.cn/manual/common/edit-spec/)

本稿按[工作区版本](../gradle.properties)和默认配置编写，未开启 IMBA 模式。时间按每秒 20 游戏刻换算。0.4.0 尚未送审，发布后核对[公开文件](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/all)。模组 ID 为 `dustandash`，CurseForge 项目编号为 `972493`。

## 条目维护

- 正文只写独有的效果、操作和限制。省略配方、合成用途与加工示例。来源不明显时，在物品条目中简述一次。
- 有链接的标题对应已有资料。无链接的标题先按注册名核对别名、合并项和[待审记录](https://www.mcmod.cn/verify.html)。同一系列共用的机制只写一次。
- 编辑原页时保留有效配图和历史版本信息。旧版控制器的中子存储、轰击和发电方式单独标注版本。核对[审判](https://www.mcmod.cn/item/839170.html)的资料分类和耐久字段。
- [无尽光明之结晶](https://www.mcmod.cn/item/839162.html)和[永恒黑暗之结晶](https://www.mcmod.cn/item/839163.html)现名为“光之结晶”和“黑之结晶”，注册名仍为 `eternal_light_crystal` 和 `forever_dark_crystal`。沿用原页。

## 0.4.0 版本和前置

以下为四个本地构建包声明的版本下限。客户端和服务端均需安装尘与烬、GeckoLib 和 Curios API。

| Minecraft | 加载器 | [GeckoLib](https://www.mcmod.cn/class/3232.html) | [Curios API](https://www.mcmod.cn/class/2029.html) |
| --- | --- | --- | --- |
| 1.20.1 | Forge 47 | 4.4.0 | 5.14.1 |
| 1.21.1 | NeoForge 21.1.233 | 4.9.2 | 9.5.1 |
| 26.1.2 | NeoForge 26.1.2.130 | 5.5.3 | 15.0.1 |
| 26.4.1 | NeoForge 26.4.1.5-beta | 5.6 | 18.0.0-beta.2 |

- 主条目保留旧版支持记录，补列 NeoForge 26.1.2、26.4.1。按[模组关系定义](https://help.mcmod.cn/manual/class/relation/)区分必需前置和可选联动。[JEI](https://www.mcmod.cn/class/459.html)、[帕秋莉手册](https://www.mcmod.cn/class/1388.html)和 Athena 均为可选，具体支持范围见[多版本说明](MULTIVERSION.md)。
- **开源状态**　原页标为“开源”。[源码许可](https://github.com/Tonywww2/Dust-and-Ash/blob/refactor/LICENSE.md)为保留所有权利，按[百科对可见源码与 ARR 的说明](https://help.mcmod.cn/manual/class/source/)应选“不显示”。[许可字段](https://help.mcmod.cn/manual/class/license/)分别核对源码、资产和构件。
- 核对依据包括[中文名称](../src/main/resources/assets/dustandash/lang/zh_cn.json)、[内容实现和配置](../src/main/java/com/tonywww/dustandash/content)、[默认数据](../src/generated/resources/data/dustandash)、[光杵数据](../src/main/resources/data/dustandash/illumiarm)和[仪式说明](RITES.md)。

## 历史资料

[0.3.0 第一版](mcmod/0.3.0.md)仅供对照。对应[源码](https://github.com/Tonywww2/Dust-and-Ash/commit/8135fe3d5e45098966cc5a9d9711760951b647a4)和公开文件 [1.20.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620184)、[1.21.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620186)、[26.1.2](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620187)、[26.4.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620189)。

核对历史时可参照 [0.1.2](https://github.com/Tonywww2/Dust-and-Ash/tree/c166071) 和 [0.1.7-b](https://github.com/Tonywww2/Dust-and-Ash/tree/7710aa7)。前者的吸尘器默认抽取 4 次，两种结晶沿用百科原名。后者的吸尘器默认抽取 5 次，结晶已改名，审判仍须手持使用。这些版本用于说明当时的行为，不能据此断定改动首次出现的版本。
