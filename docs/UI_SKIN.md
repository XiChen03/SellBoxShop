# 自定义 UI 图片

SellBoxShop 的界面部件支持用图片替换。默认素材在：

```text
assets/sellbox/textures/gui/ui/
```

对应本地源码：

```text
forge-1.20.1/src/main/resources/assets/sellbox/textures/gui/ui/
neoforge-1.21.1/src/main/resources/assets/sellbox/textures/gui/ui/
```

## 使用方式

### 资源包覆盖（推荐）

在自己的资源包里建同样的目录：

```text
assets/sellbox/textures/gui/ui/
```

放入同名 PNG 和 `ui.json`，游戏会优先使用资源包里的文件。

### 直接改模组 jar

解压 jar，替换：

```text
assets/sellbox/textures/gui/ui/*.png
```

再重新打包即可。适合个人整合包。

## 默认配置

`ui.json` 默认：

```json
{
  "enabled": true,
  "parts": {
    "button": {
      "texture": "button.png",
      "width": 16,
      "height": 16,
      "slice": [4, 4, 4, 4]
    }
  }
}
```

- `enabled`：总开关
- `texture`：相对于 `textures/gui/ui/` 的文件名
- `width` / `height`：原图尺寸
- `slice`：九宫格 `[左, 右, 上, 下]`，单位像素；写 `[0,0,0,0]` 表示整图拉伸

默认 PNG 是透明的，所以不改图片不会有视觉变化；替换成自己的图后立即生效。

## 部件列表

| 部件 | 用在哪里 |
|---|---|
| `scrim` | 全屏遮罩 |
| `panel` | 主面板、弹窗 |
| `button` | 普通按钮 |
| `button_hover` | 按钮悬浮 |
| `button_selected` | 选中按钮 / 页签 |
| `input` | 输入框 |
| `input_focused` | 输入框聚焦 |
| `list_row` | 列表行 |
| `list_row_hover` | 列表行悬浮 |
| `list_row_selected` | 列表行选中 |
| `cell` | 物品格 |
| `cell_hover` | 物品格悬浮 |
| `scrollbar_track` | 滚动条轨道 |
| `scrollbar_thumb` | 滚动条滑块 |
| `divider` | 分隔线 |
| `tab` | 页签 |
| `tab_selected` | 选中页签 |
| `tooltip` | 提示框 |
| `checkbox` | 未选中勾选框 |
| `checkbox_on` | 已选中勾选框 |

## 绘制建议

- 建议用 16×16 或 32×32，保持像素风清晰。
- 需要拉伸的部件用九宫格，四角不要画内容。
- 按钮文字由模组绘制，图片不要带文字。
- 图片支持透明通道，可以只画边框/高光。
- 修改后执行 `/sellbox reload`，或按 `F3+T` 重载资源。

## 注意

- 图片路径和 `ui.json` 里的 `texture` 必须一致。
- 资源包优先级高于模组内置资源。
- 如果 `ui.json` 解析失败，模组会退回到纯色主题绘制。

## 暂不覆盖

以下不属于本模组自绘的普通 GUI 部件，暂不替换：

- 物品悬停提示框的原版背景
- 屏幕右上角余额 HUD
- 扩展通知 overlay
- JEI / REI / EMI 的界面
- 原版库存、合成书等第三方界面
- 字体本身（只替换背景/边框/按钮图片，不替换文字字体）
