# GitHub 发布

## 1.5.9

- 发行说明：`publish/github/1.5.9.md`
- Tag：`v1.5.9`
- 附件：
  - `publish/artifacts/1.5.9/SellBoxShop-1.5.9-Forge-1.20.1.jar`
  - `publish/artifacts/1.5.9/SellBoxShop-1.5.9-NeoForge-1.21.1.jar`

## 发布命令（只在用户明确要求时执行）

```bash
cd C:\AI\sellbox

git add -A
git commit -m "发布 1.5.9"
git push

gh release create v1.5.9 \
  publish/artifacts/1.5.9/SellBoxShop-1.5.9-Forge-1.20.1.jar \
  publish/artifacts/1.5.9/SellBoxShop-1.5.9-NeoForge-1.21.1.jar \
  --title "SellBoxShop 1.5.9" \
  --notes-file publish/github/1.5.9.md \
  --target main
```

## 注意

- `publish/artifacts/` 里的 jar 不提交到 Git。
- 发行说明使用 UTF-8。
- 只有用户明确说“三平台同步上传”时才推送 tag 和创建 Release。
