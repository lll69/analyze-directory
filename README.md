# analyze-directory 文件夹分析

文件夹分析 App，支持桌面版 (Java 8+)、Android 版 (Android 4.1+)、Linux 单文件版 (仅生成 JSON)

## 桌面版

桌面版支持 Java 8 及以上版本运行，支持 Windows/Linux  
从 [Releases](https://github.com/lll69/analyze-directory/releases) 页面下载 analyze-directory.jar 文件，通过 Java 运行即可打开桌面版

## Android 版

Android 版支持 Android 4.1 (Jelly Bean, API 16) 及以上版本，支持 armeabi-v7a / arm64-v8a / x86 架构设备  
从 [Releases](https://github.com/lll69/analyze-directory/releases) 页面下载 app-release.apk 文件，安装即可

Android 版自带单 ELF 文件版，可在 Android App 主页点击 `复制分析命令` 后使用 adb 或 root 执行命令进行分析，用法见下方 Linux 版

## Linux 单文件版

Linux 版为单个 ELF 文件，在要分析的机器上生成 JSON 后可在桌面版 / Android 版查看分析结果  
预编译的 x86_64 版本可以从 [Releases](https://github.com/lll69/analyze-directory/releases) 页面下载 analyze_x64 文件，其他架构需要手动运行 `compileLinuxBinary.sh` 进行编译（默认使用 g++ 编译）

用法：

```text
Usage: analyze <directory> <save JSON full path>
Usage: <save JSON full path> can be - to indicate stdout
```
