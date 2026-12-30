# Vanilla Backport 可选资源包模板（仅装资源包的客户端）

服务端会向**未安装本 Mod** 的客户端（纯原版 1.17.1 / ViaVersion 高版本客户端）发送伪装后的原版物品：

| 真实物品 | 伪装原版物品 | 物品名（NBT 字面量） | 根级 NBT `CustomModelData` |
| --- | --- | --- | --- |
| `minecraft:mud` | `minecraft:gray_concrete_powder` | `泥巴` | `170001` |
| `minecraft:copper_bulb` | `minecraft:cut_copper` | `铜灯` | `170002` |
| `minecraft:calibrated_sculk_sensor` | `minecraft:sculk_sensor` | `校频幽匿感测体` | `170003` |

同时带有隐藏标记 `VanillaBackportItem: "minecraft:mud"` / `"minecraft:copper_bulb"` / `"minecraft:calibrated_sculk_sensor"`，
客户端原样回传时服务端会还原为真实物品。

## 使用方法

把本目录整体作为资源包（或将其中的 `assets/` 与 `pack.mcmeta` 打包为 zip）启用即可。
模板已经包含：

- `assets/minecraft/models/item/gray_concrete_powder.json`：保留原版方块模型作为 `parent`，
  追加 `custom_model_data = 170001` 的 `overrides`，指向 `minecraft:item/mud`。
- `assets/minecraft/models/item/cut_copper.json`：保留原版方块模型作为 `parent`，
  追加 `custom_model_data = 170002` 的 `overrides`，指向 `minecraft:item/copper_bulb`。
- `assets/minecraft/models/item/sculk_sensor.json`：保留原版方块模型作为 `parent`，
  追加 `custom_model_data = 170003` 的 `overrides`，指向 `minecraft:item/calibrated_sculk_sensor`。
- `assets/minecraft/models/item/mud.json`、`copper_bulb.json`、`calibrated_sculk_sensor.json` 以及对应的
  `models/block/*`、`textures/block/*` 材质（可自行替换为高版本材质）。

> 说明：
> - 该资源包**只改变物品栏/手持/掉落物外观**。世界中的方块仍由服务端伪装为
>   `gray_concrete_powder` / `cut_copper` / 点亮的 `redstone_lamp` / `sculk_sensor`（校频感测体附带轻量包级紫水晶晶簇朝向标记），
>   因此不会劫持音符盒、绊线等原版方块状态，也不会影响红石与 ViaVersion。
> - 不要为本 Mod 的方块/物品编写 `blockstates` 覆盖：未安装 Mod 的客户端没有
>   `minecraft:mud` / `minecraft:copper_bulb` / `minecraft:calibrated_sculk_sensor` 的方块注册，服务端也不会向它们发送这些 ID。
> - 安装本 Mod 的客户端不需要该资源包，会直接使用 Mod Jar 内 `assets/minecraft/` 下的
>   完整方块模型、方块状态与材质。
