#!/usr/bin/env node
// 把 __CHANGELOG__ 替换成 UTF-8 changelog，输出 CurseForge metadata。
// 用法: node inject-changelog.js <template.json> <changelog.md> <out.json>
const fs = require('fs');

const [templatePath, changelogPath, outPath] = process.argv.slice(2);
if (!templatePath || !changelogPath || !outPath) {
  console.error('用法: node inject-changelog.js <template.json> <changelog.md> <out.json>');
  process.exit(1);
}

const meta = JSON.parse(fs.readFileSync(templatePath, 'utf8'));
meta.changelog = fs.readFileSync(changelogPath, 'utf8');
fs.writeFileSync(outPath, JSON.stringify(meta, null, 2), 'utf8');
console.log('已生成', outPath);
