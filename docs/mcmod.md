# 尘与烬 · MC 百科维护记录

**[0.4.0 校阅稿](mcmod/0.4.0.md)** · [百科主条目](https://www.mcmod.cn/class/16749.html) · [资料目录](https://www.mcmod.cn/item/list/16749-1.html) · [编辑规范](https://help.mcmod.cn/manual/common/edit-spec/)

本稿按 [0.4.0 源码](https://github.com/Tonywww2/Dust-and-Ash/commit/39b1ac3103058a279ce5b2d94aaa2212233d8128)和默认配置编写，未开启 IMBA 模式。时间按每秒 20 游戏刻换算。模组 ID 为 `dustandash`，CurseForge 项目编号为 `972493`。

2026 年 12 月 27 日提交了主页、57 条原资料和 60 条新增资料。见[本次送审记录和配图](mcmod/0.4.0/README.md)及[当天的待审列表](https://www.mcmod.cn/verify.html?starttime=1798300800&endtime=1798300800&state=1&order=createtime&selfonly=1)。默认列表只显示最近 100 条。待审时从原记录“再编辑”，通过后再补新资料的永久链接。

## 条目维护

- 正文只写独有的效果、操作和限制。省略配方、合成用途与加工示例。来源不明显时，在物品条目中简述一次。
- 新资料先按注册名查[送审清单](mcmod/0.4.0/submissions.tsv)，再核对别名、合并项和[审核记录](https://www.mcmod.cn/verify.html)。校阅稿的系列标题可对应多条实际资料，通用机制只写一次。
- 编辑原页时保留有效配图和历史版本信息。旧版控制器的中子存储、轰击和发电方式单独标注版本。[审判](https://www.mcmod.cn/item/839170.html)已按项链饰品送审，分类改为装备，移除旧武器耐久。
- [无尽光明之结晶](https://www.mcmod.cn/item/839162.html)和[永恒黑暗之结晶](https://www.mcmod.cn/item/839163.html)现名为“光之结晶”和“黑之结晶”，注册名仍为 `eternal_light_crystal` 和 `forever_dark_crystal`。沿用原页。

## 0.4.0 版本和前置

下表的 Minecraft 版本链接指向 0.4.0 的公开文件，版本下限取自对应构建包。客户端和服务端均需安装尘与烬、GeckoLib 和 Curios API。

| Minecraft | 加载器 | [GeckoLib](https://www.mcmod.cn/class/3232.html) | [Curios API](https://www.mcmod.cn/class/2029.html) |
| --- | --- | --- | --- |
| [1.20.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10642532) | Forge 47 | 4.4.0 | 5.14.1 |
| [1.21.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10642539) | NeoForge 21.1.233 | 4.9.2 | 9.5.1 |
| [26.1.2](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10642548) | NeoForge 26.1.2.130 | 5.5.3 | 15.0.1 |
| [26.4.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10642549) | NeoForge 26.4.1.5-beta | 5.6 | 18.0.0-beta.2 |

- 主条目保留旧版支持记录，补列 NeoForge 26.1.2、26.4.1。按[模组关系定义](https://help.mcmod.cn/manual/class/relation/)区分必需前置和可选联动。[JEI](https://www.mcmod.cn/class/459.html)、[帕秋莉手册](https://www.mcmod.cn/class/1388.html)和 Athena 均为可选，具体支持范围见[多版本说明](MULTIVERSION.md)。
- [源码许可](../LICENSE.md)为保留所有权利。按[百科对可见源码与 ARR 的说明](https://help.mcmod.cn/manual/class/source/)，本次将“开源状态”改为“不显示”。未变更[许可字段](https://help.mcmod.cn/manual/class/license/)。
- 核对依据包括[中文名称](../src/main/resources/assets/dustandash/lang/zh_cn.json)、[内容实现和配置](../src/main/java/com/tonywww/dustandash/content)、[默认数据](../src/generated/resources/data/dustandash)、[光杵数据](../src/main/resources/data/dustandash/illumiarm)和[仪式说明](RITES.md)。

## 历史资料

[0.3.0 第一版](mcmod/0.3.0.md)仅供对照。对应[源码](https://github.com/Tonywww2/Dust-and-Ash/commit/8135fe3d5e45098966cc5a9d9711760951b647a4)和公开文件 [1.20.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620184)、[1.21.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620186)、[26.1.2](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620187)、[26.4.1](https://www.curseforge.com/minecraft/mc-mods/dust-and-ash/files/10620189)。

核对历史时可参照 [0.1.2](https://github.com/Tonywww2/Dust-and-Ash/tree/c166071) 和 [0.1.7-b](https://github.com/Tonywww2/Dust-and-Ash/tree/7710aa7)。前者的吸尘器默认抽取 4 次，两种结晶沿用百科原名。后者的吸尘器默认抽取 5 次，结晶已改名，审判仍须手持使用。这些版本用于说明当时的行为，不能据此断定改动首次出现的版本。
