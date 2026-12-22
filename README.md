<div align="center">
  <img src="docs/icon-preview.png" width="132" alt="天气应用图标">
  <h1>天气</h1>
  <p>一款轻量、离线友好的 Android 天气应用：从分钟级降水到 16 天趋势，一屏看清。</p>
  <p>
    <a href="https://github.com/Deliciousdiamond/tianqing-weather/releases/latest"><img alt="GitHub Release" src="https://img.shields.io/github/v/release/Deliciousdiamond/tianqing-weather?display_name=tag&sort=semver&style=flat-square&label=release"></a>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
    <a href="LICENSE"><img alt="MIT License" src="https://img.shields.io/badge/license-MIT-blue?style=flat-square"></a>
  </p>
</div>

「天气」是一款用**纯 Java 与 Android 框架 API** 编写的天气应用：不使用 AndroidX、Kotlin、Gradle、第三方 UI 库或统计 SDK。界面采用 Material Design 3 的视觉语言（色调角色、圆角卡片、胶囊控件、分段选择与涟漪状态层）和极简的深色纯色背景，但**应用界面和文案中不出现该设计体系的名称**。应用显示名称现已改为「天气」；包名与仓库地址沿用既有标识，保证已有安装可以覆盖升级。

天气数据来自 [Open-Meteo](https://open-meteo.com/)，无需 API Key，也没有自建后端。

## 功能

- **当前天气**：大号温度、天气现象、体感温度、今日最高/最低、降水概率。
- **未来 24 小时**：23 个数据点起的温度趋势与降水概率图、可横向滑动的逐小时天气条；点按任意小时，图表、小时条和详情文字联动更新。
- **16 天逐日预报**：默认显示 7 天，可展开全部 16 天；点按某一天打开底部详情，查看最高/最低温、体感温度、降水概率、累计降水量、降水时长、最大风速、阵风、紫外线、日出日落、白昼时长等。
- **未来 3 小时降水**：15 分钟一格的降水柱状图，并用一句话说明降水何时开始、何时减弱或是否持续。
- **天气提示**：在本机根据高温、低温、明显降温、强降雨、雷电、道路结冰、大雾、大风和空气质量生成最多 4 条提示，按重要程度排序。
- **空气质量**：美国 AQI 数值与等级、健康建议，以及 PM2.5、PM10、O₃、NO₂、SO₂、CO 六项污染物浓度。
- **日出日落与月相**：太阳轨迹、白昼时长、月相名称与照明度，均按所选城市当地日期计算。
- **天气详情**：体感温度、相对湿度、风向风速、阵风、气压、云量、能见度、紫外线、露点温度，以及每项指标对应的简短解读。
- **生活指数**：穿衣、晨练、紫外线、雨伞、洗车、晾晒、感冒、运动 8 项今日建议；每张卡片使用与内容对应的图标徽章，并在右下角叠加大号淡灰图标水印。
- **城市管理**：最多保存 30 个城市；内置 464 个城市，可按中文、拼音或英文搜索，并在线补充全球城市；支持定位当前位置；城市列表显示最近一次缓存的气温与天气现象。
- **纯色背景**：默认墨夜纯色；可在设置中选择 8 种深色预设，或自定义色相、饱和度和亮度（限定深色范围，保证浅色文字清晰）。背景不使用图片、渐变或动态效果，也不持续重绘。
- **单位与分享**：温度支持 °C / °F；风速支持 km/h、m/s、mph、蒲福风级；设置中的「关于数据」卡片可把当前天气摘要分享到其他应用。
- **桌面小组件**：显示当前城市、温度、天气、最高/最低温与降水概率，点按打开应用；添加路径与说明集中在设置中。
- **每日天气提醒**：可选每天提醒时间；到点尝试获取最新数据，失败时使用最近缓存。重启、修改时间或时区后会自动重排提醒。
- **离线可用性**：天气缓存按城市保存 10 分钟；断网时回退到缓存或明确标注的“离线演示数据”；设置中可主动切换为完全不联网的离线演示模式。

## 界面与交互

- 深色天气主题，颜色角色包括 primary、secondary、tertiary 及其容器色与表面色；卡片圆角 28dp，内层容器 16–20dp，按钮与标签使用胶囊圆角。
- 顶部栏只保留城市选择胶囊、刷新和设置按钮；主界面由实况、分钟降水、逐小时、逐日、日出日落、天气详情、空气质量、生活指数等卡片组成。
- 自绘小时曲线、降水柱、AQI 色带、太阳轨迹、逐日温度区间、天气图标与开关控件，不依赖图片资源或第三方绘图库。
- 生活指数卡片的图标全部为自绘线条图标：T 恤、日出、太阳、雨伞、汽车、衣架、温度计、哑铃；卡片右下角以同款图标的淡灰大号版本作为水印；加载页只保留标题、城市名和进度指示。
- 主界面底部不再保留「关于数据」卡片；数据来源、隐私说明、小组件路径、分享天气、Open-Meteo 链接与版本信息统一收进设置页最底部的「关于数据」卡片。
- 页面切换、刷新旋转与加载进度使用系统或应用内的短动画；背景是静态纯色，不占用持续重绘。
- 应用内所有文案均为中文；城市、天气代码、单位和日期时间会按所选城市时区本地化展示。

## 安装

要求 **Android 8.0（API 26）或更高版本**；当前版本 1.0.3，`targetSdk 29`。

- [下载最新版本 APK](https://github.com/Deliciousdiamond/tianqing-weather/releases/latest)
- [v1.0.3 直接下载](https://github.com/Deliciousdiamond/tianqing-weather/releases/download/v1.0.3/TianQingWeather-1.0.3.apk)
- 同一 Release 提供 `TianQingWeather-1.0.3.apk.sha256` 校验文件

在手机上点开 APK 并允许“安装未知应用”即可。首次使用定位或开启每日提醒时，系统才会请求相应权限。本项目不提供应用内自动更新；同一签名的新版本可以直接覆盖安装，如果遇到签名不一致，需要先卸载旧版本。

## 数据、权限与隐私

### 数据来源

| 用途 | 服务 |
|---|---|
| 天气实况、逐小时、16 天预报、15 分钟降水 | `https://api.open-meteo.com/v1/forecast` |
| 空气质量与污染物 | `https://air-quality-api.open-meteo.com/v1/air-quality` |
| 城市在线搜索 | `https://geocoding-api.open-meteo.com/v1/search` |
| 天气图标、图表、生活指数、天气提示 | 全部在本机用 Canvas 与 Java 计算 |

Open-Meteo 数据以 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 许可提供；应用内「关于数据」区域已注明来源并附链接。内置城市快照来自 Open-Meteo 地理编码结果，位置与名称可能在开发时被规范化。

### 权限

| 权限 | 用途 |
|---|---|
| `INTERNET` | 获取天气、空气质量、在线搜索城市 |
| `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` | 仅在用户点按「使用当前位置」时读取一次位置并确定城市；不会在后台定位 |
| `POST_NOTIFICATIONS` | 可选的每日天气通知（Android 13 及以上由系统权限控制） |
| `RECEIVE_BOOT_COMPLETED` | 重启后恢复已开启的每日提醒 |

应用不申请存储、通讯录、短信、相机、麦克风或账户权限，不包含广告、统计、崩溃上报或任何第三方 SDK。

### 隐私

- 城市收藏、设置、天气缓存都保存在应用私有目录（`SharedPreferences` 与 `filesDir`），卸载应用时一并删除。
- 获取天气时会把所选城市的经纬度发送给 Open-Meteo；搜索城市时发送查询词；不会发送设备标识或联系人信息。
- 只有在用户主动选择「使用当前位置」后，经纬度才会用于天气请求；反向地理编码使用 Android 系统 `Geocoder`。
- 应用不登录账号、不上传备份，也不连接任何自有机房。

### 说明与边界

- 天气提示由本机按固定阈值推算，**不是气象部门发布的官方预警**；极端天气请以当地气象台和应急部门信息为准。
- 空气质量采用 Open-Meteo 提供的美国 AQI（US AQI），不同标准的数值不可直接比较。
- 每日提醒使用系统非精确闹钟，实际送达时间可能有延迟；系统省电策略可能进一步延后。
- 离线演示数据按城市纬度、季节、时段和固定随机种子在本机生成，界面中会明确标注“离线演示 / 非实时”，不能当作真实预报。
- 本项目没有自动化仪器测试。发布前会手动验证核心解析逻辑与接口可用性。

## 从源码构建

环境要求、密钥生成、所有环境变量和常见报错见 [BUILDING.md](BUILDING.md)。最短流程：

```bash
cp .env.example .env                  # 编辑 .env，设置 KEYSTORE_PASS
./scripts/generate-keystore.sh
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_JAR="$ANDROID_HOME/platforms/android-29/android.jar"
export PATH="$ANDROID_HOME/build-tools/34.0.0:$PATH"
export LAMBDA_STUBS="$ANDROID_HOME/build-tools/34.0.0/core-lambda-stubs.jar"
./build.sh
```

产物为 `build/TianQingWeather-1.0.3.apk`，同时生成同名 `.sha256` 文件。`keystore/`、`.env`、`build/` 与 `*.apk` 都已被 Git 忽略。

## 项目结构

```text
app/
  AndroidManifest.xml
  res/
    drawable/          自绘矢量图标与小组件背景
    layout/            桌面小组件布局
    mipmap-*/          启动图标（含自适应图标）
    raw/cities.json    内置城市快照
    values/            颜色、字符串、主题
    xml/               小组件配置
  src/com/deliciousdiamond/tianqing/
    MainActivity.java          主界面与卡片组织
    CitiesActivity.java        城市管理、搜索与定位
    SettingsActivity.java      单位、纯色背景、数据模式、提醒与关于数据
    SolidColorPickerDialog.java  深色背景自定义取色器
    WeatherRepository.java     请求、缓存、回退与城市搜索
    WeatherApi.java            Open-Meteo HTTPS 客户端
    ForecastParser.java        JSON → 数据类型
    WeatherInsights.java       天气提示与生活指数
    TimeUtils.java             城市时区时间、日出日落与月相
    WeatherGlyph.java / WeatherIconView.java  天气现象图标
    HourlyChartView.java / HourlyStripView.java / RainBarsView.java  图表
    DailyForecastView.java / DayDetailDialog.java / SunPathView.java
    AqiBarView.java / LineIconView.java / M3SwitchView.java / SegmentedControl.java
    WeatherWidgetProvider.java / WeatherNotifyReceiver.java / WeatherAlarmScheduler.java
scripts/
  make_icons.py        生成启动图标
  build_cities*.py     开发时生成内置城市快照
docs/
  DESIGN.md            界面与数据流设计说明
  icon-*.png           图标预览与导出图
build.sh               不使用 Gradle 的纯命令行构建脚本
```

## 参与贡献

欢迎提交 Issue 和 Pull Request。提交前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)，安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。界面遵循上述设计语言；**请勿在应用界面、文案或通知中写入设计体系名称、AndroidX 或任何第三方框架名称**。

## 许可证

项目代码以 [MIT License](LICENSE) 开源。Open-Meteo 天气与地理编码数据遵循 CC BY 4.0；应用内使用的系统字体由设备提供，不随仓库分发。
