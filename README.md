# Somnia Orbit · 星穹助眠 (Android)

> 🌌 **100% 离线实时 DSP 音频合成 + 交互式宇宙声场 + 神圣几何呼吸引导 + 梦境解压工坊 + 守夜星座档案**  
> 基于 Jetpack Compose · Material 3 · Kotlin Coroutines · Room · DataStore 构建的沉浸式原生助眠应用。

---

## 📱 界面预览

| 星穹声轨宇宙 & 实时频谱 | 24 轨混音台 & 3D 空间声像 | 睡眠定时 & 渐弱护眼面板 |
| :---: | :---: | :---: |
| ![Soundscape Orbit](docs/screenshots/01_soundscape_orbit.png) | ![Mixer Board](docs/screenshots/10_mixer_board.png) | ![Sleep Timer](docs/screenshots/02_sleep_timer_sheet.png) |

| 神圣几何呼吸冥想 | 梦境工坊 · 烦恼星灯化尘 | 梦境工坊 · 星池涟漪五声琴 |
| :---: | :---: | :---: |
| ![Breathing Cosmos](docs/screenshots/03_breathe_cosmos.png) | ![Worry Lanterns](docs/screenshots/04_drift_lanterns.png) | ![Ripple Pond](docs/screenshots/05_drift_pond.png) |

| 梦境工坊 · 跃迁星羊数羊 | 睡眠星图 & 7 日节律曲线 | 睡前仪式 & 梦境日记 |
| :---: | :---: | :---: |
| ![Star Sheep](docs/screenshots/06_drift_sheep.png) | ![Sleep Sanctuary](docs/screenshots/07_sanctuary_atlas.png) | ![Dream Journal](docs/screenshots/08_sanctuary_journal.png) |

| 夜视护眼与离线偏好设置 |
| :---: |
| ![Settings](docs/screenshots/09_settings.png) |

---

## ✨ 核心功能亮点

### 1. 🎧 纯 Kotlin 实时 DSP 音频合成引擎 (`AmbientMixRenderer` & `AndroidAudioEngineController`)
- **零外部 MP3 依赖、秒级启动、无缝无限循环**：全部声景均通过 `44.1kHz Stereo PCM` 在独立实时音频线程中由算法生成（Paul Kellet 7阶粉红噪声、布朗运动低频滚雷、RBJ 二阶 Biquad 滤波器、向上滑音水滴振荡器 `WaterDropletVoice`、432Hz 三重泛音颂钵、200Hz/203Hz 3Hz Delta 双耳脑波、立体声乒乓回响延迟罐 `StereoEchoTank`）。
- **24 轨自由混音 & 10 套精选场景**：
  - **气象风雨**：`春夜细雨 / 倾盆暴雨 / 雨打车窗 / 远山雷鸣 / 松林夜风 / 极地雪风`
  - **流水汐声**：`深海潮汐 / 山涧溪流 / 幽谷瀑布 / 溶洞滴水`
  - **烟火生活**：`壁炉篝火 / 夏夜虫鸣 / 稻田蛙声 / 绿皮夜车 / 星舰引擎 / 老钟书房 / 猫咪呼噜`
  - **旋律脑波**：`星际粉噪 / 深海棕噪 / 颂钵禅音 / 深睡脑波 / 星空八音 / 天籁和弦 / 幽谷尺八`
  - 每轨均支持独立音量与 **3D 空间声像定位 (`L ← · → R`)**，支持一键分类平衡「灵感随机」混音与 Room 本地「专属星轨混音」保存。
- **音频响应式星轨宇宙 (`CosmicOrbitVisualizer`)**：中心月球核心随真实音频 RMS 能量呼吸脉动，32 条径向频谱线实时响应低/中/高频变化，激活音轨化作发光行星绕月巡航。
- **后台伴眠服务 & 渐弱定时 (`SleepAudioService` & `SleepTimerFadeCalculator`)**：基于 `mediaPlayback` 前台服务 + AudioFocus 焦点管理，熄屏不中断；睡眠倒计时支持 `30s / 60s / 180s` 幂指数柔缓淡出，并支持最后 2 分钟自动柔暗屏幕。

### 2. 🫁 神圣几何呼吸宇宙 (`BreatheScreen` & `BreathingStateCalculator`)
- 内置 **4-7-8 极速助眠**、**方盒稳心呼吸 (4-4-4-4)**、**谐振心流呼吸 (5-6)** 与 **长叹释压呼吸 (3-2-7)** 4 种节律。
- **Canvas 花朵星环动效**：吸气时 18 颗星尘向心汇聚、生命之花六瓣舒展，屏息时轻柔悬浮，呼气时散入宇宙。
- 支持 **阶段颂钵提示音** 与 **掌心震动律动**，闭眼握持手机即可同步呼吸节奏。

### 3. 🎮 梦境解压工坊 (`DriftLabScreen`)
- **🌠 烦恼星灯**：输入睡前杂念或点击快捷情绪标签，点燃暖光天灯缓缓升空并在银河深处爆裂散化为 56 颗漂浮星尘，伴随合成上行晶莹和弦。
- **🫧 星池涟漪琴**：轻触或滑动微光夜湖，激起多重生物荧光同心水波，可自由切换 **空灵水滴 / 星空竖琴 / 藏式颂钵** 三种音色，按触点水平位置实时奏响带空间回响的五声音阶旋律（内建无锁 12 声部并发合成池 `OneShotChimeBank`）。
- **🐑 跃迁星羊**：轻触夜空草地或开启 **自动催眠巡航（每 2.6 秒自动跃迁）**，软绵发光小羊跃过弯月霓虹栅栏，支持「随计数渐暗夜空」防刺眼模式。

### 4. 🌙 睡眠星图档案 & 夜视安全盾 (`SanctuaryScreen` & `NightAmberAndDimOverlay`)
- **8 大天文守护星座图鉴**：累计伴眠时长、呼吸轮次、放飞星灯、数羊计数与梦境日记条数自动解锁 `小熊座 / 天琴座 / 仙后座 / 猎户座 / 天鹅座 / 昴星团 / 双子座 / 天蝎座` 真实星点连线图鉴。
- **近 7 日睡眠节律曲线**：平滑三次贝塞尔曲线绘制每日睡眠时长与晨醒情绪色彩分布。
- **本地梦境日记 & 睡前仪式打卡**：基于 Room 数据库持久化记录梦境标题、睡前助眠声景、睡眠星级与情绪标签；支持全局 **琥珀防蓝光夜灯滤镜** 与 **OLED `#000000` 纯黑极夜模式**。

---

## 🏗️ 技术栈与项目结构

- **语言 / UI**：Kotlin `2.0.21` · Jetpack Compose (`2024.10.01`) · Material 3 · Edge-to-Edge
- **数据持久化**：Room `2.6.1` (`SleepLogDao`, `CustomPresetDao`) · Jetpack DataStore Preferences `1.1.1` · `kotlinx-serialization-json` `1.7.3`
- **音频与后台**：原生 `AudioTrack` 立体声 PCM 流式合成引擎 · `SleepAudioService` (`foregroundServiceType="mediaPlayback"`)
- **测试体系**：JUnit 4 + `kotlinx-coroutines-test`（覆盖 DSP 混音渲染、渐弱公式、呼吸状态机、星座解锁、4 大页面 ViewModel）

```text
app/src/main/java/com/somnia/orbit/
├── audio/          # 实时 DSP 噪波/滤波器、10 轨合成器、多声部敲击音色池、AudioTrack 控制器
├── service/        # 前台媒体伴眠服务与通知栏控制
├── core/           # 手动依赖注入容器 AppContainer、Coroutine Dispatchers、ViewModel Factory
├── domain/         # 不可变领域模型（声景/呼吸/星座/梦境日志）与 Repository 契约
├── data/           # Room 数据库与实体、DataStore 偏好持久化、首启示例数据初始化
└── ui/             # Theme 主题、全局护眼叠加层、迷你播放器、4 大 Tab 与 Settings 页面
```

---

## 🚀 启动、测试与构建说明

### 环境要求
- JDK 17+
- Android SDK `compileSdk = 35`（`minSdk = 26`, `targetSdk = 35`）
- Gradle Wrapper `8.11.1`（仓库内置 `./gradlew`）

### 运行单元测试
```bash
./gradlew testDebugUnitTest
```

### 构建 APK
```bash
# Debug 包
./gradlew assembleDebug

# Release R8 混淆与资源压缩包
./gradlew assembleRelease
```

### 安装并启动到真机或模拟器
```bash
adb devices -l
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell am start -n com.somnia.orbit/.MainActivity
```
