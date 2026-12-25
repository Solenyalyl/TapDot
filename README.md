# 轻点连点器 1.0

**[下载 Android 安装包 TapDot.apk](https://github.com/Solenyalyl/TapDot/releases/download/v1.0/TapDot.apk)** · [查看 v1.0 发布说明](https://github.com/Solenyalyl/TapDot/releases/tag/v1.0)

安装包 SHA-256 为 `f4b7453604f95d734b7678e56f2d27d25ad9c9dfaff5e783d5e1f2a56f6f5705`。

单点重复点击工具，最低 Android 7.0（API 24）。无需 Root。应用不申请联网权限，不读取窗口内容。由 Android 无障碍服务显示控制栏和准星、发送触摸手势。悬浮窗显示期间仅在内存中记录最近的窗口应用包名，用于检测应用切换。关闭悬浮窗即清除。

## 安装与使用

1. 把 TapDot.apk 传到手机，点开安装。打开「轻点连点器」，点「去开启无障碍服务」，在系统无障碍设置的已下载或已安装服务中开启同名服务，然后返回。
2. 输入点击次数和间隔，点「显示悬浮窗」。此时不会自动开始。可以先用默认的 10 次、500 ms，将蓝色准星拖到本页深色试点区，点「清零」，再点悬浮栏「开始」，核对试点区的实际收数。
3. 切到目标应用，拖动准星，让中心小圆点对准要点的位置。抓住控制栏上方的横条或数字可移动控制栏，避免挡住准星。点「设置」可以直接修改并保存参数。
4. 点「开始」约 200 ms 后发出首次点击，执行时准星变绿并允许触摸穿透。悬浮栏显示剩余次数。点「停止」结束本轮，已发出的手势可能仍会完成。下一次开始将从头计数。
5. 点 × 关闭悬浮窗。需要完全关闭服务时，在主页点「管理无障碍服务」，在系统设置中关闭它。

Android 13 及以上版本可能对手动安装的应用限制无障碍设置。仅在确认信任安装包后，参考 [Android 官方说明](https://support.google.com/android/answer/12623953?hl=zh-Hans)。设备菜单和厂商限制可能不同。

## 参数与注意事项

- 次数为 1 至 999999 的整数，间隔为 1 至 3600000 ms 的整数。默认 10 次、500 ms。1000 ms 为 1 秒。
- 间隔按相邻点击的开始时间计算。单次按下设为 12 ms，等待系统回调后再调度。极短间隔会变慢。系统完成手势不代表目标应用一定响应。若目标应用漏点，可增加间隔。
- 熄屏关闭悬浮窗。屏幕配置变化会中断当前轮次并重置准星。收到不同应用的窗口状态事件时会尝试停止，可能受系统弹窗或事件延迟影响，无法识别同一应用内的页面切换。换页面前请手动停止，避免在付款、授权、删除等敏感页面使用。
- 仅针对手机主屏单点操作。部分系统页面和应用会限制悬浮或模拟触摸。运行时避免其他触摸，放大和触摸探索等功能也可能干扰点击。

## 从源码构建

使用 JDK 17、Android SDK Platform 35、Build Tools 35.0.1。项目无第三方运行时依赖。Windows 下在项目根目录运行 PowerShell 脚本，设置 ANDROID_HOME 后执行：

    .\build.ps1

也可通过 -Platform 指定 android.jar 文件，通过 -Tools 指定构建工具目录。脚本会先运行 tests/LoopTest.java 的模拟测试，然后使用 aapt2、javac、D8、zipalign 和 apksigner 生成并核验 build/TapDot.apk。也可通过 Android Studio 打开 Gradle 工程（AGP 8.7.3，Gradle 8.9，JDK 17）。

第一次执行脚本会在 .signing 中生成本地签名密钥和口令文件，请妥善保管，切勿外发。源码压缩包不含这两个文件。使用新密钥签名的 APK 无法直接覆盖旧签名的安装包。

功能参考 [Android 手势分发](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService#dispatchGesture(android.accessibilityservice.GestureDescription,%20android.accessibilityservice.AccessibilityService.GestureResultCallback,%20android.os.Handler)) 和 [无障碍悬浮窗](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_ACCESSIBILITY_OVERLAY)。
