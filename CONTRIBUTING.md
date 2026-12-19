# 参与武商一卡通 · 轻版

欢迎反馈页面变化、适配问题和使用体验。报告问题前可先切换一次原版网页，确认异常发生在哪个界面。若涉及订单，先向校园卡或设备服务方核对状态。

## 本地构建

在 Windows 上用 PowerShell 7.2 或更高版本打开项目根目录，准备 JDK 21 和 Node.js 18+。请确保 `java`、`javac`、`jar`、`keytool` 和 `node` 可从命令行调用。首次运行会从 Maven Central 下载 ZXing Core 3.5.4 到 `build/deps/`，校验 SHA-256 后再使用。

```powershell
# Java 和 JavaScript 测试。无需 Android SDK、手机或校园账号。
pwsh -File .\build.ps1 -TestsOnly

# 检查源码清单、文档和插图。无需签名。
pwsh -File .\tools\package.ps1 -CheckOnly
```

生成 APK 还需要 Android SDK Platform 36 和 Build-Tools 36.0.0。脚本依次使用 `ANDROID_HOME`、`ANDROID_SDK_ROOT` 或当前用户的默认 SDK 目录，也可以用 `-Sdk` 指定路径。无需 Gradle。

```powershell
pwsh -File .\build.ps1
pwsh -File .\tools\package.ps1
```

完整构建会先运行测试，再编译、签名并验证 APK。产物在 `dist/`。打包脚本只收录清单中的文件，生成源码 ZIP 和校验文件 `SHA256SUMS.txt`。校验时将以下输出和同版清单逐项比对。

```powershell
Get-FileHash .\dist\WBU-Pocket-0.1.3.apk, .\dist\WBU-Pocket-0.1.3-source.zip -Algorithm SHA256
```

首次完整构建会在 `%LOCALAPPDATA%\WbuPocket\signing` 建立本机测试签名，口令由当前 Windows 用户的 DPAPI 保护。不同签名的 APK 不能相互覆盖。不要提交私钥、口令或该目录的备份。公开分发 APK 前请确定长期使用的签名并妥善保管，后续升级需保持签名一致。

## 代码位置

| 修改内容 | 主要文件 |
| --- | --- |
| 网页容器、账号切换、扫码确认 | [MainActivity.java](src/io/github/wbupocket/MainActivity.java) |
| 服务入口和设备码分类 | [Route.java](src/io/github/wbupocket/Route.java) |
| 相机、照片和二维码识别 | [ScanActivity.java](src/io/github/wbupocket/ScanActivity.java) · [Decoder.java](src/io/github/wbupocket/Decoder.java) |
| 原生界面 | [Ui.java](src/io/github/wbupocket/Ui.java) · [主题](res/values/styles.xml) |
| 网页扫码适配 | [scan.js](assets/scan.js) |
| 校园插画、入口图标与网页样式 | [campus.svg](assets/campus.svg) · [appearance.js](assets/appearance.js) · [appearance.css](assets/appearance.css) |

## 提交前检查

- 请用虚构设备码和模拟页面补充[测试](tests/)。默认测试不登录学校、不调用真实设备。若要本机验证淋浴贴纸照片，可给 `build.ps1 -TestsOnly` 传入 `-Photo` 和项目目录外的本机文件路径。不要把照片或识别出的完整链接提交到仓库。
- 界面改动请检查小屏、输入法弹出和「切换原版网页」。保留原网页登录表单、设备按钮、地址提示和用户确认步骤。
- 新增或删除文件时同步更新[打包清单](tools/package.ps1)。先将审阅过的文件加入 Git 暂存区，再运行上面的两条检查命令。在 Git 仓库中，`-CheckOnly` 会比对清单与暂存区的文件名。在解压的源码目录中，它会检查文件和本地链接。
- GitHub Actions 在推送到 `main` 或提交拉取请求时执行同样两项检查。工作流不签名、不上传 APK。新增依赖时请说明来源和许可。
- 反馈中只保留设备类别、入口名称、系统与应用版本、复现步骤和提示文字。移除真实姓名、学号、登录链接、设备码、Cookie、交易记录和完整日志。涉及账号或支付的敏感问题请勿在公开 Issue 中披露细节。

## 发版核对

1. 在 [AndroidManifest.xml](AndroidManifest.xml) 中维护 `versionCode` 和 `versionName`，同步更新首页说明、截图和[版本记录](CHANGELOG.md)。
2. 从干净的源码目录完成构建与打包，核对安装包签名、权限和 SHA-256。解压源码包，确认能单独运行 `-TestsOnly`。
3. 把 APK、源码 ZIP 和对应的 `SHA256SUMS.txt` 作为同一版本的发布附件。不要上传整个 `build/` 或 `dist/`，也不要把 APK 提交进源码仓库。
