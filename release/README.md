# 小企鹅P26修改版 · Fcitx5 for P26

0.22 Beta，面向 P26 实体键盘。非 Fcitx 官方发行版。安装包仅含 arm64-v8a，最低 Android 11。本版开发测试设备为 P26 定制 LineageOS，未验证其他机型、原厂 Android 14 或未修改的 LOS。

## 新版体验

在「界面语言 / Language」选择简体中文、English 或跟随系统。打开「飞字练习」，点输入框后用实体键盘打 nihao，试着在屏幕模拟键盘第三区上划选「你」，再在第一区上划选「好」。实际候选顺序可能随词库和使用记录变化。模拟区只在练习页生效，无需 Shizuku。

## 启用

安装后点桌面图标，在 Enable keyboard 启用输入法，再点 Select keyboard 选中。请保留另一款可用输入法作为备用，先在普通搜索框中测试。不要在密码、支付或工作资料里测试。APK 需要成为输入法才能处理键入的内容。没有申请 INTERNET 权限，学习记录与自定义词库只保存在设备上。卸载可能丢失学习记录。

- 直接键入拼音，空格选首词。轻点候选字可以分段组词。
- 实体键盘横滑默认左滑下一页、右滑上一页。Gestures 页面可反向。
- 左右快捷栏独立循环滑动。左侧向左滑从标点进入数字。英文点 ⇪ 锁定大写。符号和表情每次横滑翻一页，表情也可直接点分类。
- Custom dictionary 支持 UTF-8 纯文本，每行写小写全拼、空格和词语，例如 `feizi 飞字`。支持手动编辑、追加 TXT。保存后重新进入输入框。限 5000 行，单个文件限 1 MiB。

## 飞字

定制固件优先使用驱动分区。上划选对应位置候选，长滑编辑依赖定制固件。普通模式可触摸候选词，无需 Shizuku。

Shizuku 选项默认关闭。仅适合具备 touch_kbd、坐标范围 3232 × 906 的 P26 触控模式。Shizuku 的授权范围很广，只应向可信版本授权。仅为五区实验时，可在 Gestures 页面点 Authorize Shizuku，再点 Test five zones。测试最多 45 秒或 5 次。测试中暂时接管键盘触控板，离开页面即释放。圆点表示动作不符合条件。定制固件的测试页对压缩坐标作近似处理，不能代替普通固件实际选词验证。

只有授权并另行打开 Try Shizuku gestures 后，才会在普通中文输入面板显示期间尝试独占键盘触控板。上划选词，横滑翻候选页，空闲时横滑移动光标。收起面板或切换英文会释放触控板。日常输入不再有 90 秒上限。DPAD 模式没有五区坐标，不能飞字。出现异常请关掉此选项，或在 Shizuku 里撤回授权。未支持的驱动可能只能点选。无需改系统分区。

## 来源与联系

- Fcitx5 for Android 0.1.3，https://github.com/fcitx5-android/fcitx5-android/tree/0.1.3
- 雾凇拼音词表，https://github.com/iDvel/rime-ice
- Shizuku API 13.1.5，https://github.com/RikkaApps/Shizuku-API
- 修改版作者 GitHub @nightsnack，邮箱 nightsnackc@gmail.com，微信 lllarrytsai。反馈时请勿附带个人聊天记录、密码或私人词库。
