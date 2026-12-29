# 規格追加（2026-12-29，優先於 yoyo-moto-spec.md）

## 做法
- 五個階段連續做，每階段進遊戲測過才 commit。版本 v0.1 到 v0.5，全部驗收過才叫 v1.0。沒測過的不准說通過。
- 筆電用乾淨的 Fabric 1.20.1，不找「無限軌道計畫」資料夾。
- 時間不夠的優先順序：騎乘和爬坡、氮氣、停車和永久綁定、鋪冰、外觀動畫、岩漿、聲音。
- 只有會弄壞存檔或規格矛盾才問，其他自己決定並記在 CHANGELOG.md。
- 渡海核心、熔岩核心測試時用指令拿。

## 零件配方（Create 模式，括號外都是 create: 物品，另外標明的除外）
- 車架：鐵錠 4、andesite_alloy 4、shaft 1
- 排氣管：iron_sheet 5、fluid_pipe 1
- 輪子：belt_connector 4、iron_sheet 4、shaft 1
- 前叉：golden_sheet 2、鐵錠 2
- 油箱：fluid_tank 1、copper_sheet 4、fluid_pipe 1
- 整流罩：iron_sheet 5、紅染料 1、玻璃片 2、紅石燈 1
- 座墊：皮革 3、黑羊毛 3
- 引擎活塞：iron_sheet 1、鐵錠 1
- 汽缸：引擎活塞 1、iron_sheet 3、copper_sheet 1
- 曲軸：shaft 3、andesite_alloy 2
- 變速箱：cogwheel 2、large_cogwheel 1、andesite_casing 1
- 點火系統：electron_tube 1、copper_sheet 1、紅石 1
- 引擎：create:mechanical_crafting 5x5，`_SIS_ / CCBCC / STKMS / _SPS_ / _OOO_`（底線是空格）。S=iron_sheet、I=點火系統、C=汽缸、B=brass_casing、T=變速箱、K=曲軸、M=precision_mechanism、P=fluid_pipe、O=copper_sheet
- 組裝：整流罩、油箱、座墊 / 前叉、引擎、排氣管 / 輪子、車架、輪子
- 機車物品使用後永久綁定並送一把鑰匙；已經有車不消耗。補做鑰匙：鐵錠、木棒、紅石；沒有車的人用鑰匙只提示「你還沒有機車」。

## 原版模式
- iron_sheet→鐵錠、copper_sheet→銅錠、golden_sheet→金錠、shaft→鐵粒、andesite_alloy→安山岩、fluid_pipe→銅錠、fluid_tank→鐵桶、belt_connector→海帶乾、cogwheel→紅石中繼器、large_cogwheel→活塞、andesite_casing→鐵磚、electron_tube→紅石火把
- 引擎活塞改成鐵錠 2。引擎 3x3：汽缸、點火系統、汽缸 / 變速箱、鐵磚、曲軸 / 汽缸、比較器、汽缸
- 渡海核心：precision_mechanism→比較器、brass_ingot→金錠。空油罐：鐵錠 4
- 不能跟原版配方或彼此撞在一起
- 設定「配方模式」：自動、Create、原版。改完 /reload 生效，REI 只顯示目前模式。選 Create 但沒裝就改用原版並在 log 提醒。程式碼不直接引用 Create 的類別。

## 燃油
- 空油罐：iron_sheet 4。滿油罐：空油罐加煤炭或木炭共 8 個，無序合成。
- 拿滿油罐對自己的車右鍵加滿，還空油罐；滿的不消耗。
- 滿油跑 10000 格，照實際移動距離扣，停車不扣。每噴一次氮氣多扣 50 格。
- 沒油極速每秒 6 格、不能噴氮氣。不熄火，爬坡、鋪冰、鋪岩漿路、防火照常。
- 油量存在機車資料裡。新車滿油。油量條放在冷卻條旁，剩兩成變紅並提示一次。
- 設定「開啟燃油」「滿油里程」「氮氣耗油」。關閉時隱藏油量條，照滿油跑。

## 移植預留
- 之後會移植到 1.21.11 Fabric，這次不做。物理、燃油、氮氣、鋪路的邏輯跟版本相關的程式碼分開放。
- 多人時每人一台，用玩家 UUID 分開。

## 追加的驗收
- 有 Create 和沒 Create 各啟動一次，log 沒有配方錯誤。三種模式各切一次，都能從零件合成到整台車。沒裝 Create 時 5x5 標「沒測」。
- 每個配方都能在 REI 看到並合成。
- 在海中央和岩漿上把油用光，車不會沉。
- 油用到一半收起來，重開遊戲再叫出來，油量一樣。
- 舊的測試存檔要能正常載入。
