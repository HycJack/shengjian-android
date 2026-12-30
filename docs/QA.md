# QA 与验证记录（声间 Android）

## 构建环境

- 构建主机：AI Studio Linux 容器（OpenJDK 21.0.13.1）
- Android SDK：`/opt/android/sdk`（`compileSdk = 37`, `targetSdk = 37`, `minSdk = 29`, `abiFilters = arm64-v8a`）
- NDK / CMake：容器未预装
- 真机 / ADB / Android 模拟器：本环境无真机与 ADB，所有真机项目均诚实标记为「未验证」

## 自动化测试范围（本地 JVM + Robolectric SDK 36）

- `AsrTtsAndPipelineTest`（14 项）：`AsrModelFileResolver`（兼容 `bilingual-*.onnx` + `bilingual-tokens.txt` 与上游 `encoder-*.onnx` + `tokens.txt`、拒绝残缺目录）、`SherpaOnnxAsrEngine` 无 `.so` 诚实返回 `Unavailable`、`TtsModelFileResolver`（纯 `.gguf` 无 `config.json`、完整目录、`.mtv` 音色与路径穿越拦截）、`NeuTtsEngine` 无 `libneutts_jni.so` 诚实返回 `Unavailable`、`PcmResampler` 48k→16k 抗混叠滤波抑制 12kHz 镜像、`StreamingEndpointDetector`（静默/短敲击/尾静音 920ms/28s 封顶）、`PreRollRingBuffer.snapshotAndClear()`、`shortArrayToFloatArrayInto()`，以及 `AsrStreamCoordinator` 单消费者串行流水线（`start`+`preRoll` 严格先于后续帧、静音尾帧自动 `finishStream`→`onFinal`、原生 `isEndpoint()` 仅在有语音时触发、取消丢弃旧回调、启动失败上报错误）。
- `OpenAiClientTest`（9 项）：Base URL 规范化、query 保留、公网 HTTP 阻断、URL 中禁止 API Key、局域网 HTTP 显式开关与 `127.0.0.1` 警告、跨 chunk 单字节拆分 UTF-8 SSE 解析、`reasoning_content` / `reasoning` 忽略、非流式 JSON 回退、401 Key 脱敏、`/models` 解析、协程取消中止请求。
- `CoachDomainAndAudioTest`（8 项）：否定保护控制词（“不要停，继续说”）、风格指令（“用英文说/慢一点/别说中文”）、停止/不回复/静音/恢复、`<think>` 与控制协议剥离、儿童/模糊语音澄清、有序切句与语言约束、`GenerationGate` 丢弃旧回调、`BargeInDetector` 过滤敲击/咳嗽/回声并在持续语音下触发、800ms `PreRollRingBuffer` 与 48k→16k `PcmResampler`、配置隔离键。
- `ModelCenterAndSecurityTest`（6 项）：路径穿越拦截、SHA-256 计算、浮动分支 `main` 拒绝、HuggingFace/ModelScope 独立 URL 构造、缺失镜像明确报错、自动模式按健康度择源、动态语言解析在未实测时不硬编码中英文。
- `ExampleRobolectricTest`（2 项）与 `ExampleUnitTest`（1 项）：应用名、清单资源解析、`model_catalog.json` 全量校验、Room 内存库历史开关与配置隔离。

## 代码审查修复记录（2026-12-30）

1. **流式 ASR 闭环与单消费者管道**：新增 `AsrStreamCoordinator`（有界 `Channel` 容量 128），消除 50 次/秒主线程协程调度，串联 `feed → StreamingEndpointDetector / isEndpoint() → finishStream() → sendUserMessage(fromVoice=true) → reArmListeningStream()`。
2. **插话预录竞态修复**：`PreRollRingBuffer.snapshotAndClear()` + 先 `cancelStream(oldGen)`、再入队 `startStream(newGen, preRoll)`，最后切换 `LISTENING`。
3. **ASR 模型解析与反射缓存**：新增 `AsrModelFileResolver` 同时兼容 `bilingual-*.onnx` 与上游 `encoder-*.onnx`；缓存 `SherpaReflectionHandles`、复用 `floatScratch` 并启用可选 `setEnableEndpoint(true)` / `isEndpoint()`。
4. **NeuTTS 音色加载与非阻塞打断**：新增 `TtsModelFileResolver` 支持纯 `.gguf` 目录与 `.mtv` 安全路径解析；在 `loadModel()` 与 `selectVoice()` 实际调用 `nativeLoadVoice`；将阻塞合成与 40ms 分片推送移出 `handleMutex`，确保 `cancel()` 不被阻塞。
5. **音频播放非阻塞写入**：`AudioPlaybackController` 将 `WRITE_BLOCKING` 改为 `WRITE_NON_BLOCKING` 轮询检查 `activeGeneration`，避免 `stopAndFlush()` 卡在满缓冲区后。
6. **48k→16k 抗混叠降采样**：`PcmResampler.resample` 在降采样时加入三角窗低通抗混叠滤波，显著压制 12kHz 折叠噪声。
7. **高频音频电平解耦**：`micLevel` / `playbackLevel` 移出 `MainUiState` 的 `combine`，由 `LiveAcousticSilkOrb` 单独订阅，避免每帧触发 `StatFs`/网络/Keystore 读取与整页重组；`storageAndNetInfo` 改为按需刷新。
8. **模型加载取消保护**：`MainViewModel.startVoiceConversation()` 在 `loadModel()` 返回后检查 `if (!isActive) return@launch`。
9. **跨配置只读历史隔离**：发送消息前若处于 `_isReadOnlySession`，自动隔离到新会话 ID，避免污染当前 LLM 上下文。
10. **下载 416 与导入原子回滚**：`ModelDownloadManager` 在 HTTP `416` 时校验 `partialFile.length() == entry.sizeBytes`；`importLocalFolder` 在覆盖前备份 `.bak` 并在重命名失败时回滚。另补齐 `AudioCaptureController.onError` 主线程切回与 `currentTtsJob` `Dispatchers.IO` 调度。

## 真实命令结果

- `compile_applet`：**通过**（`Build succeeded`）。
- `./gradlew :app:testDebugUnitTest --no-daemon --console=plain`：**通过（40 / 40 全部通过，0 失败，0 错误，0 跳过）**。
  - `AsrTtsAndPipelineTest`: 14 passed
  - `OpenAiClientTest`: 9 passed
  - `CoachDomainAndAudioTest`: 8 passed
  - `ModelCenterAndSecurityTest`: 6 passed
  - `ExampleRobolectricTest`: 2 passed
  - `ExampleUnitTest`: 1 passed
- 上轮已通过：`./gradlew :app:lintDebug --no-daemon` 与 `./gradlew :app:assembleDebug --no-daemon`（Debug APK 约 67 MB，不含任何模型权重）。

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
