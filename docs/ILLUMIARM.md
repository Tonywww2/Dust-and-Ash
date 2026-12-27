# 光杵：数据包与接口

光杵的每个部件都由一个数据文件描述。整合包作者改这些文件，就能调数值、换元素、加新的部件；其他模组还可以带来自己的动作、触发时机、效果和光能来源。对所有光杵都有效的规则在配置文件 `dustandash-common.toml` 的 `Illumiarm` 一节。

## 文件放在哪里

`data/<命名空间>/illumiarm/<种类>/<名字>.json`，部件的名字就是 `<命名空间>:<名字>`。

| 种类 | 文件夹 | 自带 |
| --- | --- | --- |
| 杵身 | `bodies` | 4 |
| 形态 | `forms` | 2 |
| 镜面 | `mirrors` | 3 |
| 灯芯 | `cores` | 15 |
| 印记 | `marks` | 5 |
| 反应 | `reactions` | 10 |
| 花瓣 | `petals` | 6 |

- 在数据包（或 KubeJS 的 `kubejs/data`）里放一个同名文件即可覆盖，放一个新名字的文件就是新部件。`/reload` 后立刻生效，并同步给所有玩家。
- 数字写错或超出范围时，日志会指出是哪个文件的哪一项，这一项改用默认值。整个文件不能用时，改用下一层数据包里的同名文件。
- 任何文件都可以加 `"mods": ["botania"]`，表示只在装了这些模组时读取。要去掉一个自带的部件，用同名文件写上一个不存在的模组即可，例如 `{"mods": ["none"]}`。
- 部件文件不见了，装在光杵上的部件不会丢：它显示为“失效部件”，不起作用，取下来仍是原来的物品。

`item` 写哪个物品是这个部件，可以写 `命名空间:名字`，也可以写 `#命名空间:名字`，表示这个标签里的任意一种。任何模组的物品都可以当作形态、镜面、灯芯和花瓣。杵身只能是本模组的四把光杵：别的物品写成杵身后，按键对它不起作用。

时间的单位都是刻，20 刻是 1 秒。`damage` 除杵身外都是倍数，乘在杵身的 `damage` 上。

## 杵身

```json
{ "item": "dustandash:ash_steel_melee_illumiarm", "style": "melee", "form_slots": 1, "cost": 4, "light": 70, "damage": 4, "melee_light": 1.5, "steady": true }
```

| 字段 | 作用 | 默认 |
| --- | --- | --- |
| `style` | 类型，`balanced` 或 `melee`，只供查询 | `balanced` |
| `form_slots` | 能装几种形态，1～6 | 1 |
| `cost` | 花瓣 COST 上限 | 4 |
| `light` | 光能上限 | 100 |
| `damage` | 基础伤害 | 4 |
| `melee_light` | 近战形态命中时，回复的光能乘以多少 | 1 |
| `steady` | 受击时不打断蓄力和挥砍 | `false` |

## 形态

```json
{
  "item": "dustandash:blade_head",
  "action": "dustandash:blade",
  "melee": true,
  "attack": { "damage": [1, 1.1, 1.65], "interval": 10, "reach": 3.5, "width": 100, "targets": 8, "light": 4 },
  "skill": { "damage": 4.5, "cost": 25, "charge": 0, "reach": 5, "width": 0.9 },
  "bloom": { "damage": 2.5, "interval": 10, "lasts": 40, "reach": 5 }
}
```

`action` 决定怎么打，自带 `dustandash:pierce`（光束）和 `dustandash:blade`（连斩与冲刺）。`melee` 决定镜面用远程还是近战的那一半，以及 `melee_light` 是否生效。

| 字段 | `attack` 普攻 | `skill` 技能 | `bloom` 绽放 |
| --- | --- | --- | --- |
| `damage` | 每次的倍数。写成列表时依次使用，用完从头开始 | 倍数 | 每一下的倍数 |
| `interval` | 两次之间隔多久 | | 两下之间隔多久 |
| `reach` | 距离，格 | 射程；光刃是冲刺距离 | 距离 |
| `width` | 光束是半径，光刃是角度 | 半径 | 半径，只有光束用 |
| `targets` | 一次最多打几个目标 | 同左，默认 100 | |
| `light` | 命中一次回多少光能 | | |
| `cost` | | 消耗的光能 | |
| `charge` | | 蓄力多久 | |
| `lasts` | | | 持续多久 |

想要一种新打法，不写代码的话，可以拿自带的 `action` 配另一套数值，例如射程 6 格、半径 1.5 格的粗光束。

## 镜面

`ranged` 对远程形态有效，`melee` 对近战形态有效，都可以只写一部分。

| `ranged` | 作用 | 默认 |
| --- | --- | --- |
| `beams` | 光束数量，1～15 | 1 |
| `spread` | 相邻两束的夹角，度 | 8 |
| `damage` | 每束的伤害倍数 | 1 |
| `pierces` | 普攻多穿几个目标 | 0 |
| `single` | 只打一个目标 | `false` |
| `slower` | 间隔和蓄力时间乘以多少 | 1 |
| `charge`、`charge_ticks` | 技能可以多蓄多久，蓄满时伤害多多少（0.8 是 80%） | 0 |

| `melee` | 作用 | 默认 |
| --- | --- | --- |
| `reach` | 距离多几格 | 0 |
| `side_blades`、`side_damage` | 左右各多几道副刃，每道的伤害倍数 | 0 |
| `single` | 只打一个目标 | `false` |
| `slower` | 间隔乘以多少 | 1 |
| `heavy`、`heavy_ticks` | 最后一击先蓄多久，伤害多多少 | 0 |

## 灯芯、印记与反应

灯芯：

```json
{ "item": "dustandash:extinguish_core", "attack": "dustandash:fire", "skill": "dustandash:order", "strength": 0.6 }
```

`attack` 是普攻留下的印记，`skill` 是技能和绽放带的元素，不写就和 `attack` 相同。`strength` 是印记的强度，1 是全额。`source` 写光能从哪里来，见下面的接口，不写就用玩家自己的光能。

印记的数值都按强度 1 写，实际效果再乘以强度：

| 字段 | 作用 |
| --- | --- |
| `color` | 颜色，例如 `"#FF8A5C"`。光束、刃和粒子都用它 |
| `lasts` | 持续多久，默认 100 |
| `armor` | 护甲少几成，0.2 是两成 |
| `heals` | 命中它的人回复多少生命 |
| `slows` | 移动慢几成 |
| `delays` | 它两次攻击之间至少隔多久 |
| `burns` | 每秒受多少伤害 |
| `weighs` | 体重多几倍；跳不起来，飞行的会落下 |

反应：带有 `first` 印记的目标被 `second` 命中时触发。

```json
{ "first": "dustandash:fire", "second": "dustandash:order", "keeps": false, "cooldown": 40, "effects": [{ "type": "dustandash:finish_burn", "bonus": 0.5 }] }
```

`keeps` 为 `true` 时保留原来的印记，否则印记用掉。`cooldown` 是同一个目标隔多久才能再次触发。先后有别：没有写反过来的反应，就只是换掉印记。

加一种全新的元素，需要一个印记文件、一个灯芯文件，以及它和其他元素之间的反应文件。

## 花瓣

```json
{
  "item": "dustandash:ring_petal",
  "cost": 2,
  "when": { "type": "dustandash:combo", "every": 7 },
  "effects": [{ "type": "dustandash:ring", "radius": 4, "damage": 1.2 }],
  "flower": { "dust": "dustandash:order_dust", "minimum_light": 12, "stage_seconds": 300, "count": 1, "seed_chance": 0.5 }
}
```

`cost` 是占用的 COST，`cooldown` 是两次生效之间至少隔多久。

`when` 是什么时候：

| `type` | 什么时候 | 参数 |
| --- | --- | --- |
| `dustandash:combo` | 连击每满若干次 | `every`；`forms`：只在正好装了几种形态时生效 |
| `dustandash:kill` | 击杀目标 | |
| `dustandash:skill` | 使用技能 | |
| `dustandash:skill_after_switch` | 切换形态后的第一个技能，在扣光能之前 | |
| `dustandash:switch` | 切换形态 | |
| `dustandash:reaction` | 触发反应 | `reaction`：只认这一种，例如 `"dustandash:smelt"` |
| `dustandash:bloom` | 放出绽放 | |
| `dustandash:overexposed` | 辉度到顶 | |

`effects` 是发生什么，可以写好几个，花瓣和反应都用它。伤害都是倍数，不留印记，也不算连击。

| `type` | 发生什么 | 参数与默认值 |
| --- | --- | --- |
| `dustandash:ring` | 以自己为中心放出一圈光 | `radius` 4、`damage` 1.2、`ticks` 8 |
| `dustandash:burst` | 以目标为中心炸开 | `radius` 3、`damage` 1、`ticks` 8 |
| `dustandash:gather` | 把目标聚拢，持续伤害 | `radius` 5、`damage` 0.25、`ticks` 30、`every` 10、`pull` 0.35 |
| `dustandash:falling_light` | 落下一道光 | `radius` 2.5、`damage` 1.6、`ticks` 12 |
| `dustandash:scorch` | 目标脚下的灼热区域 | `radius` 2.5、`damage` 0.3、`ticks` 60、`every` 10 |
| `dustandash:strike` | 对目标追加一次伤害 | `damage` 1、`ignores_armor` `false` |
| `dustandash:finish_burn` | 剩下的灼烧一次结算 | `bonus` 0.5 |
| `dustandash:heal_field` | 回复区域 | `radius` 4、`health` 1、`ticks` 100、`every` 20 |
| `dustandash:share_healing` | 自己和附近的队友、宠物回复生命 | `radius` 4、`health` 1 |
| `dustandash:absorption` | 得到吸收生命，按 4 点一级取整 | `health` 4、`ticks` 200 |
| `dustandash:restore_light` | 回复光能 | `light` 5 |
| `dustandash:drop_light` | 掉落光点，捡起来回复光能 | `light` 10、`ticks` 200 |
| `dustandash:free_skill` | 这个技能不耗光能，只配 `skill_after_switch` | |
| `dustandash:gain_bloom` | 攒绽放 | `cells` 1 |
| `dustandash:block_skills` | 一段时间不能用技能 | `ticks` 100 |
| `dustandash:strengthen_mark` | 目标的印记变强 | `strength` 0.3、`most` 1.5 |
| `dustandash:spread_mark` | 把目标的印记传给附近的敌人 | `radius` 4、`targets` 3 |
| `dustandash:sure_critical` | 对目标的下一击必定暴击 | `damage` 1.5、`ticks` 100 |
| `dustandash:hold` | 定住目标，对 Boss 只减速 | `ticks` 20 |
| `dustandash:random` | 从 `effects` 里随机选一个 | `effects` |

`flower` 是灯花怎样长出它，不写就种不出来：

| 字段 | 作用 | 默认 |
| --- | --- | --- |
| `dust` | 每个阶段喂什么，物品或标签。空着表示不用喂 | 空 |
| `minimum_light`、`maximum_light` | 需要的亮度，0～15 | 0、15 |
| `alone` | 几格内不能有别的灯花 | 0 |
| `stage_seconds` | 四个阶段每个多少秒 | COST × 150 |
| `count` | 收几片 | 1 |
| `seed_chance` | 收回种子的概率 | 0.5 |

同一种尘可以配不同的亮度，长出不同的花瓣。

## 名称和说明

写在资源包的语言文件里。印记和反应没有物品，它们的名字是 `illumiarm.<命名空间>.marks.<名字>` 和 `illumiarm.<命名空间>.reactions.<名字>`。

所有部件的说明是 `illumiarm.<命名空间>.<文件夹>.<名字>.summary`，按住 Alt 时显示 `….detail.1`、`….detail.2`，依次往下。说明里可以直接引用文件里的数值，这样改了数据包，说明也跟着变：

- `{effects.0.radius}`：原样的数值，`0` 是列表里的第一个
- `{skill.charge|s}`：刻换算成秒
- `{ranged.damage|%}`：百分数
- `{damage|d}`：乘上配置里的伤害倍率
- `{armor|*%}`：在上面任一种前面加 `*`，先乘以灯芯的强度

没有写说明也能用，只是提示里少几行。

## 对所有光杵都有效的规则

配置文件里可以改：总伤害倍率、`imbaMode` 下的倍率、对玩家的倍率、一次攻击对一群目标的总上限、绽放对 Boss 的上限、多束光打中同一目标时的折扣、光能的回复、辉度的涨落与代价、绽放的格数和连击的时限。每一项的说明都写在文件里。

标签：

- 实体标签 `dustandash:illumiarm_bosses`：这些目标不会被定住或拉走，绽放对它们有伤害上限。
- 伤害类型 `dustandash:illumiarm` 和 `dustandash:illumiarm_smelting`（无视护甲）。

## 给其他模组的接口

`com.tonywww.dustandash.api.IllumiarmApi`，四个版本完全相同。在模组构造时登记，其余的都在服务端调用。

带来一种效果，然后在花瓣或反应的 `effects` 里写 `{ "type": "yourmod:lightning" }`。同一个对象里的其他字段会原样传给 `options`：

```java
IllumiarmApi.registerEffect("yourmod:lightning", (wielder, moment, options) -> {
    if (moment.target() != null) {
        strikeLightning(wielder.level(), moment.place());
        wielder.strike(moment.target(), 1.5, false);
    }
});
```

同样可以登记：

| 方法 | 用在哪里 |
| --- | --- |
| `registerAction` | 形态的 `action`：普攻、技能和绽放的每一刻做什么。整个形态文件都会传进来，可以有自己的字段 |
| `registerTrigger` | 花瓣的 `when` |
| `registerEffect` | 花瓣和反应的 `effects` |
| `registerSource` | 灯芯的 `source`：用别的东西支付技能，例如魔力或电力 |

造成伤害请用 `Wielder.strike`，这样上限、印记、反应、连击和回能都照规则来。动作应当照 `Wielder.mirror()` 里写的去做，否则镜面装了没有用。

查询和改写一把光杵：`isIllumiarm`、`build`、`setBuild`、`wielder`。监听：

```java
IllumiarmApi.listen(new IllumiarmApi.Listener() {
    @Override
    public void reacted(IllumiarmApi.Wielder wielder, LivingEntity target, String reaction) {
        // …
    }
});
```

可以收到的时刻：`hit`（命中）、`switched`（切换形态）、`reacted`（触发反应）、`bloomed`（放出绽放）。
