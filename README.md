<h1 align="center">武商一卡通 · 轻版</h1>

<p align="center"><strong>WBU Pocket</strong>　·　Android 8.0+　·　0.1.3 测试版　·　非官方学生项目</p>

在安卓手机上直接打开武汉商学院一卡通。用自己的校园账号登录，点进洗浴、洗衣或吹风机等服务，就能用手机相机扫设备码。已适配的扫码流程无需打开微信或企业微信。

<p align="center">
  <a href="docs/screenshots/home.png"><img src="docs/screenshots/home.png" width="30%" alt="首页，常用设备和生活缴费"></a>
  <a href="docs/screenshots/hall.png"><img src="docs/screenshots/hall.png" width="30%" alt="大厅，卡片管理和校区服务"></a>
  <a href="docs/screenshots/login.png"><img src="docs/screenshots/login.png" width="30%" alt="学校登录页，金智认证和学号登录"></a>
</p>

<p align="center"><sub>首页 · 大厅 · 登录页　|　点击图片查看大图。前两张使用公开页面预览，登录后的内容以学校实际配置为准。</sub></p>

> [!WARNING]
> 测试时，学校一卡通入口和部分登录页使用明文 HTTP。**看到顶栏「HTTP 未加密」时，请勿输入密码。** 只在核对过域名的 HTTPS 页面登录。若只有明文入口或出现证书错误，请停止登录，向学校确认安全入口。

## 安装与使用

1. 在仓库的 **Releases** 中选择附带 APK 的版本，下载 `WBU-Pocket-0.1.3.apk`，核对安装包来源和同版 `SHA256SUMS.txt`。若尚未提供安装包，可[从源码构建](CONTRIBUTING.md#本地构建)。同一签名的旧版可直接覆盖升级。
2. 用系统文件管理器安装 APK，保留可用的 Android System WebView。打开应用，在学校网页完成本人账号认证。
3. 从首页或大厅选设备。等顶栏显示「扫码就绪」，点设备页的「扫码洗」或「扫一扫」，首次使用时允许相机权限。首页通用「扫一扫」暂未适配。
4. 确认前核对设备类型、编号和收费规则。是否能用校园卡余额由服务页面决定。**提交设备码后可能直接计费**，请勿重复提交。洗浴结束后，务必在原页面确认已停止计费，关闭应用不会结束用水。

## 哪些入口可用

| 入口 | 当前验证情况 |
| --- | --- |
| 北校区洗浴、U净洗衣机、U净吹风机 | 已有同学反馈早期版本在手机上可以使用。0.1.3 保留同一套扫码逻辑。 |
| U净饮水机 | 模拟页面可调起扫码并取消，现场启停和结算待验证。 |
| U净洗鞋机、U净烘干机 | 共用洗衣服务页面，具体机型待现场验证。 |
| 马影河校区、生活缴费、卡片管理 | 保留学校网页入口，未逐项验证交易。马 1 栋智能控水未接入相机。 |

「扫码就绪」表示应用可以接收网页的扫码请求。需要微信授权、微信支付、蓝牙或定位的服务可能无法使用。0.1.3 的模拟器测试没有使用真实账号下单。

## 使用技巧

- **只想检查设备码**　右上角「•••」→「离线验码」。可以拍摄或选择照片，只在本机检查格式，不提交订单。
- **扫码按钮没反应**　在对应设备页打开「•••」→「扫码诊断」→「重新检测」。订单状态不明时先查订单和校园卡流水。
- **想恢复学校原布局**　选择「•••」→「切换原版网页」，无需刷新。美化只作用于一卡通登录页、首页和大厅，校园插画随手机时间切换日景和夜景。
- **需要换账号**　结束使用中的设备后，选择「•••」→「退出并切换账号」，清除应用内的 Cookie、网页存储和缓存。这不能保证撤销服务端会话。

## 隐私与反馈

应用只声明联网和相机权限。登录和交易由学校及 U净 的在线网页处理，项目没有中转服务器。应用不代填或保存密码，不保存相机帧和扫码记录。网页可在应用内的 WebView 中保存会话。在线扫码经本人确认后，设备码会交给发起扫码的服务页面。

反馈问题请提供应用版本、Android 版本、入口名称和提示文字。**请勿公开学号、密码、验证码、付款码、设备二维码、订单号、完整登录链接或 Cookie。**

## 参与开发

项目使用 Java、Android WebView 和本地 JavaScript / CSS。开发环境为 Windows、PowerShell 7.2+、JDK 21 和 Node.js 18+。仅运行测试无需 Android SDK。

```powershell
pwsh -File .\build.ps1 -TestsOnly
```

[本地构建与贡献指南](CONTRIBUTING.md) · [版本记录](CHANGELOG.md) · [第三方依赖声明](licenses/NOTICE.txt)

## 致谢

- 感谢 [ClassFlow](https://github.com/ClassFlow-Team/ClassFlow)（Apache License 2.0，基于 [shiguangschedule / 拾光课程表](https://github.com/XingHeYuZhuan/shiguangschedule) 衍生，版权归 XingHeYuZhuan 与 shiro123444 等作者所有）公开武汉商学院校园服务的实现。开发时参考了项目关于网页登录和扫码流程的说明，吹风机、饮水机和洗衣机短链的设备码分类（含 `/6d/`、`/ed/`、`/hd/`、`/w/`、`/wm/` 及 `download` 保留路径）参考了 [UjingQrLink.kt](https://github.com/ClassFlow-Team/ClassFlow/blob/7baf045316c4dc759a5498e351e241b6ff95940c/app/src/main/java/com/shiro/classflow/data/network/wbu/UjingQrLink.kt)。轻版独立使用 Java 和 WebView 实现适配逻辑，未复制 ClassFlow 的源码文件，也未引入其运行时依赖。
- 感谢 [ZXing](https://github.com/zxing/zxing) 的维护者和贡献者。应用直接使用 **ZXing Core 3.5.4** 识别相机画面和照片中的二维码，随包附有 [Apache License 2.0](licenses/Apache-2.0.txt) 和[版权声明](licenses/NOTICE.txt)。

## 开发署名

本项目代码使用 **codex gpt6.3astra** 编写。开源发布前的隐私排查、开源协议核查、文档署名补充与 GitHub 仓库/Release 发布由 Antigravity 协助完成。

## 许可与归属

本项目自写代码和原创插画采用 [MIT 许可](LICENSE)。学校和 U净 的网页、商标及服务归各自权利人所有。本项目由学生独立维护，与校方和服务商无官方隶属关系。
