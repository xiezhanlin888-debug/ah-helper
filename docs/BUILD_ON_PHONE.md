# 在手机上把源码变成 APK（无需电脑）

## 方案 A：GitHub Actions（推荐，全程手机可完成）

1. 手机浏览器打开 github.com → 新建仓库 `ah-helper`（Private 也可以）
2. 进仓库 → **Add file → Upload files** → 把本 ZIP 解压后的**所有文件**（不是 ZIP 本身）拖进去
   - iOS 上先在「文件」App 里点 ZIP 解压，再全选文件夹内容上传
3. 提交后进 **Actions** 标签 → 第一次会提示启用 workflow → 点 **Enable**
4. 等 3~5 分钟，构建完成 → 点进那次 run → 底部 **Artifacts** → 下载 `AHHelper-debug`
5. 下载得到 zip，解压出不带 debug 后缀的 `.apk` → 安装（需允许「未知来源」）

> 已内置 `.github/workflows/android.yml`，push 即自动出包，不用改任何配置。

## 方案 B：Android Studio（有电脑时）

1. 解压 ZIP，Android Studio → Open → 选 `AHHelper` 目录
2. 首次会提示下载 Gradle / SDK，点同意
3. `Build → Build Bundle(s)/APK(s) → Build APK(s)`
4. 产物在 `app/build/outputs/apk/debug/app-debug.apk`

## 方案 C：命令行

```bash
cd AHHelper
gradle :app:assembleDebug        # 或 ./gradlew（用 Android Studio 生成 wrapper 后）
# 产物 app/build/outputs/apk/debug/app-debug.apk
```

## 出正式签名包（发布用）

```bash
keytool -genkey -v -keystore release.jks -alias ah -keyalg RSA -keysize 2048 -validity 10000
export AH_KEYSTORE=release.jks AH_STORE_PASS=你的密码 AH_KEY_ALIAS=ah AH_KEY_PASS=你的密码
gradle :app:assembleRelease
# 产物 app/build/outputs/apk/release/app-release.apk
```

## 装完第一次打开

| 步骤 | 操作 |
| --- | --- |
| 1 | 点「① 悬浮窗权限」→ 允许 |
| 2 | 点「② 无障碍服务」→ 找到「AH 牌桌助手」→ 打开 |
| 3 | 点「③ 屏幕捕获 + 启动」→ 弹窗点「立即开始」 |
| 4 | 打开游戏 → 悬浮窗自动出现 |
| 5 | 悬浮窗可拖动、吸附边缘、拉透明度、点「—」折叠 |

## 接 AI（可选）

设置页填：

- 提供方：`gemini` 或 `openai`
- API Key
- 模型：`gemini-2.0-flash` / `gpt-4o-mini`
- 打开「识别失败时调用云端」

不填也能跑：本地 OCR 全程离线可用。

## 本地模型（可选，装了更准更快）

1. 按 `training/README.md` 训练 13 类牌面 → 导出 `cards.tflite`
2. 传任意直链（GitHub Release / 对象存储）
3. 设置页填「模型下载地址」+「SHA-256」→ 保存即自动下载
4. 没有模型时自动降级到 OCR，不报错
