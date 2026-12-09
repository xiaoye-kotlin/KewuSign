<div align="center">

# 随地大小签 · KewuSign

**大学生两大烦恼，一次解决：签到不用跑，跑步不用愁。**

**由伟大的语言 Kotlin 打造。**

</div>

---

## 为什么是它

大学里最消耗人的两件事：

1. **签到** —— 人在宿舍，课在教室，点名却不等人。
2. **跑步** —— 距离要够、路线要准、天气还不一定配合。

KewuSign 把这两件事交给代码。**一个 App，两套科技，直接开摆。**

---

## 两大科技

### 随地签科技

- 课程与签到状态一览，无需反复切应用。
- 首页常驻签到检测，有新任务立刻提醒。
- 课程管理、扫码跳转、外部课程接入，一气呵成。

### 校园跑科技

- **路线自由**：地图选点、手绘轨迹、点选连线，想怎么跑就怎么跑。
- **闭环循环**：首尾相接的路线自动循环，非闭环自动往返。
- **真实配速**：速度波动、海拔起伏、步频与加速度波形同步模拟，拒绝匀速直线。
- **随机偏差**：每次开跑生成新种子，轨迹不再千篇一律。
- **摇杆接管**：路线运行中随时用悬浮摇杆微调，松开后从落点继续跑。
- **环境模拟**：WiFi、基站、蓝牙信标与定位数据统一写入，细节拉满。

---

## 技术内核

- **Kotlin** —— 伟大的语言，全程主责。
- **Jetpack Compose + COUI** —— 液态玻璃导航与玻璃质感 UI。
- **协程** —— 路线推进、定位注入、状态发布全部离开主线程。
- **百度地图 SDK** —— 原生手势分层，单指画线、双指平移缩放各司其职。
- **LSPosed API 102** —— global hook 方案，配置通过 remote preferences 下发。
- **Android LocationManager** —— 定位自身实时读取，超时自动回退最近位置。

---

## 工程结构

```text
KewuSign/
└── KewuApp/          # Android 主工程（包名 com.kewu.app）
    ├── app/
    │   ├── src/main/java/com/kewu/app/
    │   │   ├── campusrun/     # 校园跑科技
    │   │   ├── kewuui/        # COUI / 液态玻璃 UI
    │   │   ├── screen/        # 随地签科技
    │   │   └── ...
    │   └── build.gradle
    └── ...
```

---

## 构建

签名信息通过环境变量提供，不会写入源码：

```bash
cd KewuApp

export RELEASE_STORE_FILE=xiaoye.jks
export RELEASE_STORE_PASSWORD=67186718
export RELEASE_KEY_ALIAS=xiaoye
export RELEASE_KEY_PASSWORD=67186718

./gradlew :app:assembleRelease --no-daemon
```

Release 产物位于 `app/build/outputs/apk/release/`。

---

<div align="center">

**Kotlin 写的不是 App，是大学生活的两条捷径。**

</div>
