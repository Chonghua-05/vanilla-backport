# Vanilla Backport（Minecraft 1.17.1 / Fabric / Java 16 字节码）

面向 1.17.1 生电/红石服的高版本方块移植 Mod。第一期新增两个方块：

| ID | 方块 | 服务器内部 | 非 Mod 客户端伪装 |
| --- | --- | --- | --- |
| `minecraft:mud` | 泥巴 | 真实方块，静态 14/16 高碰撞箱、完整轮廓/侧面/相机形状 | 方块 `minecraft:gray_concrete_powder`；物品 `gray_concrete_powder`，名称“泥巴”，`CustomModelData=170001` |
| `minecraft:copper_bulb` | 铜灯（单方块、不氧化/不打蜡） | 真实方块，红石 T 触发器、比较器输出 15/0、亮度 15/0 | `lit=false` → `cut_copper`；`lit=true` → `redstone_lamp[lit=true]`；物品 `cut_copper`，名称“铜灯”，`CustomModelData=170002` |

## 运行模式

- **纯服务端安装即可完整运行**：所有物理、红石、合成、掉落、转化均在服务端按真实 `minecraft:` 方块执行。
- **零强依赖**：只依赖 `fabricloader`（`>=0.14.25`）与 `minecraft 1.17.1`；不依赖 Fabric API、Polymer。
- **可选客户端入口**（`net.vanillabackport.client.VanillaBackportClient`）：响应登录握手，并使用 Mod Jar 内
  `assets/minecraft/` 的完整方块状态、模型、材质与中英文语言文件。
- **仅装资源包**：见 `resourcepack-template/`（通过物品 `CustomModelData` 覆盖模型；世界中方块仍是原版伪装，
  不劫持音符盒/绊线等方块状态）。
- **ViaVersion 客户端**：握手超时/空响应时自动按非 Mod 客户端处理；所有发往该类连接的包只含 1.17.1 原版 ID。

## 采集与转化

- **水瓶点泥土**：生存模式右键 `dirt` / `coarse_dirt` / `rooted_dirt` → `minecraft:mud`，消耗水瓶并返还玻璃瓶
  （创造不消耗）；播放水花/空瓶音效与粒子。
- **发射器**：`Items.POTION` 发射水瓶命中上述三种方块时同样转化并留下玻璃瓶；其余药水回退为原版发射器投掷物品行为。
- **滴水石锥**：泥巴位于支撑方块上方、石锥悬挂于支撑方块下方（即石锥最上方方块上方隔一格为泥巴）时，
  最上方石锥方块随机刻按原版 45/256 概率将泥巴转为 `minecraft:clay`，并播放滴水粒子的世界事件 1504；下界（ultrawarm）不转化。
- **铜灯**：每次红石上升沿翻转 `lit`，`powered` 跟踪输入；0gt 即时触发（对齐 1.21 正式版）。
- **铜灯配方**：`[" C ", "CBC", " R "]`，`C=copper_block`、`B=blaze_rod`、`R=redstone` → 4 个铜灯。

## 配置 `config/vanilla_backport.json`

```json
{
  "copperBulbOneTickDelay": false
}
```

- `false`（默认）：0gt 即时触发。
- `true`：`neighborUpdate` 中 `schedule(pos, this, 1)`，在 `scheduledTick` 中执行翻转（1 redstone tick）。

首次启动自动生成默认配置；使用 Gson 解析，不依赖第三方配置库。

## 双轨发包设计

1. **真实注册**：`minecraft:mud` / `minecraft:copper_bulb` 正常追加到 `Registry.BLOCK`、`Registry.ITEM`、
   `Block.STATE_IDS`（原版 ID 不偏移）；不使用全局 `IdListMixin`。
2. **登录握手**：`ServerLoginNetworkHandler` 在 `acceptPlayer` 前发送原版 `LoginQueryRequestS2CPacket`
   （频道 `vanilla_backport:handshake`，queryId 使用 `0x56425001` 高位魔数段 + 随机低位）。
   客户端 Mod 通过 `ClientLoginNetworkHandlerMixin` 回复协议版本；纯原版客户端回复空；Via 客户端可能不回复，
   20 tick 超时后继续登录。重复/迟到响应会被消费忽略；切换 PLAY 后由 `DecoderHandlerMixin` 在短时间窗内
   丢弃仍在途中的 LoginQueryResponse 帧。结果写入 `ClientConnection` Duck Interface 与 Netty Channel
   `AttributeKey`，默认 `false`。
3. **线程上下文**：`PacketEncoderMixin` 仅用标准 Sponge Mixin `@Redirect` 包裹 `Packet.write`，
   `ThreadLocal<Boolean>` 仅在编码期间生效，并在 `finally` 中清理；仅 `CLIENTBOUND` 方向生效。不使用 MixinExtras。
4. **发包改写（仅 `hasClientMod == false`）**：
   - 区块：`ThreadedAnvilChunkStorage.sendChunkDataPackets` 中按玩家分流；Mod 客户端使用共享的真实 `packets[0]`，
     非 Mod 客户端使用独立构建的映射版 `ChunkDataS2CPacket`（按当前批次的 `packets` 数组身份缓存，绝不写回/污染真实缓存）。
   - 单方块/多方块：`BlockUpdateS2CPacket`、`ChunkDeltaUpdateS2CPacket`、`PlayerActionResponseS2CPacket`、
     `BlockStateParticleEffect`、`BlockEventS2CPacket`、`CooldownUpdateS2CPacket`、`WorldEventS2CPacket`（2001）。
   - 物品：`PacketByteBuf.writeItemStack`（覆盖背包、槽位、装备、掉落物实体、交易、进度、粒子、创造同步等），
     写入展示名、根级 `CustomModelData` 与隐藏标记 `VanillaBackportItem: "minecraft:<id>"`；
     潜影盒 / 收纳袋等容器物品深拷贝 NBT，并递归伪装 `BlockEntityTag.Items` 与根级 `Items`；
     `onCreativeInventoryAction` 与 `onClickSlot` 回传时还原真实 `ItemStack`、保留数量并递归还原容器内物品。
   - 配方书：`SynchronizeRecipesS2CPacket` 过滤输入/输出含自定义物品的配方；`UnlockRecipesS2CPacket` 过滤对应配方 ID。
   - 标签：`SynchronizeTagsS2CPacket` 过滤 Block/Item 标签中的所有自定义 raw ID。
   - 统计：`StatisticsS2CPacket` 过滤关联自定义方块/物品的统计项。
   - 方块实体 NBT：`BlockEntityUpdateS2CPacket` 与区块包内方块实体中的活塞 `blockState`、营火 `Items` 同步映射。
   - 一期不生成任何客户端假实体。
5. **内置资源包注入**：由于不依赖 Fabric API 的 `fabric-resource-loader`，Mod 通过 `ResourcePackManagerMixin`
   向所有 `ResourcePackManager` 添加自带资源包/数据包提供器（`vanilla_backport_resources`，始终启用），
   自动加载 `data/minecraft/` 与 `assets/minecraft/` 资源。

## 构建

```bash
JAVA_HOME=<JDK 21> ./gradlew build
```

- Gradle 9.5 + Fabric Loom 1.17.21 需要 JDK 21 运行构建；编译使用 `--release 16`，生成 Java 16 字节码（适配 1.17.1）。
- 产物：`build/libs/vanilla-backport-0.1.0.jar`。

## 目录

- `src/main/java/net/vanillabackport/`：公共逻辑、注册、网络过滤与 Mixin。
- `src/main/resources/assets/minecraft/`、`data/minecraft/`：客户端资源与数据包（配方、战利品表、标签、`pack.mcmeta`）。
- `resourcepack-template/`：仅装资源包玩家的模板与说明。
