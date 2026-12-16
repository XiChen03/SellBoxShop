# CurseForge 发布

## 项目

- 名称：`sellbox-shop`
- 项目 ID：`1605135`

## 1.6.6 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | `SellBoxShop-1.6.6-Forge-1.20.1.jar` | `10348433` |
| NeoForge 1.21.1 | `SellBoxShop-1.6.6-NeoForge-1.21.1.jar` | `10348436` |

## 1.6.5 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | SellBoxShop-1.6.5-Forge-1.20.1.jar | 10334558 |
| NeoForge 1.21.1 | SellBoxShop-1.6.5-NeoForge-1.21.1.jar | 10334561 |

## 1.6.4 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | SellBoxShop-1.6.4-Forge-1.20.1.jar | 10318072 |
| NeoForge 1.21.1 | SellBoxShop-1.6.4-NeoForge-1.21.1.jar | 10318074 |

## 1.6.3 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | SellBoxShop-1.6.3-Forge-1.20.1.jar | 10310381 |
| NeoForge 1.21.1 | SellBoxShop-1.6.3-NeoForge-1.21.1.jar | 10310391 |

## 1.6.2 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | SellBoxShop-1.6.2-Forge-1.20.1.jar | 10308877 |
| NeoForge 1.21.1 | SellBoxShop-1.6.2-NeoForge-1.21.1.jar | 10308881 |

## 1.6.1 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | `SellBoxShop-1.6.1-Forge-1.20.1.jar` | `10295242` |
| NeoForge 1.21.1 | `SellBoxShop-1.6.1-NeoForge-1.21.1.jar` | `10295248` |

## 1.6.0 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | `SellBoxShop-1.6.0-Forge-1.20.1.jar` | `10194566` |
| NeoForge 1.21.1 | `SellBoxShop-1.6.0-NeoForge-1.21.1.jar` | `10194570` |

## 1.5.9 已上传文件

| 平台 | 文件 | 文件 ID |
|---|---|---|
| Forge 1.20.1 | `SellBoxShop-1.5.9-Forge-1.20.1.jar` | `10084808` |
| NeoForge 1.21.1 | `SellBoxShop-1.5.9-NeoForge-1.21.1.jar` | `10084811` |

文件页：

- https://www.curseforge.com/minecraft/mc-mods/sellbox-shop/files/10084808
- https://www.curseforge.com/minecraft/mc-mods/sellbox-shop/files/10084811

## Game Version ID

| 名称 | ID |
|---|---|
| Minecraft 1.20.1 | `9990` |
| Minecraft 1.21.1 | `11779` |
| Forge | `7498` |
| NeoForge | `10150` |
| Client | `9638` |
| Server | `9639` |

## 上传接口

```text
POST https://minecraft.curseforge.com/api/projects/1605135/upload-file
Header: X-Api-Token: <token>
```

字段：

- `metadata`：JSON 字符串
- `file`：jar 文件

## 元数据模板

- `metadata/1.5.9-forge-upload.json`
- `metadata/1.5.9-neo-upload.json`

模板里的 `__CHANGELOG__` 需要用 `publish/curseforge/1.5.9.md` 的内容替换。

## 编码问题

CurseForge Upload API 保存中文 changelog 时可能按错误编码显示成 `�޸�...`。

处理方式，按优先级：

1. 上传后在 CurseForge 网页端手动编辑文件 changelog（推荐）
2. 使用 HTML 实体版本的 changelog（纯 ASCII）
   - `publish/curseforge/1.5.9.htmlentities.html`
   - metadata 的 `changelogType` 改为 `html`，`changelog` 使用该文件内容
3. 使用英文 changelog

不要只依赖 API 上传中文 changelog。

## 示例命令

```bash
cd C:\AI\sellbox

# 生成最终 metadata（替换 __CHANGELOG__）
node publish/scripts/inject-changelog.js \
  publish/curseforge/metadata/1.5.9-forge-upload.json \
  publish/curseforge/1.5.9.md \
  /tmp/cf-forge-meta.json

curl -H "X-Api-Token: $CF_TOKEN" \
  --form-string "metadata=$(cat /tmp/cf-forge-meta.json)" \
  -F "file=@publish/artifacts/1.5.9/SellBoxShop-1.5.9-Forge-1.20.1.jar" \
  https://minecraft.curseforge.com/api/projects/1605135/upload-file
```

Cloudflare 可能要求浏览器 Cookie；如果被拦截，先在浏览器完成验证，再复用 Cookie，不要绕过验证。
