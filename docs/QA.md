# QA 与验证记录（声间 Android）

## 构建环境

- 构建主机：AI Studio Linux 容器（OpenJDK 21.0.13.1）
- Android SDK：`/opt/android/sdk`（`compileSdk = 37`, `targetSdk = 37`, `minSdk = 29`, `abiFilters = arm64-v8a`）
- NDK / CMake：容器未预装
- 真机 / ADB / Android 模拟器：本环境无真机与 ADB，所有真机项目均诚实标记为「未验证」

## 自动化测试范围（本地 JVM + Robolectric SDK 36）

- `OpenAiClientTest`：Base URL 规范化、query 保留、公网 HTTP 阻断、URL 中禁止 API Key、局域网 HTTP 显式开关与 `127.0.0.1` 警告、跨 chunk 单字节拆分 UTF-8 SSE 解析、`reasoning_content` / `reasoning` 忽略、非流式 JSON 回退、401 Key 脱敏、`/models` 解析、协程取消中止请求。
- `ModelCenterAndSecurityTest`：路径穿越拦截、SHA-256 计算、浮动分支 `main` 拒绝、HuggingFace/ModelScope 独立 URL 构造、缺失镜像明确报错、自动模式按健康度择源、动态语言解析在未实测时不硬编码中英文。
- `CoachDomainAndAudioTest`：否定保护控制词（“不要停，继续说”）、风格指令（“用英文说/慢一点/别说中文”）、停止/不回复/静音/恢复、`<think>` 与控制协议剥离、儿童/模糊语音澄清、有序切句与语言约束、`GenerationGate` 丢弃旧回调、`BargeInDetector` 过滤敲击/咳嗽/回声并在持续语音下触发、800ms `PreRollRingBuffer` 与 48k→16k `PcmResampler`、配置隔离键。
- `ExampleRobolectricTest`：应用名、清单资源解析、Room 内存库历史开关与配置隔离。

## 真实命令结果

- `./gradlew :app:testDebugUnitTest --no-daemon`：**通过**（26 项全部通过；首轮运行发现 `BargeInDetector` 在高噪咳嗽/外放回声时误抬升自适应噪声底，已修复后重跑全绿）。
- `./gradlew :app:lintDebug --no-daemon`：**通过**（HTML 报告已生成至 `app/build/reports/lint-results-debug.html`）。
- `./gradlew :app:assembleDebug --no-daemon`：**通过**。
- Debug APK 路径：`app/build/outputs/apk/debug/app-debug.apk`（**67 MB**，不含任何 ASR/TTS 模型权重）。

## 参考仓库模型下载与完整性实测（2026-12-30）

从 `HycJack/shengjian-live2d` 固定提交 `7164064fd8a872b7b0d0810ddde8280f10df4a57` 的 `manifest.json` 实际下载全部 **19 个文件（139,140,111 字节 / 139.14 MB）** 至临时目录 `/tmp/sj_models_test/`（**未写入仓库或 APK**），逐文件校验结果如下：

- **校验通过率**：19 / 19 字节数与 SHA-256 完全一致（`FAILURES=0`）。
- **Zipformer Small 中英双语 ASR（Apache-2.0，合计 60,142,871 B）**：
  - `bilingual-encoder.onnx`（42,980,793 B）ONNX protobuf 头有效，`sha256=db6f51551762...`
  - `bilingual-decoder.onnx`（13,877,276 B）ONNX protobuf 头有效，`sha256=89be509a8317...`
  - `bilingual-joiner.onnx`（3,228,485 B）ONNX protobuf 头有效，`sha256=bdda356d6f9b...`
  - `bilingual-tokens.txt`（56,317 B）：共 **6,257 行**（含 **5,755 个中文行**、**497 个拉丁字母子词行**），确为中英双语词表。
- **NeuTTS Mini 1（NeuTTS Open License v1.1，分片合并后 GGUF v3）**：
  - `backbone-03385d49-00..06.bin` → 合并 `neutts-backbone.gguf`（54,083,840 B，`sha256=03385d49ed39ff33cb560cb996b4d687c2bd504d9f9cc4bc1e829ee6deb7c119`）：有效 `GGUF` v3，130 tensors，53 KV，`general.architecture=minitts`。
  - `decoder-3d08dd4d-00..02.bin` → 合并 `neutts-decoder.gguf`（24,452,704 B，`sha256=3d08dd4dc9ba827b15aa14dc6e3f84bf5fee78d72f4e70ceb204090025bdc72d`）：有效 `GGUF` v3，145 tensors，15 KV，`general.architecture=minidec`。
- **5 个基础音色包（`MTV1` 魔数全部有效）**：`mei.mtv`（92,596 B）、`wei.mtv`（88,508 B）、`hao.mtv`（98,748 B）、`amelia.mtv`（88,376 B）、`oscar.mtv`（92,468 B）。
- **HuggingFace / ModelScope 线上接口实测**：
  - `csukuangfj/sherpa-onnx-streaming-zipformer-bilingual-zh-en-2023-02-20`（HF）：**HTTP 200**，固定 commit `98590b7ed6443e77b714204da2757d75e1a642f4`，4 个 int8 文件 `Content-Length` 与 `ASR_BILINGUAL.md` 完全一致。
  - `csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17`（HF）：**HTTP 200**（待锁定 commit 与哈希）。
  - `neuphonic/neutts-mini-1`（HF）：**HTTP 200**，`gated=auto`，固定 commit `63e0677cc343cc022d7ed74c61530c768868de39`（需独立 HF Access Token）。
  - `csukuangfj/sherpa-onnx-streaming-zipformer-small-bilingual-zh-en-2023-02-16`（HF）：**HTTP 401**（不公开）。
  - 两个旧占位 ModelScope 路径（`k2-fsa/sherpa-onnx-streaming-zipformer-bilingual-zh-en-2023-02-20`、`xiaowangge/sherpa-onnx-sense-voice-small`）：**HTTP 404**，已从 `model_catalog.json` 如实移除。
- **本环境限制**：容器未安装 `onnx`、`onnxruntime`、`sherpa_onnx`、`numpy`、NDK/CMake、`sherpa-onnx.aar`、`libneutts_jni.so` 与 Android 模拟器/ADB，因此已完成真实文件下载、SHA-256、GGUF v3/ONNX/MTV1 结构校验，但**尚未执行端侧真实音频前向推理**。测试完成后临时模型已从 `/tmp/sj_models_test/` 清理。

## 未验证项与已知缺口（无真机 / 无官方 AAR 与 JNI .so）

1. 未在容器中链接 `sherpa-onnx.aar` 与自编译 `libneutts_jni.so`，因此真实端侧 ASR/TTS 音频推理尚未实测。
2. `sherpa-sense-voice-small-multilingual` 与 `neutts-mini-1` 的受限权重文件 SHA-256 仍待锁定（`neuphonic/neutts-mini-1` 需用户自己的 HF Token 拉取 `SHA256SUMS`）。
3. 真机实测指标均未采集：冷/热加载耗时、ASR 首字/终稿延迟、TTS 首音延迟、播放打断延迟、安静/外放/耳机误打断率、PSS/CPU 峰值、真实 AEC/NS/AGC 效果。
4. 中文/英文/中英混合/多语种 WAV 实测 WER/CER 与 `NeuTTS` 9 语种实测发音质量尚未执行。
5. 局域网 Mac Ollama 联调、真实 HuggingFace/ModelScope 断流续传与平台阻断切换需在真机联网环境验证。
6. `Release` 构建依赖外部签名密钥环境变量（`KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD`），本环境仅验证 Debug 构建。
