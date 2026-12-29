# McMotor 隨行機車

![McMotor](docs/img/cover.png)

一台永遠屬於你、隨叫隨到、什麼地形都不用停下來的紅色跑車。Minecraft 1.20.1 Fabric 模組。by 大鼻子哥布林

## 安裝
1. 裝好 Minecraft 1.20.1 的 [Fabric Loader](https://fabricmc.net/use/installer/)（0.15 以上）。
2. 下載 [Fabric API 1.20.1](https://modrinth.com/mod/fabric-api/versions?g=1.20.1)。
3. 到[下載頁](https://github.com/Shift67/mc-moto/releases/latest)下載 `mcmotor-fabric-1.20.1-版本.jar`。
4. 關掉遊戲，兩個 jar 都放進 `mods` 資料夾，再開遊戲。

不用裝 Create。有裝的話，預設會改用 Create 的配方。Create 0.5.1-j 需要 Fabric Loader 0.16.3 以上。

## 怎麼玩
- 先做金屬板、鋼管、烤漆板這些材料，再做零件，最後組裝成「機車」，拿著按右鍵就永久綁定，並得到一把鑰匙
- 鑰匙右鍵：叫車、收車。空白鍵：氮氣。潛行鍵：下車
- 拿染料對車右鍵換色，拿滿油罐對車右鍵加油
- H 鍵：喇叭。天黑時大燈會自動照亮前方
- 裝 [Mod Menu](https://modrinth.com/mod/modmenu/versions?g=1.20.1) 就能在遊戲裡調設定；沒裝的話，在按鍵設定裡替「開啟設定」指定一個鍵
- 渡海核心讓車騎在水上，熔岩核心讓車騎在岩漿上

![大燈](docs/img/headlight.png)
![設定](docs/img/settings.png)

不用 Create 時的合成表：

![合成表](docs/img/recipes.png)

用 Create 時的合成表（引擎要用 5x5 動力合成器，其他用一般工作台）：

![Create 合成表](docs/img/recipes-create.png)

![升級外觀](docs/img/upgrades.png)
![渡海](docs/img/sea.png)
![岩漿](docs/img/lava.png)
![全部物品](docs/img/parts.png)

## 開發
模組內部的 id 是 `yoyo-moto`。

- 規格：`yoyo-moto-spec.md`，之後追加的規格整理在 `docs/spec-additions.md`
- 進度和更新紀錄：`CHANGELOG.md`
- 每一版的 jar：`releases/`

## 換一台電腦接著做
1. 裝 Java 17（Eclipse Temurin）。
2. `gradlew.bat runClient` 開遊戲，`gradlew.bat build` 編譯。
3. 自動驗收（Git Bash）：`tools/run_test.sh ride,climb,terrain,nitro,fall,park,recall,craft,fuel,look`。逗號隔開的情境會在同一個遊戲裡依序跑完，每改一版只要開一次。Java 17 不在預設位置時先設 `JAVA17`。
4. `tools/release.sh` 編譯並把 jar 放進 `releases/`。

## 程式怎麼分
- `core/`：物理、氮氣、燃油的計算，不碰 Minecraft 類別，移植時直接搬
- `src/main`：伺服器端。`src/client`：畫面、按鍵、聲音。`src/testmod`：自動驗收，不會進 jar
- `tools/make_*.py`：貼圖、圖示、配方都由這幾支產生，要改就改這裡再重跑。合成表圖先跑 `tools/run_test.sh guide`，再用 `make_recipe_sheet.py` 拼
