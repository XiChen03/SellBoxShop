# OrderToCook 货币联动

适用于：

- Forge 1.20.1
- NeoForge 1.21.1
- OrderToCook 1.3.6（当前待适配目录提供的是 NeoForge 1.21.1 版本）

OrderToCook 的订单奖励、升级扣款、餐厅改名扣款最终都会走 `cn.breezeth.ordertocook.util.CoinUtils`。它的 SDM 兼容开关会反射查找：

```text
net.sixik.sdm_economy.api.CurrencyHelper
```

SellBoxShop 在 Forge / NeoForge 侧提供了这个兼容入口，把货币读写转给 SellBox 余额。SellBoxShop 仍是主模组，并没有把 SDMShop 变成必需依赖。

## 1. OrderToCook 配置

编辑：

```text
config/ordertocook/ordertocook.json5
```

设置：

```json5
sdmShopCurrencyCompat: true,
sdmShopCurrencyKey: "basic_money",
```

> `sdmShopCurrencyCompat` 是 **OrderToCook 1.3.6 自带配置项的名称**，不是 SellBoxShop 的配置名称。  
> OrderToCook 目前只提供这一个“外部货币”开关，它内部只会查找 SDM 的 API 包名；SellBoxShop 只是为了接入这个开关，提供了同名的兼容入口。  
> 如果希望配置名变成 `sellBoxShopCurrencyCompat`，需要修改 OrderToCook 源码，不能只靠 SellBox 侧改。

## 2. SellBoxShop 倍率配置

首次启动会生成：

```text
config/SellBox/order_to_cook.json
```

默认内容：

```json
{
  "sellBoxShopCurrencyCompat": true,
  "multiplier": 1.0,
  "oldCoinMode": "keep"
}
```

### sellBoxShopCurrencyCompat

- `true`：启用 SellBox 货币桥接
- `false`：关闭桥接；OrderToCook 如果仍设置 `sdmShopCurrencyCompat=true`，会拿不到余额，请同步关闭 OrderToCook 的开关

早期配置里的 `enabled` 仍兼容读取。

### multiplier

```text
1 个 oTc 币 = multiplier 个 SellBox 货币
```

例如：

- `1.0`：1 oTc = 1 SellBox 货币
- `10.0`：1 oTc = 10 SellBox 货币

支持小数。SellBox 余额是整数，写入时四舍五入；OrderToCook 的 `get -> set` 扣款流程会保留倍率产生的余数。

### oldCoinMode

旧版 `ordertocook:chef_coin_*` 物品币处理方式：

- `keep`：保留原地，不自动转换。新 OrderToCook 货币流程不会再把它们当余额使用。
- `recycle`：玩家登录时扫描背包，把旧币按 `multiplier` 自动回收成 SellBox 余额。

`recycle` 只处理玩家背包中的旧币，不会扫描箱子、商店或其它容器。  
当前旧币面额：

| 物品 | 面额 |
|---|---|
| `ordertocook:chef_coin_1` | 1 |
| `ordertocook:chef_coin_5` | 5 |
| `ordertocook:chef_coin_20` | 20 |
| `ordertocook:chef_coin_100` | 100 |
| `ordertocook:chef_coin_10000` | 10000 |

## 3. 同时安装 SDMShop 会怎样

当前适配方式属于“独立兼容层”，但它被打包在 SellBoxShop 主 jar 里，而不是单独的兼容 jar。

### 1.20.1 Forge

SellBoxShop 本来就有 SDMShop 经济集成：

- SDMShop 6.x：`net.sixik.sdmshoprework.economy.EconomyManager`
- SDMShop 7.x+：`dev.sixik.sdmeconomy.api.EconomyApi`

OrderToCook 要查找的是：

```text
net.sixik.sdm_economy.api.CurrencyHelper
```

它和 SellBoxShop 现有 SDMShop 集成使用的类名不同，因此通常不会因为同名类冲突。

但两者的余额路由需要通过 SellBoxShop 配置决定：

- `useSdmCurrency=false`：OrderToCook 走 SellBoxShop 内置余额
- `useSdmCurrency=true`：SellBoxShop 余额本身委托给 SDMShop，OrderToCook 最终使用 SDMShop 余额

也就是说，**SellBoxShop 负责统一入口，SDMShop 是否作为余额来源由 SellBoxShop 配置决定**。

### 1.21.1 NeoForge

NeoForge 侧也加入了 `SDMShopIntegration`，目前识别 SDMShop 3.x（Legacy）使用的：

```text
net.sixk.sdmshop.shop.ShopComands
```

读写币种 `sdmcoin`，并通过 SDMShop 自带的 `setMoney` 触发同步。  
SDMShop 3.3.1 仍依赖外部 SDM Economy，安装 SDMShop 时需要同时安装它。

NeoForge 的 SellBox 余额来源由配置决定：

```properties
useSdmCurrency=true
```

如果同时装了 SDMShop、又希望 OrderToCook 使用 SDMShop 余额，需要：

1. 安装 SDMShop + SDM Economy。
2. 在 `config/SellBox/sellbox-common.properties` 设置 `useSdmCurrency=true`。
3. OrderToCook 保持 `sdmShopCurrencyCompat: true`。

此时链路是：

```text
OrderToCook -> SellBoxShop CurrencyHelper -> SellBoxEconomy -> SDMShop
```

如果 `useSdmCurrency=false`，链路会停在 SellBox 内置余额，SDMShop 的外层商店仍有自己的独立余额。

由于 OrderToCook 入口仍使用 `net.sixik.sdm_economy.api.CurrencyHelper`，如果 NeoForge 的 SDMShop/SDM Economy 也提供同名类，可能冲突。真正需要长期共存时，建议改用 OrderToCook 专用 bridge 或 Mixin 方案。

## 4. ViScriptShop 1.20.1

Forge 1.20.1 的 VSS 集成已按 ViScriptShop 1.2.x 的 double API 探测：

```text
com.viscriptshop.util.ViScriptShopServerUtil
getMoney / addMoney / removeMoney / setMoney
```

安装 ViScriptShop 1.20.1 后，在：

```properties
config/SellBox/sellbox-common.properties
```

设置：

```properties
useVssCurrency=true
```

OrderToCook 通过 SellBoxShop 读取余额时会自动走 VSS 余额；这条链路不需要改 OrderToCook。

## 5. 注意事项

- 不要同时安装两个提供 `net.sixik.sdm_economy.api.CurrencyHelper` 的 jar。
- 当前待适配目录只有 `ordertocook-1.3.6-neoforge1.21.1.jar`；Forge 1.20.1 已加入同样的兼容入口，但未拿到 1.20.1 的 OrderToCook jar 做实机验证。
- 关闭 OrderToCook 的 `sdmShopCurrencyCompat` 后，旧币才会重新按物品货币处理。
- 退出服务器不会清空 SellBox 余额；旧币只有在 `oldCoinMode=recycle` 且玩家登录时才会被回收。
