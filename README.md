# AH 牌桌助手（Android 原生）

悬浮窗 + 全自动识别 + 百家乐 EV 策略 + 棋牌出牌建议。
三路识别：本地 TFLite 模型 → 区域 OCR → 云端视觉模型，逐级兜底。

## 功能

- 悬浮窗：拖动、边缘吸附、透明度 15%~100%、折叠、横竖屏热切换
- 抓屏：MediaProjection 半分辨率 5fps，任意 App / 任意渲染引擎
- 识别：
  1. 本地模型（TFLite，`files/models/cards.tflite`，支持 URL 下发 + SHA-256 校验）
  2. 区域 OCR（ML Kit 中文识别，离线）
  3. 云端视觉模型（Gemini / OpenAI 兼容，可开关）
- 策略：
  - 百家乐：按真实补牌规则蒙特卡洛（12 万轮）→ 闲/庄/和概率 → 扣 5% 佣金 EV → 1/4 凯利注额
  - 棋牌：最小可压制 / 结构保留 / 残局逼牌
- 无障碍：只读界面文本，用于新局触发，不做任何点击注入

## 构建

本地：

```bash
./gradlew :app:assembleDebug
# 产物 app/build/outputs/apk/debug/app-debug.apk
```

没有 Android 环境：把仓库推到 GitHub，Actions 会自动构建，
在 Actions 页面下载 `AHHelper-debug` 产物。

签名发布：

```bash
keytool -genkey -v -keystore release.jks -alias ah -keyalg RSA -keysize 2048 -validity 10000
export AH_KEYSTORE=release.jks AH_STORE_PASS=xxx AH_KEY_ALIAS=ah AH_KEY_PASS=xxx
./gradlew :app:assembleRelease
```

## 首次使用

1. 安装 → 依次授予：悬浮窗、无障碍、屏幕捕获
2. 进入游戏 → 悬浮窗出现
3. 设置页填：云端 API Key（可选）、模型 URL（可选）、本金与注码
4. 牌区坐标默认已给一组通用值；不准时在设置页微调 `left,top,right,bottom`

## 本地模型

- 输入 `[1,64,64,3]` float32，输出 `[1,13]`：A,2..10,J,Q,K
- 训练脚本见 `training/`，导出 TFLite 后上传到任意直链，填 URL 即可
- 没有模型时自动降级到 OCR，功能不中断

## 目录

```
app/src/main/java/com/ah/helper/
├─ MainActivity.kt        权限引导
├─ svc/FloatService.kt    悬浮窗
├─ svc/CaptureService.kt  抓屏
├─ svc/A11yService.kt     无障碍读文本
├─ ai/LocalModel.kt       TFLite
├─ ai/Ocr.kt              ML Kit
├─ ai/CloudAI.kt          Gemini / OpenAI
├─ core/Baccarat.kt       EV + 凯利
├─ core/CardAI.kt         出牌建议
├─ core/Locator.kt        自动定位牌区
└─ ui/PanelView.kt        面板
```

## 边界

- 百家乐是负期望游戏，本工具只做"读全牌后选更优一侧"，不产生稳定正收益
- 识别准确率取决于画面；牌面过小时用本地模型 + 紧框坐标
- 云端 AI 会上传截图，注意隐私
