# 来源与许可 · Sources and licenses

- P26 版更改了输入界面、实体键处理、候选布局、词库导入、设置和可选的 Shizuku 飞字服务。The P26 edition changes the input UI, physical key handling, candidate layout, phrase import, settings and optional Shizuku gestures. See the [LGPL text](LICENSE) and individual source headers.
- [Fcitx5 for Android 0.1.3](https://github.com/fcitx5-android/fcitx5-android/tree/048f581c652367567b8ee5c28c5163b805288895) · [源码快照 / source snapshot](fcitx5-android-0.1.3) · [上游许可证 / license](fcitx5-android-0.1.3/LICENSE). The default build reuses arm64 libraries and assets/usr from the [upstream APK](url). See [BUILD.md](BUILD.md) for the full checkout with submodules.
- [雾凇拼音 / Rime Ice](https://github.com/iDvel/rime-ice) · [GPLv3](lex/LICENSE). The supplemental dictionary combines the included cn_dicts/base.dict.yaml and ext.dict.yaml snapshots, stored as [base.yaml](lex/base.yaml) and [ext.yaml](lex/ext.yaml), with [additional terms](lex/extra.txt). [make.py](lex/make.py) filters and weights entries before conversion with libime.
- [Shizuku API 13.1.5](https://github.com/RikkaApps/Shizuku-API) · [MIT](deps/LICENSE). The [AARs](deps) provide the API, provider, shared and AIDL components.
- 各第三方组件保留其原有版权和许可。Third-party components retain their respective copyrights and licenses.
