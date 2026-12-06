# MaaSens — 《超感穿梭》自动化配方

基于 MaaFwApp（MaaFramework 安卓外壳）的《超感穿梭》（`com.nightfun.sensultra`）日常任务配方。

## 任务（五个，互相独立）

| 任务 | entry 节点 | 说明 |
| --- | --- | --- |
| 启动超感穿梭 | 启动超感穿梭 | 拉起游戏，跳过开屏、关掉公告，走到签到页 |
| 每日签到 | 启动超感穿梭 | 点当天签到格 + 检查 7/15/25 累计礼，然后回主页 |
| 领取补给卡 | 补给启动 | 进商城补给卡页，领当日补给 |
| 领取体力 | 体力启动 | 好友页一键领取体力 |
| 退出应用 | 退出应用 | 收尾退出 |

`每日签到` 带 option `签到日`（select，31 个 case），每个 case 的 `pipeline_override` 改 `签到当天` 节点的 target 坐标。

## 分辨率

配方按真机 `1156×2510 @480dpi` 制作，模板 ROI 与坐标都基于这张底图。换分辨率需要重截模板。

## 构建

`pi-profile.yaml` 里 `assets: .` 是相对配方所在目录，clone 下来即可直接用：

```bash
git clone https://github.com/mmmx1016-gif/MaaFwApp.git
cd MaaFwApp
echo "pi.profile=$(pwd)/sens-pi/pi-profile.yaml" >> local.properties
echo "build.debugAbi=arm64-v8a" >> local.properties
./gradlew :app:assembleDebug
```

产物在 `app/build/outputs/apk/debug/app-debug.apk`。

## 更新

`interface.json` 顶层 `github` 指向本仓库，App 从本仓库的 Releases 拉更新；资产名带 `arm64-v8a` 标记，按 release tag 的语义化版本比较。

## 说明

- 模板图（`resource/image/t_*.png`）来自真机截图裁剪，只匹配《超感穿梭》当前版本 UI。
- 公告关闭、签到格、补给卡领取按钮用坐标；其余走模板识别 + 点击识别框。
