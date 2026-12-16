# 发布目录

这里存放 **GitHub / CurseForge / Modrinth** 三个平台发布所需的内容。

> 日常修改不要上传。只有明确说“三平台同步上传”时，才使用本目录执行发布。

## 目录

```text
publish/
├── README.md                 # 本说明
├── checklist.md              # 发布前检查清单
├── changelog/                # 各版本统一更新说明（主副本）
├── github/                   # GitHub Release 标题、说明、附件
├── curseforge/               # CurseForge changelog、上传元数据
├── modrinth/                 # Modrinth changelog、版本元数据
├── artifacts/                # 本地待上传 jar（不提交）
└── scripts/                  # 辅助脚本（只收集/校验，不自动上传）
```

## 当前版本

| 平台 | 版本 | 状态 |
|---|---|---|
| GitHub | 1.6.6 | 已发布 |
| CurseForge | 1.6.6 | 已上传（文件 ID `10348433` / `10348436`） |
| Modrinth | 1.6.6 | 已发布（版本 ID `wZo0y5Mp` / `PJVGVIqj`） |

## 1.6.6 内容

- F 键查看玩家 BIO（可改键）
- BIO 页面加好友 / 删好友 / 市场按钮
- BIO 性别选择与好友列表性别图标
- 好友传送、离线好友申请、同意/拒绝通知
- 好友列表每个分类 6 行 + 独立滚动条 + 玩家头像
- 市场好友店铺优先、购买弹窗重做、音效和圆角无货遮罩
- 转账右下角通知直接显示金额
- 修复 BIO 状态同步、性别/名字存档和购买弹窗对齐

完整说明见 `publish/changelog/1.6.6.md`。

## 1.6.1 内容

- 聊天栏图片预览
- 右侧单图卡片、时间、预览按钮
- 双击大图、悬浮 URL、右键复制
- 支持 PNG/JPEG/GIF/BMP/TGA，单图上限 30 MB
- `/sellboximg on|off|toggle` 开关
- 完整说明见 `publish/changelog/1.6.1.md`

## 下次发布流程

1. 修改 `gradle.properties` 里的 `mod_version`（Forge / NeoForge 两处）。
2. 在 `publish/changelog/` 新建对应版本说明。
3. 构建两个平台：

   ```bash
   cd forge-1.20.1 && ./gradlew clean jar --offline
   cd ../neoforge-1.21.1 && ./gradlew clean jar --offline
   ```

4. 把 jar 复制到 `publish/artifacts/<版本>/`：
   - `SellBoxShop-<版本>-Forge-1.20.1.jar`
   - `SellBoxShop-<版本>-NeoForge-1.21.1.jar`
5. 更新三个平台目录里的 changelog / 元数据。
6. 按 `checklist.md` 检查。
7. 等用户明确说“三平台同步上传”后，再执行上传。

## 固定项目信息

| 平台 | 项目 | ID |
|---|---|---|
| GitHub | `XiChen03/SellBoxShop` | — |
| CurseForge | `sellbox-shop` | `1605135` |
| Modrinth | `sellbox-shop` | `vE1WGtlj` |

## 编码注意

- 本目录所有文本统一使用 **UTF-8**。
- CurseForge Upload API 对中文 changelog 可能按错误编码保存，发布前优先使用网页端编辑 changelog；或在 `curseforge/` 下使用 HTML 实体版本。
- Modrinth 的 `version_number` 最长 32 字符，NeoForge 使用短格式，例如 `SellBoxShop-1.5.9-neo-1.21.1`。

## 凭据

Token / Cookie / API Key **不写入本目录**。发布时使用环境变量或临时输入，发布完成后清理临时文件。
