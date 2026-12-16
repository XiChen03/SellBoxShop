# Modrinth 发布

## 项目

- 名称：`sellbox-shop`
- 项目 ID：`vE1WGtlj`

## 1.6.6 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | `wZo0y5Mp` | `SellBoxShop-1.6.6-Forge-1.20.1.jar` |
| NeoForge 1.21.1 | `PJVGVIqj` | `SellBoxShop-1.6.6-NeoForge-1.21.1.jar` |

## 1.6.5 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | 	mVOfh4a | SellBoxShop-1.6.5-Forge-1.20.1.jar |
| NeoForge 1.21.1 | BESdxOb9 | SellBoxShop-1.6.5-NeoForge-1.21.1.jar |

## 1.6.4 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | M4amZefu | SellBoxShop-1.6.4-Forge-1.20.1.jar |
| NeoForge 1.21.1 | 	AhVkSmb | SellBoxShop-1.6.4-NeoForge-1.21.1.jar |

## 1.6.3 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | JiI7X5LX | SellBoxShop-1.6.3-Forge-1.20.1.jar |
| NeoForge 1.21.1 | mAkpq35l | SellBoxShop-1.6.3-NeoForge-1.21.1.jar |

## 1.6.2 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | HjFQcX4b | SellBoxShop-1.6.2-Forge-1.20.1.jar |
| NeoForge 1.21.1 | 1EBg8vWK | SellBoxShop-1.6.2-NeoForge-1.21.1.jar |

## 1.6.1 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | `CdKZ2q8V` | `SellBoxShop-1.6.1-Forge-1.20.1.jar` |
| NeoForge 1.21.1 | `f9pjoNMF` | `SellBoxShop-1.6.1-NeoForge-1.21.1.jar` |

## 1.6.0 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | `aixls2qK` | `SellBoxShop-1.6.0-Forge-1.20.1.jar` |
| NeoForge 1.21.1 | `BoQRvGPR` | `SellBoxShop-1.6.0-NeoForge-1.21.1.jar` |

## 1.5.9 已发布版本

| 平台 | Version ID | 文件 |
|---|---|---|
| Forge 1.20.1 | `GH0xHQNK` | `SellBoxShop-1.5.9-Forge-1.20.1.jar` |
| NeoForge 1.21.1 | `9200Kr8U` | `SellBoxShop-1.5.9-NeoForge-1.21.1.jar` |

页面：

- https://modrinth.com/mod/sellbox-shop/version/GH0xHQNK
- https://modrinth.com/mod/sellbox-shop/version/9200Kr8U

## 接口

```text
POST https://api.modrinth.com/v2/version
Header: Authorization: <token>
```

表单字段：

- `data`：版本元数据 JSON
- `file`：jar 文件

## 元数据

- `metadata/1.5.9-forge.json`
- `metadata/1.5.9-neo.json`

`data` 字段包含中文时，建议先把非 ASCII 字符转成 `\uXXXX` 转义，避免解析错误。

## version_number 长度

Modrinth 限制 `version_number` 最长 **32 字符**。

- Forge：`SellBoxShop-1.5.9-forge-1.20.1`（30）
- NeoForge：`SellBoxShop-1.5.9-neo-1.21.1`（30）

不要用 `SellBoxShop-1.5.9-neoforge-1.21.1`，会超过 32 字符。

## 示例命令

```bash
cd C:\AI\sellbox

node publish/scripts/modrinth-data.js \
  publish/modrinth/metadata/1.5.9-forge.json \
  /tmp/mr-forge-data.json

curl -H "Authorization: $MODRINTH_TOKEN" \
  --form-string "data=$(cat /tmp/mr-forge-data.json)" \
  -F "file=@publish/artifacts/1.5.9/SellBoxShop-1.5.9-Forge-1.20.1.jar" \
  https://api.modrinth.com/v2/version
```
