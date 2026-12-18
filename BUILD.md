# 从源码构建 · Build from source

[简体中文](#中文) · [English](#english)

## 中文

从仓库根目录运行下面的命令。P26 的 Java 界面、输入逻辑和手势服务在 `src/`，触控事件处理在 `native/touch.c`。根目录的脚本构建 P26 修改版。`fcitx5-android-0.1.3/` 是上游源码快照，直接在这里运行 Gradle 得到的是上游工程。

准备 JDK 17 或更新版本、Android SDK Platform 36、Build Tools 36.0.0、Bash、Python 3、OpenSSL、curl、unzip 和 shasum。将 ANDROID_HOME 指向 Android SDK。脚本检查上游 APK、Shizuku AAR 和词库输入文件的 SHA-256。默认构建使用上游 APK 中的 arm64 原生引擎和数据、本仓库的触控库和预生成词库。

首次构建会在本地创建签名密钥。请妥善保管 private.p12 和 .pass，切勿提交。自行签名的包无法直接覆盖作者签名的版本。建议用单独的测试设备验证，卸载前备份个人词库。

## English

Build from the repository root. The P26 input method, settings and gesture service live in `src/`. The touch decoder lives in `native/touch.c`. The nested Gradle project is an upstream source snapshot. Use the top-level script for the P26 APK.

Install JDK 17+, Android SDK Platform 36, Build Tools 36.0.0, Bash, Python 3, OpenSSL, curl, unzip and shasum. Set ANDROID_HOME to your Android SDK. The script checks the hashes of the upstream APK, Shizuku AARs and dictionary inputs. It uses the upstream arm64 engine and data, the included P26 touch library and the generated dictionary.

A clean build creates a local signing key. Keep private.p12 and .pass private. An APK signed with your own key cannot update the maintainer's build in place. Use a test device and back up personal phrases before uninstalling.

## 构建与测试 · Build and test

```sh
git clone --branch v0.16-beta-source https://github.com/nightsnack/Fcitx5ForZinwaP26.git
cd Fcitx5ForZinwaP26
curl -fL --retry 3 "$(cat url)" -o upstream.apk
bash build.sh
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify P26-Flying.apk
```

输出文件为 `P26-Flying.apk`。若使用单独安装的工具，可用 `APKSIGNER_JAR` 和 `D8_JAR` 指定路径。默认使用 Build Tools 的 lib 目录。

The output is `P26-Flying.apk`. For a custom SDK layout, set `APKSIGNER_JAR` and `D8_JAR` to the corresponding JAR paths. The default is the Build Tools lib directory.

```sh
cc -O2 native/test.c -o /tmp/p26-touch-test
/tmp/p26-touch-test
```

在已安装同签名测试版的 P26 上，`bash test.sh` 会安装测试 APK 并运行 Android 仪器测试。请先选择正确的 ADB 设备。

With a matching self-signed build on a test P26, select the device in ADB and run `bash test.sh` to install and run the Android instrumentation tests.

## 可选重建 · Optional rebuilds

### P26 触控库 · Touch library

使用 Android NDK 的 arm64 编译器，在 APK 构建前执行。Use the Android NDK compiler before building the APK. Replace the host tag for your platform.

```sh
export HOST_TAG=linux-x86_64
export CC="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/$HOST_TAG/bin/aarch64-linux-android30-clang"
bash native/build.sh native/libp26touch.so
```

### 补充词库 · Supplemental dictionary

以下步骤使用已安装 P26 修改版的 arm64 测试机运行 libime 转换器。只读 APK 附带的基础词库，不需要用户学习数据。转换结果另存，便于先与发布版比较。

The conversion uses libime on an arm64 test phone running the P26 APK. It reads the base dictionary in the APK, without personal learning data. Keep the rebuilt output separate to compare it with the release.

```sh
bash lex/prepare.sh
(cd lex && python3 make.py)
d=$(cat lex/workdir)
adb push lex/p26.txt "$d/p26.txt"
bash lex/convert.sh p26.txt p26.dict encode
adb pull "$d/p26.dict" lex/rebuilt.dict
cmp lex/p26.dict lex/rebuilt.dict
```

### 上游原生引擎 · Upstream native engine

快照不含上游 Git 子模块。要重建上游引擎，请使用下列完整检出及其 [构建指南](https://github.com/fcitx5-android/fcitx5-android/tree/048f581c652367567b8ee5c28c5163b805288895)。使用自行构建的上游 APK 或修改词库后，应审核变化并更新本地 `release/inputs.sha256` 中的对应条目。

The snapshot excludes Git submodule contents. For the engine, use the full checkout below and its [build guide](https://github.com/fcitx5-android/fcitx5-android/tree/048f581c652367567b8ee5c28c5163b805288895). If substituting your own upstream APK or edited dictionary, review the changes and update the relevant entries in your local `release/inputs.sha256`.

```sh
git clone https://github.com/fcitx5-android/fcitx5-android.git upstream-engine
git -C upstream-engine checkout 048f581c652367567b8ee5c28c5163b805288895
git -C upstream-engine submodule update --init --recursive
```
