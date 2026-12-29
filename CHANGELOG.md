# 更新日志

## 1.0.2 — Minecraft 1.20.1 / Fabric

### 新增：内置无线合成终端

- 已将 [Refined Storage Addons](https://github.com/Furina-23/RefinedStorageAddons-Fabric) 的 Fabric 移植版合并至精致存储 Fabric，内置普通和创造模式无线合成终端，无需再单独安装附属模组。保留原配方、3×3 合成界面和默认的 `Ctrl+G` 打开快捷键。
- 保留旧版 Refined Storage Addons 的物品注册 ID 和 `config/refinedstorageaddons-server.json`。旧终端的网络绑定、能量和合成格数据沿用原格式。
- 不改变无线发射器的范围和维度限制，也不内置 RSInfinityBooster。

### 修复：JEI 快捷键可识别终端存储区的物品

- 装有 JEI 时，在终端内悬停物品可按 `R` 查配方、按 `U` 查用途，也支持在 JEI 中自定义的键位。搜索框有焦点时仍可正常输入。
- JEI 仍是可选依赖；不改变终端的名称排序。本次未加入 JEI 配方一键转移或搜索同步。

### 兼容性：Fabric 能量接口

- 内置 Team Reborn Energy API 3.0.0。控制器可以接入支持该接口的供电设备，便携和无线终端可以使用兼容的充电设备。

### 升级须知

- 备份存档，使用 `refinedstorage-fabric-1.20.1-1.0.2.jar` 替换旧主体，并从 `mods` 移除旧版 Refined Storage Addons JAR。多人环境的客户端和服务端需一起替换。保留旧版 Refined Storage Addons 的配置文件。
- `1.0.2` 是对外发布版本；JAR 的 Fabric 内部版本仍为 `1.12.4-fabric.4`，用于保持依赖检查兼容。
