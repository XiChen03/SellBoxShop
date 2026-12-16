# GitHub 发布

## 1.6.6

- 发行说明：`publish/github/1.6.6.md`
- Tag：`v1.6.6`
- 附件：
  - `publish/artifacts/1.6.6/SellBoxShop-1.6.6-Forge-1.20.1.jar`
  - `publish/artifacts/1.6.6/SellBoxShop-1.6.6-NeoForge-1.21.1.jar`
- Release：https://github.com/XiChen03/SellBoxShop/releases/tag/v1.6.6

## 1.6.5

- 发行说明：publish/github/1.6.5.md
- Tag：1.6.5
- 附件：
  - publish/artifacts/1.6.5/SellBoxShop-1.6.5-Forge-1.20.1.jar
  - publish/artifacts/1.6.5/SellBoxShop-1.6.5-NeoForge-1.21.1.jar
- Release：https://github.com/XiChen03/SellBoxShop/releases/tag/v1.6.5

## 1.6.4

- 发行说明：publish/github/1.6.4.md
- Tag：1.6.4
- 附件：
  - publish/artifacts/1.6.4/SellBoxShop-1.6.4-Forge-1.20.1.jar
  - publish/artifacts/1.6.4/SellBoxShop-1.6.4-NeoForge-1.21.1.jar
- Release：https://github.com/XiChen03/SellBoxShop/releases/tag/v1.6.4

## 1.6.3

- 发行说明：publish/github/1.6.3.md
- Tag：1.6.3
- 附件：
  - publish/artifacts/1.6.3/SellBoxShop-1.6.3-Forge-1.20.1.jar
  - publish/artifacts/1.6.3/SellBoxShop-1.6.3-NeoForge-1.21.1.jar
- Release：https://github.com/XiChen03/SellBoxShop/releases/tag/v1.6.3

## 1.6.2

- 发行说明：publish/github/1.6.2.md
- Tag：1.6.2
- 附件：
  - publish/artifacts/1.6.2/SellBoxShop-1.6.2-Forge-1.20.1.jar
  - publish/artifacts/1.6.2/SellBoxShop-1.6.2-NeoForge-1.21.1.jar
- Release：https://github.com/XiChen03/SellBoxShop/releases/tag/v1.6.2

## 1.6.1

- 发行说明：`publish/github/1.6.1.md`
- Tag：`v1.6.1`
- 附件：
  - `publish/artifacts/1.6.1/SellBoxShop-1.6.1-Forge-1.20.1.jar`
  - `publish/artifacts/1.6.1/SellBoxShop-1.6.1-NeoForge-1.21.1.jar`
- Release：https://github.com/XiChen03/SellBoxShop/releases/tag/v1.6.1

## 1.6.0

- 发行说明：`publish/github/1.6.0.md`
- Tag：`v1.6.0`
- 附件：
  - `publish/artifacts/1.6.0/SellBoxShop-1.6.0-Forge-1.20.1.jar`
  - `publish/artifacts/1.6.0/SellBoxShop-1.6.0-NeoForge-1.21.1.jar`

## 发布命令（只在用户明确要求时执行）

```bash
cd C:\AI\sellbox

git add -A
git commit -m "发布 1.6.0"
git push

gh release create v1.6.0 \
  publish/artifacts/1.6.0/SellBoxShop-1.6.0-Forge-1.20.1.jar \
  publish/artifacts/1.6.0/SellBoxShop-1.6.0-NeoForge-1.21.1.jar \
  --title "SellBoxShop 1.6.0" \
  --notes-file publish/github/1.6.0.md \
  --target main
```

## 注意

- `publish/artifacts/` 里的 jar 不提交到 Git。
- 发行说明使用 UTF-8。
- 只有用户明确说“三平台同步上传”时才推送 tag 和创建 Release。
