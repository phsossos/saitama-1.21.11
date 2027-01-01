> **1.6.0:** see KJ-1.6.0-REPORT.md (build status, KJ controls, config, limitations).

# Saitama — The Strongest Battlegrounds (Forge 1.20.1) — v1.5.0

Port of the Fabric 1.21.1 project. Forge 47.3.0 · Java 17 · official Mojang mappings · ForgeGradle 6 + MixinGradle.
**Not yet compiled or tested in game.**

## Build (Windows)
1. Install JDK 17 and Gradle 8.x.
2. Run `setup-wrapper.bat` once, then `gradlew.bat build` (the first build downloads and decompiles Minecraft).
3. Output: `build/libs/saitama_tsb-forge-1.20.1-1.5.0.jar`

Dev test: `gradlew.bat runClient`.

## Install
Minecraft 1.20.1 + Forge 47.3.0 or newer 47.x. Put the jar in `mods/` on client and server. Fabric API is not needed.

## Play
- Craft the **Saitama Serum** (1 Diamond Block + 1 Water Bottle, shapeless) and drink it, or `/saitama enable`.
- Keys (rebindable): Z X C V skills · G Serious Mode · R Time Changer (level 100) · B HUD · left click M1.
- M1: airborne + look down = Downslam; look up = Uppercut / Serious Slap; sneak = Serious Sneeze.
- Trash Can item: Serious Trashcan (Serious Mode).
- Operator test: `/saitama xp add 200000`.

## Differences from the Fabric 1.21.1 build
- The level-based jump-strength attribute does not exist for players in 1.20.1; Jump Boost still applies.
- Heavy-hit sound uses the explosion sound (the Mace sound was added in 1.21).
- Camera shake uses Forge's camera event instead of a mixin; block protection posts Forge's `BlockEvent.BreakEvent`.
- Config: `config/saitama_tsb.json`; progression: `config/saitama_progression.json`.

## 1.5.0 fixes
- Every skill hit fills the Awakening meter; damage from weapons and other mods counts too.
- Time Changer reaches the whole column inside its circle and can force damage on mobs (`timeChangerForceDamage`).

## 1.5.0
- Max level 300 (old configs with 100 are upgraded automatically). Time Changer still unlocks at level 100 (`timeChangerUnlockLevel`).
- +5 armor every 10 levels (replaces the old max-health Iron Heart rule). Vanilla caps armor at 30 (level 60); points above that reduce damage by 0.5% each, up to 60% (`armorOverflowReductionPerPoint`, 0 disables).

## 1.5.0
- Fixes the 1.4.0 compile error and the 100-level cap on existing configs.
- Level health, armor and speed are re-applied after death.

## 1.5.0 — KJ
- Become KJ: drink the **KJ Serum** (1 Emerald Block + 1 Water Bottle) or `/saitama character kj` (`saitama` to switch back).
- Base: Ravage, Swift Sweep, Collateral Ruin, Spiraling Storm (counter). Same skill keys and M1 as Saitama.
- 20 Series (Serious Mode key): Stoic Bomb, 20-20-20 Dropkick, Five Seasons, each once; Unlimited Flex Works opens after 200 damage and ends the mode.
- Level, armor and Time Changer are shared between both characters.

## 1.7.0 — Cutscenes
Scripted camera shots, letterbox bars, zoom and captions for Saitama (Serious Mode, Death Counter counter, Table Flip,
Serious Punch, Omni-Directional Punch, Time Changer) and KJ (Stoic Bomb, 20-20-20 Dropkick, Five Seasons,
Unlimited Flex Works, wall combo). Only the caster sees them. Sneak skips. Turn off with `enableCutscenes: false`.
These are approximations of the game's cutscenes. Not built or tested in game.

## 1.8.0
- Five Seasons: sculpted, glowing fists (fingers, thumb, wrist, bands) with smooth interpolated falls and coloured trails.
- Invulnerable for the whole length of every cutscene (only /kill gets through). Mods that set health directly are not stopped.
- KJ block: hold Left Alt (rebindable). Stops melee and projectiles from the front for up to 3 s. A hit within 0.4 s of
  pressing is a perfect block and charges a Black Flash for 5 s. Shields still work too.
- Not built or tested in game.

## 1.9.0
- 20 Series reverts after its moves are spent (20 s to use Flex Works if already earned) or after `kjSeriesSeconds` (190).
- Ultimates of both characters are 1.5-1.9x longer (server, animation, cutscene and invulnerability stay in step).
- Five Seasons: textured 3D fist models with coloured outlines and sky rifts; damage radius 15, finale 26.
- Whole-body spins, leans and flips; black title card before the big hit. HUD text no longer hidden behind icons.

## 1.10.0
- Slower, more dramatic ultimates: Table Flip, Serious Punch, Omni-Directional Punch, Death Counter strike,
  20-20-20 Dropkick and Unlimited Flex Works (new shots, tilted camera, colour grade, speed lines, cut flashes,
  title cards, frozen mobs during wind-ups). Five Seasons and Stoic Bomb are unchanged.
- KJ has his own 20 Series awakening cutscene.

## 1.11.0 — Boss: Rokan (an original character of this mod)
- Spawn: `/saitama rokan spawn` (operator) or the Rokan spawn egg; `/saitama rokan remove`.
- Rokan the Challenger: 2000 HP, 100 armor, 100 true damage per move. Combo, Ember Flurry, Chain Drag, Overhand Hurl,
  Iron Guard (counter); below 60% HP also Hundred Knuckles, Meteor Drop, Twin Hammer, Anvil Fall.
- When beaten: transformation cutscene (players within 48 blocks, invulnerable meanwhile), then the Ember Tyrant:
  50000 HP, 5000 armor, 1000 true damage. Magma Lance, Cinder Barrage, Ash Step, Caldera. Drops 3 nether stars.
- Armor formula: reduction = armor / (armor + bossArmorConstant). All numbers are in config/saitama_tsb.json.
- Not built or tested in game.

## 1.12.1 — AI boss (chưa build, chưa chạy thử)
- Boss né đòn khi đang rảnh rồi phản công (`bossDodgeChance`, mặc định 0.2), và thỉnh thoảng nối chiêu sau cú hất văng.
- Không có nội dung Garou trong bản này. Sức mạnh người chơi thử ở 1.12.0 đã được gỡ.

## 1.13.0 — Lam Triều, võ sĩ hệ nước (thay boss Rokan; chưa build, chưa chạy thử)
Nhân vật gốc của mod: xanh ngọc và san hô, búi tóc lệch. Dạng thức tỉnh: Springtide.

**Người chơi**
- Chế tạo (không xếp hình): 1 Thỏi Netherite + 1 Trái Tim Biển + 2 Tinh Thể Prismarine + 1 Chai Nước → `saitama_tsb:tide_serum`. Uống để nhận sức mạnh.
  Lệnh tắt cho operator: `/saitama character trieu`.
- Dạng 1: Z Breaker Chain · X Undertow Throw · C Slipstream (né rồi phản đòn) · V Rising Surf · chuột trái combo 4 đòn.
- Springtide: đầy thanh Awakening, bấm G (60 giây). Z Leviathan Palm · X Maelstrom · C Hundred Tides · V Abyss Crash.
- R vẫn là Time Changer (cấp 100).

**Boss**
- `/saitama trieu spawn` / `remove`, hoặc trứng triệu hồi. Hạ dạng 1 thì boss chuyển sang Springtide; hạ Springtide rơi 3 Nether Star.
- Thêm so với bộ chiêu người chơi: Crashing Tide (khi máu dưới 60%), né xoay người rồi đánh trả.
- Boss Rokan cũ không còn: Rokan đã spawn trong thế giới cũ sẽ biến mất, và config `rokan*`/`ember*` đổi thành `tide*`/`springtide*`.

**Config người chơi:** `tidePowerDamage`, `tidePowerSpringtideDamage`, `tidePowerFormSeconds`.

**Tài nguyên:** `TideModel.java` (tóc, vây vai, vòng giọt nước, dải áo), `textures/entity/lam_trieu*.png`,
`textures/particle/tide_*.png`, `assets/saitama_tsb/particles/tide_*.json`, animation `tide_*` trong `SaitamaAnimations.java`.

**Cần thử trong game:** game khởi động (mixin `PlayerSkinMixin`, đăng ký hạt) · skin và tóc ở góc nhìn thứ ba và trên máy người khác ·
hướng của vòng sóng, vệt lao và sóng nước · đủ 8 chiêu và M1 · boss né, phản công, chuyển dạng.

## 1.14.0 — Level 1000 và thanh lực nhảy (chưa build, chưa chạy thử)
- `/saitama character trieu` ai cũng dùng được (trước đó cần quyền operator). Lệnh này bỏ qua việc chế thuốc.
- Level tối đa 1000 (config cũ đang để 300 được tự nâng). Sát thương ở Lv.1000 gấp khoảng 21 lần Lv.1.
  Tốc độ chạy giữ ở mức của Lv.300 để còn điều khiển được. Tổng XP từ 1 đến 1000 khoảng 17,5 triệu;
  operator có thể dùng `/saitama xp add 20000000`.
- Trên 200 máu, hàng tim được thay bằng một thanh máu có số.
- Nhảy: giữ phím nhảy để nạp (1 giây là đầy), thả ra để nhảy; chạm nhanh là nhảy thường. Nạp đầy cao 6 block ở Lv.1,
  24 block ở Lv.1000. Người có sức mạnh không còn hiệu ứng Jump Boost vĩnh viễn, và được trừ độ cao đó khi tính sát thương rơi.
- Config: `enableChargedJump`, `chargedJumpBaseHeight`, `chargedJumpMaxHeight`, `progressionMaxLevel`.

## 1.15.0 — Làm lại Omni-Directional Punch (chưa build, chưa chạy thử)
- Cú dậm chân nhấc mọi mục tiêu trong 11 block lên cao 5,5 block (thấp hơn nếu vướng trần) và giữ ở đó suốt chuỗi đòn.
  Đòn cuối đấm thẳng xuống, mục tiêu rơi đập đất rồi văng ra.
- Cắt cảnh mới 10 góc máy; người dùng chiêu lao quanh cụm mục tiêu trên không và rơi chậm.
- Boss Lam Triều và mob quá lớn không bị nhấc (vẫn nhận sát thương). Sát thương giữ nguyên.

## 1.16.0 — Hiện tên chiêu ulti mới cho Saitama và KJ (chưa build, chưa chạy thử trong game)
Mỗi chiêu một kiểu (`client/UltTitle.java`): Death Counter đếm ngược rồi bị chém đôi · Table Flip lật ván, chữ bị hất lên ·
Serious Punch giáng xuống làm nứt màn hình · Omni-Directional Punch chữ bay đến từ mọi hướng · Serious Mode mở ra từ một vạch đỏ ·
Stoic Bomb co lại rồi nổ · 20-20-20 Dropkick đóng ba con dấu "20" · Five Seasons chữ đổi màu theo mùa ·
Unlimited Flex Works băng-rôn và chữ vàng · 20 Series quay số. Lam Triều giữ nguyên.

## 1.17.0 — Lãnh địa cho Unlimited Flex Works, bật lùi lên mọi mob (chưa build, chưa chạy thử)
- Flex Works: người dùng và mục tiêu (tối đa như trước) bay lên và bị khóa trên không tới đòn kết liễu, trong lãnh địa vạn hoa
  bán kính 19 block (`client/DomainRenderer.java`, chỉ là hình vẽ, không đặt hay phá block).
- Mọi skill hất hoặc tóm giờ tác dụng lên mọi mob, kể cả boss Lam Triều (cả hai dạng) và mob to. Đòn nặng và cú tóm
  làm boss bỏ chiêu đang ra. Boss vẫn đứng yên trong cảnh chuyển dạng và không bị hất bởi đúng đòn nó vừa phản.

## 1.18.0 — Level tối đa 10000 (chưa build, chưa chạy thử)
- Config cũ đang để 1000 được tự nâng lên 10000. Tổng XP từ 1 đến 10000 khoảng 1,75 tỷ;
  operator (bật cheats) có thể dùng `/saitama xp add 2000000000`.
- Ở Lv.10000 sát thương gấp khoảng 201 lần Lv.1. Máu dừng ở 1024 vì giới hạn thuộc tính của Minecraft (chạm mức này khoảng Lv.1117).
  Tốc độ chạy dừng tăng ở Lv.300, độ cao nhảy ở Lv.1000.

## 1.19.0 — Giáp theo level, giảm sát thương Lam Triều, boss KJ (chưa chạy thử)
- Giáp theo level: giảm sát thương nhận vào, kể cả sát thương chuẩn của boss. Lv.300 17% · Lv.1000 40% · Lv.3000 67% ·
  Lv.10000 87% (tối đa 90%). Config `levelDefenseHalfLevel` (1500 = level giảm được một nửa; 0 để tắt). HUD hiện "DEF".
- Boss Lam Triều gây 50% sát thương cũ (`tideDamageScale`).
- Boss KJ: trứng triệu hồi hoặc `/saitama kjboss spawn` / `remove`. Mang chỉ số của Lam Triều trước khi giảm
  (2.000 rồi 50.000 máu; sát thương 100 rồi 1.000). Dạng 1: M1, Ravage, Swift Sweep, Collateral Ruin, Spiraling Storm.
  20 Series: Stoic Bomb (có vòng đỏ báo trước), 20-20-20 Dropkick, Five Seasons. Chưa có Flex Works. Dùng skin Steve mặc định.
