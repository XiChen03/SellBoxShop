# 发布规则（重要）

- **日常修改不要直接上传。**
  - 不执行 `git push`
  - 不创建 GitHub Release
  - 不上传 CurseForge
  - 不上传 Modrinth
- 所有发布所需内容统一放在 `publish/` 下，按平台分类整理。
- 只有用户明确说 **“三平台同步上传”**（或明确指定某个平台）时，才执行对应平台的上传。
- 上传前必须确认：
  1. 版本号已更新
  2. 两个平台的 jar 都已构建成功
  3. changelog 已写好且编码正常
  4. 目标项目 ID / 文件 ID 正确
- Token、Cookie、API Key 不写入仓库文件，也不写进本目录。
- `publish/artifacts/` 只保存本地待上传的 jar，已通过 `.gitignore` 排除，不提交。
