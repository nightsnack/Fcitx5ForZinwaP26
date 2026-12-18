# 小企鹅 P26 修改版 · Fcitx5 for P26

**简体中文** · [English](README.en.md)　|　[下载 0.16 Beta](https://github.com/nightsnack/Fcitx5ForZinwaP26/releases/tag/v0.16-beta) · [飞字演示 MP4](docs/flying-demo.mp4) · [反馈问题](https://github.com/nightsnack/Fcitx5ForZinwaP26/issues)

给 ZINWA P26 三排实体键盘做的中文拼音输入法。按实体键打拼音，在想要的候选词下方向上划，词就能上屏。平时屏幕底部只留一排快捷键，需要时再展开数字、符号或 Emoji。

基于 [Fcitx5 for Android 0.1.3](https://github.com/fcitx5-android/fcitx5-android/tree/0.1.3) 的个人修改版，由 [@nightsnack](https://github.com/nightsnack) 维护。

| 第三区上划选「你」 | 继续选「好」 | 输入长句 |
|:---:|:---:|:---:|
| ![模拟键盘的 T 和 Y 对应第三区](docs/images/swipe.png) | ![已选你，还可以为 hao 单独选字](docs/images/partial.png) | ![多行正文与北京烤鸭候选词](docs/images/long2.png) |

## 先试一次飞字

1. 安装 [APK](https://github.com/nightsnack/Fcitx5ForZinwaP26/releases/download/v0.16-beta/Fcitx5-for-P26-0.16-beta.apk)。打开「小企鹅P26修改版」，依次点「启用输入法」和「切换输入法」。建议保留一个备用输入法。
2. 进入「飞字练习」，点输入框，用实体键盘输入 `nihao`。按空格可以直接选第一个候选，也可以单独选字。
3. 看上面的截图。「你」在第三区，就在屏幕模拟键盘的 T / Y 区域上划。接着「好」到了第一区，再在 Q / W 区域上划。实际顺序会随词库和输入记录变化。

屏幕练习和普通拼音输入都不需要 Shizuku。[12 秒真机录屏](docs/flying-demo.mp4) 用练习页模拟上划，演示如何输入「你好，北京！」。在其他应用里用实体键盘飞字，需要下方的硬件支持。

## 实体键盘飞字（实验功能）

目前验证过的组合是 **ZINWA P26、定制 LineageOS、官方 LOS 键盘触控驱动和 Shizuku**。原厂 Android 14、完整官方 LOS 和其他机型尚未验证。APK 支持 arm64-v8a，最低 Android 11。

1. 系统的 Touch keyboard 选择 **Touch Input Mode**。DPAD Mode 只提供方向，无法判断上划发生在哪一区。
2. 启动 [Shizuku](https://github.com/RikkaApps/Shizuku)。打开小企鹅的「手势与飞字」，授权后打开「尝试 Shizuku 飞字」。先用五区测试检查从左到右能否依次得到 1 至 5。
3. 回到中文输入框，按下表找到候选词对应的区域，从底排向上划。长词可能占多个区，在其中任一区上划都能选中。

| 01 | 02 | 03 | 04 | 05 |
|:---:|:---:|:---:|:---:|:---:|
| Q W | E R | T Y | U I | O P |
| A S | D F | G H | J K | L ⌫ |
| Z X | C V | 空格 | B N | M ↵ |

Shizuku 权限范围较广，请只给可信版本授权。适配器检查名为 `touch_kbd` 的设备和 3232 × 906 坐标范围。中文面板显示时会尝试独占键盘触控板，收起面板或切到英文时释放。已有原生飞字支持的固件优先使用驱动。若手势失效，请检查重启后 Shizuku 是否仍在运行，或关闭该选项，直接点选候选词。

## 日常输入

- **组词与联想**　遇到生僻人名可以逐字选。每页最多五个候选，按词长分配宽度。上屏后还可以接着选联想词。
- **翻页和光标**　使用 Shizuku 手势时，有候选词就横滑翻页，空闲时横滑移动光标。可在「手势与飞字」里反转翻页方向。
- **快捷栏**　左右滑动左下角切换标点和数字。点「中 / EN」切换输入语言，点地球切换输入法，点右下角箭头收起面板。
- **自定义词库**　在「自定义词库」里编辑或追加 UTF-8 TXT，每行写全拼、空格和词语，例如 `feizi 飞字`。最多 5,000 行，文件上限 1 MiB。保存后重新进入输入框。
- **界面语言**　在 Language / 界面语言 里选择简体中文、English 或跟随系统。

| 上屏联想 | 快捷数字 | 数字面板 |
|:---:|:---:|:---:|
| ![北京的联想词](docs/images/predict.png) | ![底栏数字](docs/images/quick.png) | ![数字与运算符](docs/images/digits.png) |
| 中文符号 | 英文符号 | Emoji |
| ![中文标点](docs/images/symbols.png) | ![英文标点](docs/images/western.png) | ![表情翻页](docs/images/emoji3.png) |

[查看全部 12 张截图](docs/images) · [Emoji 表情页](docs/images/emoji.png) · [中文设置](docs/images/settings.png)

## 隐私与反馈

APK 未申请 INTERNET 权限。输入法会处理键入的内容，学习数据和自定义词库保存在本机。卸载前请自行保留词库副本。

欢迎[提交问题](https://github.com/nightsnack/Fcitx5ForZinwaP26/issues)，请附机型、系统版本、键盘模式、Shizuku 状态和复现步骤。建议在练习页复现，避免上传聊天记录、密码或私人词库。

## 源码与构建

[下载 0.16 Beta 源码](https://github.com/nightsnack/Fcitx5ForZinwaP26/archive/refs/tags/v0.16-beta-source.zip) · [构建与测试](BUILD.md) · [组件来源和许可](NOTICE.md)

选词逻辑见 [FlyingIME.java](src/FlyingIME.java)，练习页见 [SettingsPage.java](src/SettingsPage.java)，手势识别见 [touch.c](native/touch.c)，词库和转换脚本见 [lex](lex)。最初的发布标签只含说明与演示素材，复现此版本请使用 **v0.16-beta-source** 标签。

## 致谢

感谢 [Fcitx5 for Android](https://github.com/fcitx5-android/fcitx5-android)、[雾凇拼音](https://github.com/iDvel/rime-ice) 和 [Shizuku](https://github.com/RikkaApps/Shizuku) 的贡献者。
