# 构建天青天气

天青天气不依赖 Gradle、Kotlin、AndroidX 或第三方库。它使用纯 Java 与 Android 框架 API，通过 Android SDK 命令行工具直接生成签名 APK。

## 需要什么

| 工具 | 用途 |
|---|---|
| JDK 17（`javac` 使用 `-source 8 -target 8`） | `javac`、`keytool`、`d8` 与 `apksigner` 的 Java 运行时 |
| Android SDK Build-Tools 34.0.0 | `aapt`、`d8`、`zipalign`、`apksigner` 与 `core-lambda-stubs.jar` |
| Android Platform 29 的 `android.jar` | 编译与目标 API 29 |
| `zip`、`bash` | 打包与构建脚本 |

仓库不包含 SDK、签名密钥、密码或构建产物。`build/`、`keystore/`、`.env`、`*.jks`、`*.apk` 都已被 Git 忽略。

## 1. 准备签名密钥

只需一次。**不要把密钥或密码提交到 Git。**

```bash
git clone https://github.com/Deliciousdiamond/tianqing-weather.git
cd tianqing-weather
cp .env.example .env
# 编辑 .env，把 KEYSTORE_PASS 改成自己的强密码
./scripts/generate-keystore.sh
```

脚本会在 `keystore/release.jks` 生成 PKCS12 密钥库（别名 `release`），并拒绝覆盖已有文件。也可以使用自己的密钥：

```bash
export KEYSTORE="/path/to/your.jks"
export KEY_ALIAS="your-alias"
export KEYSTORE_PASS="..."
```

密钥决定以后能否覆盖升级同一个应用，请妥善保管本地副本。

## 2. 构建

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-29/android.jar"
export PATH="$ANDROID_HOME/build-tools/34.0.0:$PATH"
export LAMBDA_STUBS="$ANDROID_HOME/build-tools/34.0.0/core-lambda-stubs.jar"
./build.sh
```

`build.sh` 会自动加载项目根目录的 `.env`（如果存在）。产物默认是：

```text
build/TianQingWeather-1.0.1.apk
build/TianQingWeather-1.0.1.apk.sha256
```

想同时复制到其他位置（例如手机下载目录）：

```bash
COPY_TO="/sdcard/Download/TianQingWeather-1.0.1.apk" ./build.sh
```

校验文件只记录 APK 的文件名；在 APK 所在目录运行 `sha256sum -c TianQingWeather-1.0.1.apk.sha256` 即可校验。

## 环境变量

| 变量 | 必填 | 说明 |
|---|---|---|
| `KEYSTORE_PASS` | 是 | 密钥库密码；建议放在 `.env` |
| `KEYSTORE` | 否 | 默认 `keystore/release.jks` |
| `KEY_ALIAS` | 否 | 默认 `release` |
| `KEY_PASS` | 否 | 默认与 `KEYSTORE_PASS` 相同 |
| `ANDROID_JAR` | 是 | Android Platform 29 的 `android.jar`；默认尝试 `${ANDROID_HOME:-$HOME/Android/Sdk}/platforms/android-29/android.jar` |
| `LAMBDA_STUBS` | 建议显式设置 | Build-Tools 目录中的 `core-lambda-stubs.jar`；未设置时按 PATH 中的 `d8` 自动定位 |
| `OUT` | 否 | 默认 `build/TianQingWeather-1.0.1.apk` |
| `COPY_TO` | 否 | 构建成功后复制的目标 APK 路径 |

## 3. 验证与安装

```bash
apksigner verify --verbose --print-certs build/TianQingWeather-1.0.1.apk
aapt dump badging build/TianQingWeather-1.0.1.apk | head -20
adb install -r build/TianQingWeather-1.0.1.apk
```

也可以把 APK 复制到手机存储，用文件管理器点开安装。应用要求 Android 8.0（API 26）或更高版本。

## 在 ARM64 主机上构建

官方 Build-Tools 中的 `aapt` 与 `zipalign` 是 x86_64 二进制。在 ARM64 Linux（包括 Android 手机上的 Linux 容器）中，需要先安装 `qemu-user-static` 与 x86_64 兼容库，再用包装脚本把这两个工具交给 `qemu-x86_64-static` 执行：

```bash
#!/bin/sh
export LD_LIBRARY_PATH="/usr/x86_64-linux-gnu/lib:${LD_LIBRARY_PATH:-}"
exec qemu-x86_64-static -L /usr/x86_64-linux-gnu /path/to/build-tools/aapt "$@"
```

`zipalign` 同理；`d8` 与 `apksigner` 是调用 JDK 的脚本，不需要模拟。把包装脚本所在目录放在 `PATH` 中 Build-Tools 目录之前即可。普通 x86_64 电脑不需要这一步。

## 常见报错

### `aapt: cannot execute: required file not found`

在 ARM64 主机上直接运行了 x86_64 的 `aapt`。按上一节配置 QEMU 包装脚本，或换到 x86_64 构建环境。

### `Unable to find method metafactory`

`android.jar` 不包含编译器生成 lambda 所需的 `LambdaMetafactory`。把 `core-lambda-stubs.jar` 加入 `-classpath`；`build.sh` 已通过 `LAMBDA_STUBS` 处理。

### `keytool` 报错 `password must be at least 6 characters`

`KEYSTORE_PASS` 至少 6 位；请同时确认 `.env` 中没有多余空格。

### `Signer #1 certificate DN` 与上次不同

使用了另一把密钥。Android 不允许签名不一致的 APK 覆盖安装，需要先卸载旧版本；发布用密钥不要提交到仓库。

### `INSTALL_FAILED_UPDATE_INCOMPATIBLE`

设备上已有同包名但不同签名的版本。卸载旧版后重新安装；如果旧版数据需要保留，请先自行备份应用私有数据（普通用户无法直接读取）。

### `zip: command not found`

安装 `zip`（Debian / Ubuntu：`sudo apt-get install zip`）。
