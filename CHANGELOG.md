# 更新记录 · Changelog

## [0.22 Beta](https://github.com/nightsnack/Fcitx5ForZinwaP26/releases/tag/v0.22-beta)

### 这次修了什么

- **打字时光标不再因误上滑跳到开头。** 以前没有候选词时，键盘触控板会把上滑传给输入框，部分单行输入框会把光标移到第一个字之前。现在小企鹅会拦下这类上滑。五区飞字、横滑翻页、左右移动光标和外接键盘方向键仍可用。
- **Chrome 地址栏可以直接打中文搜索。** 在普通标签页输入拼音即可选词。密码框、邮箱框和要求禁用个性化学习的输入框继续使用直接输入。

**升级**　P26 用户可从 0.20 Beta 直接覆盖安装，无需先卸载。适用于 Android 11 及以上的 arm64-v8a 设备。在定制 LineageOS 的 P26 上模拟上滑，修复前光标从第 8 位跳到第 0 位，修复后保持在第 8 位。其他固件尚未验证。

### What changed

- **Fixed cursor jumps while typing.** An accidental upward swipe on the P26 touchpad could move the cursor to the start of a single-line field when no candidates were available. The IME now consumes that gesture. Five-zone selection, horizontal paging, left/right cursor movement and external arrow keys still work.
- **Chinese search in Chrome.** Type Pinyin directly in the address bar of a regular tab. Password fields, email fields and editors that disable personalized learning keep direct input.

**Upgrade**　Install over 0.20 Beta without uninstalling. Requires Android 11 or later and arm64-v8a. In a simulated swipe test on a P26 running custom LineageOS, the cursor stayed at position 8 instead of jumping to 0. Other firmware remains untested.

**APK SHA-256** `f7a1c004f971cfbf01f6fa68ddf85bae06cdc946e027fdf0fd42dcd1dd54ef7c`

## [0.20 Beta](https://github.com/nightsnack/Fcitx5ForZinwaP26/releases/tag/v0.20-beta)

从 0.16 Beta 升级，可以直接覆盖安装。两版签名一致，无需先卸载。

- **双区快捷栏**　左右各显示四个键，独立循环滑动。左边从标点向左滑到 0123，继续滑到 4567、89，再回到标点。右边切换语言、数字、符号和表情。
- **英文大写锁定**　点 EN 左侧的 ⇪，亮蓝色时可以连续输入大写字母。再点一次、切回中文或换输入框即可解除。英文下向左滑动右半栏可以找到表情。
- **符号整页翻动**　中文先显示中文标点，英文先显示西文标点。横滑一次切换一整页，点右侧向下箭头收起面板。空格和删除交给实体键盘。
- **Emoji 分类**　笑脸、情绪、手势、自然、美食、出行、常用，共 189 个。点分类直达，也可以在表情区横滑，每次翻一页，首尾相接。

在 P26 定制 LineageOS 上验证了快捷栏、分类切换、整页翻动和飞字分区逻辑。原厂 Android 14 尚未验证。

### Changes since 0.16 Beta

Install over 0.16 Beta without uninstalling. Both APKs use the same signing certificate.

- **Two independent shortcut strips.** Each shows four keys. Swipe left through punctuation and digits on the left, or scroll through language and panel controls on the right.
- **Caps Lock.** Tap ⇪ beside EN to lock uppercase letters. Tap again, switch to Chinese or change text fields to unlock. Swipe left on the English tool strip to reveal emoji.
- **Symbol pages.** The current language determines which punctuation appears first. Swipe one page at a time. Tap the down arrow to collapse the panel. Use the physical space and delete keys.
- **Emoji categories.** Tap a tab or swipe one full page at a time through 189 emoji in seven categories. The last page wraps to the first.

Tested on a P26 running custom LineageOS. Stock Android 14 remains unverified.
