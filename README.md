# 声间 Android

原生 Kotlin + Jetpack Compose + Material 3 打造的本地语音英语口语陪练应用（仅支持 Android 10 / API 29+、`arm64-v8a`）。

> 本仓库与 APK **不内置**任何 ASR、TTS、声库或大型模型权重，也不包含 Live2D、WebView、WASM、NSGo、Go 或任何静默云端回退。

## 核心架构

- `ui/` — Warm Acoustic Studio 主题、对话页（真实电平波形）、回看页、设置页、模型中心页
- `domain/` — 会话状态机、单调 `GenerationGate`、`BargeInDetector`（自适应噪声底 + 回声比例 + 帧稳定 + ZCR + 短词确认）、否定保护控制词分类器、协议剥离器、动态语言分段器
- `audio/` — 原生 `AudioRecord` (`VOICE_COMMUNICATION` + 平台 AEC/NS/AGC + 16kHz 重采样 + 800ms 环形预录) 与 `AudioTrack`（AudioFocus、路由监听、实验性变速、回声参考缓冲）
- `asr/` — `sherpa-onnx` 原生 AAR 适配器（单句柄互斥锁，未放入 AAR 时诚实报告不可用）
- `tts/` — `NeuTTS Mini 1` (`neutts.h`) JNI 契约适配器（读取 runtime 样本率，绝不静默回退到系统 `TextToSpeech`）
- `llm/` — OkHttp 流式 OpenAI 兼容客户端（跨 chunk UTF-8 SSE 解析、剥离思考字段、非流式 JSON 回退、真正取消 HTTP Call）
- `models/` — `model_catalog.json` 元数据清单、路径穿越校验、SHA-256 工具、独立 `HuggingFaceAdapter` / `ModelScopeAdapter` 与健康探测
- `download/` — WorkManager 前台下载（HTTPS、Range 断点续传、空间/计费网检查、SHA-256 校验、原子目录切换、SAF 本地文件夹导入）
- `data/` — Android Keystore `AES/GCM/NoPadding` 加密凭据（默认仅内存）、DataStore 设置、Room 纯文字历史（默认关闭，按 Base URL + 模型隔离）

## 本地启动与构建

```sh
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Debug APK 默认输出路径：`app/build/outputs/apk/debug/app-debug.apk`。  
Release 构建需要提供签名环境变量（`KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`）。

## 接入官方原生语音库（不内置权重）

当前云端构建容器未预装 NDK/CMake，也未预置官方 `.aar` / `.so`，因此应用会如实显示「原生语音运行时未就绪」，绝不伪造推理：

1. **sherpa-onnx (ASR)**：将官方 `arm64-v8a` `sherpa-onnx.aar` 放入 `app/libs/` 后重新构建。
2. **NeuTTS Mini 1 (TTS)**：在本地安装 Android NDK/CMake 后编译官方 `neutts.h` C++/ggml 封装库 `libneutts_jni.so`（启用 16 KB page-size 对齐 `-Wl,-z,max-page-size=16384`），放入 `app/src/main/jniLibs/arm64-v8a/`。

## 模型中心与下载来源

- 类别：ASR、TTS、音色/语音包。
- 来源：自动、HuggingFace、ModelScope（独立适配器、独立 revision 与哈希字段；某平台没有该模型时明确提示「此来源没有该模型」）。
- **重要说明**：`app/src/main/assets/model_catalog.json` 中的未锁定条目均如实标记为 `pending_hash` / `revisionPinned: false`。正式发布前须在联网环境核对官方 `SHA256SUMS` 与固定 commit SHA 后填入清单。
- Gated 模型（如 `neuphonic/neutts-mini-1`）需在 HuggingFace 同意条款，并在模型中心填写独立的 **Hub Access Token**（与 LLM API Key 隔离存储，绝不跨平台发送）。
- 也可以通过 Android SAF「本地导入」选择已下载的模型文件夹（无需宽泛存储权限）。

## OpenAI 兼容接口与局域网 Ollama

- 公网接口强制 `https://`；支持填写 `https://.../v1` 或完整 `/chat/completions` / `/models` 地址。
- 连接 Mac 上的 Ollama 时，手机上的 `127.0.0.1` 指向手机自身，请填写 Mac 的局域网 IP（例如 `http://192.168.1.20:11434/v1`），并在设置中显式开启「允许局域网 HTTP」。
- API Key 默认仅驻留内存；仅在勾选「使用 Keystore 加密保存」时持久化，并提供「清除 Key」按钮。

## 权限、隐私与离线边界

- `RECORD_AUDIO`：仅在用户点击「开始连续对话」时按需请求；退后台或停止会话立即释放麦克风。
- `INTERNET` / `ACCESS_NETWORK_STATE` / `MODIFY_AUDIO_SETTINGS` / `FOREGROUND_SERVICE_DATA_SYNC`：仅用于模型下载探测、OpenAI 兼容接口通信与音频路由。
- **离线边界**：下载模型并链接原生库后，ASR 与 TTS 均在设备本地运行，音频不离开手机；对话文字会发送至用户配置的 OpenAI 兼容接口，断网时 LLM 会明确报错。
- **历史记录**：默认关闭（仅内存）；开启后仅保存文字终稿与元数据，不存音频、PCM、API Key 或思考过程。

## 模型与组件许可

- `sherpa-onnx` streaming Zipformer small zh-en: **Apache-2.0**（仅支持中文与英文）。
- `NeuTTS Mini 1`: **NeuTTS Open License 1.1**（研究与年营收低于 100 万美元的有限商用免费，超门槛需商业授权）；voice encoder 为 **Apache-2.0**；Open JTalk 日语词典为 **BSD-3-Clause**。
- `SenseVoice Small`: 请在导入/分发前核对上游 FunAudioLLM 许可条款。
