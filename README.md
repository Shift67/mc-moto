# yoyo-moto

Minecraft 1.20.1 Fabric 模組。一台永遠屬於我、隨叫隨到的紅色跑車。by 大鼻子哥布林

- 規格：`yoyo-moto-spec.md`，之後追加的規格整理在 `docs/spec-additions.md`
- 進度和更新紀錄：`CHANGELOG.md`
- 可以玩的 jar：`releases/`，跟 Fabric API 一起放進 mods

## 換一台電腦接著做
1. 裝 Java 17（Eclipse Temurin）。
2. `gradlew.bat runClient` 開遊戲，`gradlew.bat build` 編譯。
3. 自動驗收（Git Bash）：`tools/run_test.sh ride,climb,terrain,nitro,fall,park,recall,craft,fuel,look`。逗號隔開的情境會在同一個遊戲裡依序跑完，每改一版只要開一次。Java 17 不在預設位置時先設 `JAVA17`。
4. `tools/release.sh` 編譯並把 jar 放進 `releases/`。

## 程式怎麼分
- `core/`：物理、氮氣、燃油的計算，不碰 Minecraft 類別，移植時直接搬
- `src/main`：伺服器端。`src/client`：畫面、按鍵、聲音。`src/testmod`：自動驗收，不會進 jar
- `tools/make_*.py`：貼圖、圖示、配方都由這幾支產生，要改就改這裡再重跑
