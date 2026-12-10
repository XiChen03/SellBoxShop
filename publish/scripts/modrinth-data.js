#!/usr/bin/env node
// 把 Modrinth metadata 里的非 ASCII 字符转成 \uXXXX，供 curl data 字段使用。
// 用法: node modrinth-data.js <meta.json> <out.json>
const fs = require('fs');

const [src, dst] = process.argv.slice(2);
if (!src || !dst) {
  console.error('用法: node modrinth-data.js <meta.json> <out.json>');
  process.exit(1);
}

const obj = JSON.parse(fs.readFileSync(src, 'utf8'));
const json = JSON.stringify(obj);
const ascii = json.replace(/[\u0080-\uFFFF]/g, c =>
  '\\u' + c.charCodeAt(0).toString(16).padStart(4, '0'));
fs.writeFileSync(dst, ascii, 'ascii');
console.log('已生成', dst);
