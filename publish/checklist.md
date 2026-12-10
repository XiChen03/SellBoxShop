# 发布前检查清单

## 版本与构建

- [ ] `forge-1.20.1/gradle.properties` 的 `mod_version` 已更新
- [ ] `neoforge-1.21.1/gradle.properties` 的 `mod_version` 已更新
- [ ] Forge `clean jar` 构建成功
- [ ] NeoForge `clean jar` 构建成功
- [ ] 两个 jar 已复制到 `publish/artifacts/<版本>/`
- [ ] jar 内 `mods.toml` / `neoforge.mods.toml` 的版本与文件名一致

## 内容

- [ ] `publish/changelog/<版本>.md` 已写好
- [ ] GitHub / CurseForge / Modrinth 三份 changelog 内容一致
- [ ] 没有乱码（UTF-8）
- [ ] CurseForge 中文 changelog 在网页端预览正常

## 元数据

- [ ] GitHub tag：`v<版本>`
- [ ] CurseForge 项目 ID：`1605135`
- [ ] CurseForge game version ID：
  - 1.20.1 = `9990`
  - 1.21.1 = `11779`
  - Forge = `7498`
  - NeoForge = `10150`
  - Client = `9638`
  - Server = `9639`
- [ ] Modrinth 项目 ID：`vE1WGtlj`
- [ ] Modrinth version_number 不超过 32 字符

## 权限与收尾

- [ ] 用户已明确要求“三平台同步上传”
- [ ] Token 只放在临时环境变量/命令中，不写入文件
- [ ] 上传后删除临时 Cookie、脚本、元数据
- [ ] 记录各平台返回的文件 ID / 版本 ID
