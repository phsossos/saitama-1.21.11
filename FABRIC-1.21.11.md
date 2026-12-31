# Chuyển mod sang Fabric 1.21.11 (bản hướng dẫn việc cần làm, CHƯA có code Fabric)

Giao cho công cụ chạy được Gradle trên máy bạn (ví dụ Claude Code): "Chuyển dự án này sang Fabric 1.21.11 theo file này,
build sau mỗi bước, sửa đến khi hết lỗi." Giữ nguyên bản Forge ở thư mục riêng.

## Nền
- Java 21, Loom 1.14, Fabric Loader từ 0.18.1, Fabric API bản cho 1.21.11 (xem fabricmc.net/develop), Mojang mappings.
- 1.21.11 đổi tên `ResourceLocation` thành `Identifier`.
- Nếu còn dự án Fabric 1.21.1 gốc, để cạnh làm tham khảo.

## Phần phải viết lại (tên file trong `src/main/java/com/saitama/tsb/`)
| Phần | File |
|---|---|
| Đăng ký item, entity, hạt, âm thanh | `item/`, `entity/ModEntities`, `particle/ModParticles`, `sound/` |
| Sự kiện Forge sang Fabric API hoặc mixin | `SaitamaTSB`, `SaitamaTSBClient` |
| Gói mạng `SimpleChannel` sang custom payload | `network/` |
| Lưu dữ liệu, đường dẫn config | `config/`, `progression/`, `entity/TideEntity` |
| Vẽ giao diện (GUI 2D mới) | `client/SaitamaHUD`, `UltTitle`, `CutsceneDirector`, `ScreenEffects`, `ChargedJump` |
| Vẽ entity, lớp tóc, hạt, lãnh địa | `client/TideRenderer`, `TideLayer`, `TideModel`, `TideParticles`, `DomainRenderer` |
| Mixin (tên hàm mới) | `mixin/` |
| Công thức, model item, tag | `src/main/resources/data`, `assets` |

## Thứ tự nên làm
1. Dự án Fabric trống build được. 2. Config, level (tối đa 10000), lệnh `/saitama`. 3. Mạng, phím, HUD, thanh nhảy.
4. Chiêu Saitama, KJ, Lam Triều. 5. Boss Lam Triều. 6. Cắt cảnh, hiện tên ulti, lãnh địa, hạt nước.
