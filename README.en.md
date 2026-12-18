# Fcitx5 for P26

[简体中文](README.md) · **English**　|　[Download 0.16 Beta](https://github.com/nightsnack/Fcitx5ForZinwaP26/releases/tag/v0.16-beta) · [Watch the demo (MP4)](docs/flying-demo.mp4) · [Report an issue](https://github.com/nightsnack/Fcitx5ForZinwaP26/issues)

A Chinese Pinyin keyboard for the three-row physical keyboard on the ZINWA P26. Type Pinyin, then swipe up beneath a candidate to insert it. A single shortcut row leaves room for your text. Open the number, symbol or emoji panel when you need it.

An unofficial adaptation of [Fcitx5 for Android 0.1.3](https://github.com/fcitx5-android/fcitx5-android/tree/0.1.3), maintained by [@nightsnack](https://github.com/nightsnack).

| Swipe up in zone 3 for 你 | Pick 好 separately | Write a longer message |
|:---:|:---:|:---:|
| ![Swipe up over T and Y](docs/images/swipe.png) | ![Choose a character for hao](docs/images/partial.png) | ![Multiline message and a longer candidate](docs/images/long2.png) |

## Try flying keys

1. Install the [APK](https://github.com/nightsnack/Fcitx5ForZinwaP26/releases/download/v0.16-beta/Fcitx5-for-P26-0.16-beta.apk). Open **Fcitx5 for P26**, tap **Enable keyboard**, then **Select keyboard**. Keep a backup keyboard enabled.
2. Open **Practice flying keys**, tap the text field and type `nihao` on the physical keyboard. Space accepts the first suggestion. You can also choose one character at a time.
3. In the example above, 你 is in zone 3. Swipe up over T and Y on the simulated keyboard. Now 好 appears in zone 1. Swipe up over Q and W to finish. The order can change as the keyboard learns.

Basic typing and on-screen practice work without Shizuku. The [12-second P26 screen recording](docs/flying-demo.mp4) uses simulated swipes to type “你好，北京！” (Hello, Beijing!). For physical swipes in other apps, see below.

## Physical swipes (experimental)

Tested on a **ZINWA P26 running a custom LineageOS build with the official LineageOS keyboard driver and Shizuku**. Stock Android 14, an unmodified LineageOS build and other devices remain untested. The APK requires Android 11 or later and arm64-v8a.

1. In **Touch keyboard**, choose **Touch Input Mode**. DPAD Mode reports direction alone, so the keyboard cannot determine the starting zone.
2. Start [Shizuku](https://github.com/RikkaApps/Shizuku). In **Gestures & flying keys**, tap **Authorize Shizuku** and enable **Try Shizuku gestures**. Use **Test five zones** to check whether five upward swipes from left to right register as 1 through 5.
3. Return to a Chinese text field. Swipe up from the bottom row in the zone under the word you want. A long candidate can span several zones. Any of them will select it.

| 01 | 02 | 03 | 04 | 05 |
|:---:|:---:|:---:|:---:|:---:|
| Q W | E R | T Y | U I | O P |
| A S | D F | G H | J K | L ⌫ |
| Z X | C V | Space | B N | M ↵ |

Shizuku grants broad access. Only authorize a build you trust. The adapter checks for a device named `touch_kbd` with a 3232 × 906 coordinate range. It requests exclusive access to the keyboard touchpad while the Chinese input panel is visible and releases it when you hide the panel or switch to English. Native firmware gestures take priority. If swipes stop working after a reboot, check that Shizuku is running. You can always turn off the integration and tap candidates directly.

## Everyday typing

- **Candidates and predictions** — Pick unfamiliar names one character at a time. Each page fits up to five candidates, with wider slots for long phrases. After you commit a word, you can choose a follow-up suggestion.
- **Pages and cursor** — With Shizuku gestures enabled, swipe sideways to page through candidates. With no composition or candidates, swipe sideways to move the cursor. Reverse page swipes in **Gestures & flying keys**.
- **Shortcuts** — Swipe the lower-left strip to switch between punctuation and digits. Tap 中 / EN for the input language, the globe for another keyboard, or the down arrow to hide the panel.
- **Custom dictionary** — Edit phrases or append a UTF-8 TXT file in **Custom dictionary**. Use one entry per line, with full Pinyin, a space and the phrase, such as `feizi 飞字`. The limits are 5,000 lines and 1 MiB per file. Refocus the text field after saving.
- **Interface language** — Choose English, Simplified Chinese or the system default under **Language / 界面语言**.

| Predictions | Quick digits | Number panel |
|:---:|:---:|:---:|
| ![Predictions after 北京](docs/images/predict.png) | ![Shortcut row](docs/images/quick.png) | ![Numbers and operators](docs/images/digits.png) |
| Chinese symbols | English symbols | Emoji |
| ![Chinese punctuation](docs/images/symbols.png) | ![English punctuation](docs/images/western.png) | ![More emoji](docs/images/emoji3.png) |

[All 12 screenshots](docs/images) · [Emoji panel](docs/images/emoji.png) · [Settings in Chinese](docs/images/settings.png)

## Privacy and feedback

The APK does not request the INTERNET permission. The keyboard processes what you type. Learned data and custom phrases stay on the device. Keep a copy of your dictionary before uninstalling.

[Open an issue](https://github.com/nightsnack/Fcitx5ForZinwaP26/issues) with your device, OS version, keyboard mode, Shizuku status and steps to reproduce. Use the practice screen for examples and leave out private messages, passwords and personal dictionaries.

## Source and builds

[0.16 Beta source ZIP](https://github.com/nightsnack/Fcitx5ForZinwaP26/archive/refs/tags/v0.16-beta-source.zip) · [Build and test](BUILD.md) · [Credits and licenses](NOTICE.md)

Start with [FlyingIME.java](src/FlyingIME.java) for candidate selection, [SettingsPage.java](src/SettingsPage.java) for the practice screen, [touch.c](native/touch.c) for swipe recognition and [lex](lex) for the dictionary. The original release tag contains the guides and media. Use the **v0.16-beta-source** tag for the matching code.

## Credits

Thanks to the contributors to [Fcitx5 for Android](https://github.com/fcitx5-android/fcitx5-android), [Rime Ice](https://github.com/iDvel/rime-ice) and [Shizuku](https://github.com/RikkaApps/Shizuku).
