# 准星助手 (Crosshair Overlay)

一个安卓悬浮准星小插件。玩手游 FPS（比如《三角洲行动》）时开战术侧瞄，屏幕上没有准星，全靠镭射激光对位，可激光在光线强、距离远、场景复杂时是真看不清，经常打偏。这个插件就是在游戏画面上层叠一个自定义准星，帮你快速找到屏幕中心。

![效果图](images/demo.jpg)

## 项目起因

玩《三角洲行动》开战术侧瞄时没有准星，只能靠镭射激光对位，但激光在很多场景下（强光、远距离、贴图复杂）很难看清，容易打偏。网上找了一圈准星工具，要么定制性太弱，要么操作太繁琐。干脆自己写了一个小插件分享出来：**悬浮窗 + 可自定义 + 状态栏一键开关**，不需要 ROOT，装上就能用。

## 达到的效果

- 在**任何应用上层**（包括游戏）居中显示悬浮准星，触控完全穿透，不影响游戏操作
- 进入游戏后，**下拉状态栏点一下磁贴**即可开关准星，无需切出游戏
- 设置页面实时调整，准星外观即改即生效
- 自动读取系统屏幕参数（分辨率 / 密度），适配平板 3:2、手机 19.5:9 / 20:9 等常见比例，任意分辨率下都精确居中

## 功能特性

### 准星样式（8 种）

实心点 · 实心十字 · 中空十字 · T 字型 · 圆环+点 · 圆环+十字 · 四角括号 · 菱形

### 外观自定义

| 选项 | 说明 |
|---|---|
| 颜色 | 8 种预设色板 + H/S/V 三通道滑动取色 |
| 大小 | 16 ~ 120 dp 滑块调节 |
| 透明度 | 0% ~ 100% 滑块调节 |
| 发光 | 开关 + 强度 0~100（模糊发光，弱光场景更醒目） |

### 屏幕适配

- 通过 `getCurrentWindowMetrics` / `getRealMetrics` 读取物理屏幕宽高与 density
- 准星以屏幕几何中心为原点绘制，与长宽比无关，天然适配平板与全面屏
- 主界面实时显示当前设备的分辨率、比例、密度

### 快捷开启

1. **状态栏磁贴（推荐）**：下拉通知栏 → 编辑磁贴 → 添加「准星开关」，游戏中一点即开
2. **常驻通知**：前台服务通知栏内置「显示/隐藏准星」与「退出」按钮
3. **应用内按钮**：打开 App 一键开启/关闭

### 其他

- 前台服务保活：应用授权后自动预启动，磁贴随时可切换，系统不易回收
- 设置持久化：外观参数本地保存，重启不丢失
- 无 ROOT、无外部依赖注入，纯悬浮窗绘制

## 技术架构

```
Flutter（设置界面）──MethodChannel JSON──▶ Kotlin 前台服务 CrosshairOverlayService
      │                                        │  WindowManager.addView
      │                                        ▼
      └── SharedPreferences（唯一数据源）   CrosshairView（Canvas 绘制 8 种样式 + 发光）

QuickSettingsTile / 通知按钮 ──▶ CrosshairOverlayService 开关
```

- 设置界面：Flutter（`lib/`）
- 悬浮窗绘制：原生 Kotlin Canvas（`android/.../CrosshairView.kt`），离屏 Bitmap + `BlurMaskFilter` 实现发光，轻量省电
- 最低支持：Android 8.0+（API 26）

## 构建

```bash
# 正式版
flutter build apk --release

# 产物
build/app/outputs/flutter-apk/app-release.apk
```

## 目录结构

```
lib/                       # Flutter 设置界面
  screens/home_screen.dart # 主页面
  models/                  # 设置模型
  controllers/             # 状态控制器
  services/                # MethodChannel 封装
  widgets/                 # 准星预览画笔
android/app/src/main/kotlin/com/uvi/crosshair_overlay/
  CrosshairOverlayService.kt # 前台服务 + 悬浮窗管理
  CrosshairView.kt           # 准星 Canvas 绘制
  CrosshairTileService.kt    # 状态栏磁贴
  CrosshairSettings.kt       # 设置持久化
  MainActivity.kt            # MethodChannel 桥接
```

## 使用说明

1. 安装后打开 App，授权「显示在其他应用上层」权限
2. 下拉通知栏，把「准星开关」磁贴添加到快捷开关
3. 进入游戏，点磁贴或通知按钮开启准星
4. 可在主界面实时调整样式、颜色、大小、透明度与发光

> 注意：请遵守游戏平台的使用规则。