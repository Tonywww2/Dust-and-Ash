# 召唤仪式：数据包与接口

召唤阿撒托斯化身的仪式由一个数据文件决定。整合包作者改这个文件，就能换材料、删步骤、加步骤；其他模组还可以带来自己的步骤，并在仪式的各个时刻收到通知。

## 改材料和步骤

文件在 `data/dustandash/rites/avatar_of_azathoth.json`。在数据包（或 KubeJS 的 `kubejs/data`）里放一个同名文件即可覆盖，`/reload` 后立刻生效。已经开始的仪式按它开始时的规则进行到底。

模组自带的文件：

```json
{
  "altar": "minecraft:crying_obsidian",
  "altar_after": "minecraft:obsidian",
  "source": "dustandash:dust_source",
  "steps": [
    { "type": "clear" },
    { "type": "build", "blocks": 8 },
    { "type": "gems", "items": ["dustandash:life_gem", "dustandash:metal_gem", "dustandash:order_gem", "dustandash:earth_gem", "dustandash:fire_gem"] },
    { "type": "crystals", "light": "dustandash:eternal_light_crystal", "dark": "dustandash:forever_dark_crystal" },
    { "type": "blood" },
    { "type": "name", "tool": "dustandash:bloody_flint" }
  ]
}
```

所有方块和物品都可以写成 `命名空间:名字`，或者写成 `#命名空间:名字`，表示这个标签里的任意一种。

| 字段 | 作用 |
| --- | --- |
| `altar` | 祭坛的底座 |
| `altar_after` | 写下名字以后，底座变成什么。不写就保持原样 |
| `source` | 架在底座上方一到三格的方块 |
| `steps` | 仪式的步骤 |

| 步骤 | 内容 | 参数 |
| --- | --- | --- |
| `clear` | 沿白线走一圈，清场 | 必须排第一 |
| `build` | 在白框里造形 | `blocks`：至少几个方块，1～64 |
| `gems` | 在白圈里各放一样 | `items`：1～5 种，依次对应木、金、水、土、火 |
| `crystals` | 在祭坛两侧放下光与暗 | `light`、`dark` |
| `blood` | 献血的人才能参战。没有这一步时，写下名字的那一刻在圈里的人都参战 | 无 |
| `offer` | 右键祭坛，把物品交给它。可以有好几个 | `item`；`count`：1～64，默认 1 |
| `name` | 在祭坛四面刻下记号，随后开战 | `tool`：用什么刻。必须排最后，不能删 |

- 除 `name` 以外的步骤都可以删掉；除 `clear` 和 `name` 以外，先后不限。
- `offer` 和其他模组的步骤加起来最多 8 个。
- 名字写下之前放弃仪式，交出去的东西全部退还。
- 文件写错时，日志会说明错在哪里，并改用下一层数据包里的同名文件。
- 蚀空的手册会显示数据包里的材料；被删掉的步骤写着“用不着了”，新加的步骤列在最后一页。
- 配置里的 `usesWork = false` 等于删掉 `build`。

打赢后的奖励在战利品表 `dustandash:gameplay/avatar_of_azathoth`，每个参战的人各抽一次。

## 给其他模组的接口

`com.tonywww.dustandash.api.RiteApi`，四个版本完全相同，只在服务端调用。

带来一种步骤：

```java
RiteApi.register("yourmod:full_moon", new RiteApi.Step() {
    @Override
    public void tick(RiteApi.Ritual ritual, JsonObject options) {
        if (ritual.level().getMoonBrightness() == 1) {
            ritual.complete("yourmod:full_moon");
        }
    }
});
```

然后在数据文件的 `steps` 里写上 `{ "type": "yourmod:full_moon" }`。同一个对象里的其他字段会原样传给 `options`。`Step.use` 在玩家对着方块使用物品时调用；要记住的进度写进 `ritual.data()`，它随仪式一起存档。手册最后一页显示的说明来自语言文件里的 `dustandash.rite_step.yourmod.full_moon`。

监听仪式：

```java
RiteApi.listen(new RiteApi.Listener() {
    @Override
    public boolean mayBegin(ServerLevel level, BlockPos altar, ServerPlayer player) {
        return hasStage(player);
    }

    @Override
    public void ended(RiteApi.Ritual ritual, boolean won) {
        // …
    }
});
```

可以收到的时刻：`mayBegin`（能不能开始）、`begun`（开始）、`stepDone`（做完一步）、`called`（Boss 出现）、`lost`（打输，祭坛还在）、`ended`（结束，打赢或放弃）。
