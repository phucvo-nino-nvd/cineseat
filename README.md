# CineSeat – Sơ đồ phòng chiếu rạp phim

Đề tài 2 – Đề thi giữa kỳ *Phát triển phần mềm cho thiết bị di động*.

Ứng dụng Android (Java) cho phép xem sơ đồ ghế của một phòng chiếu, kéo/thu phóng sơ đồ, chạm để chọn ghế, lọc theo loại ghế và quản lý danh sách ghế đã chọn trong một bottom sheet. Toàn bộ sơ đồ được vẽ trên **một Canvas duy nhất** (`SeatMapView`), không dùng View riêng cho từng ghế. Giao diện tham khảo màn hình chọn ghế của các ứng dụng đặt vé phổ biến, nhưng không dùng logo hay tên thương hiệu nào.

**Video minh họa:** https://drive.google.com/file/d/15DPq_fv_W3rtg5ruEaKEzrtSCXMzFsBW/view?usp=sharing

## 1. Mô tả đề tài

| Yêu cầu | Cách đáp ứng |
|---|---|
| 50–250 đối tượng, chia khu, có lối đi, nhãn khu | **161 ghế** trong 13 hàng (A–M), 3 khu **THƯỜNG / VIP / GHẾ ĐÔI** có nhãn riêng; lối đi giữa các cặp ghế đôi; màn chiếu cong phía trên |
| ≥ 3 trạng thái hiển thị | Còn trống (màu theo loại ghế), **Đã đặt** (xám), **Đang chọn** (tím), **Bị ẩn do lọc** (mờ), **Đang định vị** (viền nổi bật) |
| Pan có giới hạn | Kéo một ngón; không thể kéo sơ đồ ra khỏi màn hình |
| Pinch-to-zoom quanh tâm hai ngón | Zoom 1×–4× so với mức “vừa khít màn hình”, giữ cố định điểm dưới hai ngón tay |
| Hit-testing đúng sau Pan/Zoom | Đổi điểm chạm sang tọa độ bản đồ bằng phép biến đổi ngược, có độ nới 8dp quanh mép ghế |
| Bảng chú thích | Màu, tên, giá của 3 loại ghế + trạng thái Đã đặt / Đang chọn |
| Bộ lọc | Chạm loại ghế trong bảng chú thích để ẩn/hiện; dòng **“Đang ẩn: … · Hiện tất cả”** cho biết điều kiện lọc và xóa lọc; ẩn hết thì có thông báo “Không có ghế để hiển thị” |
| Reset View | Nút ⟲ đưa sơ đồ về góc nhìn mặc định bằng hiệu ứng 320 ms, **không** xóa bộ lọc hay ghế đã chọn |
| Bottom Sheet | Thu gọn: danh sách mã ghế + tổng tiền + nút Tiếp tục. Mở rộng: danh sách ghế đã chọn (cuộn được), nút X để bỏ, chạm một dòng để **định vị** ghế trên sơ đồ |
| Đồng bộ hai chiều | Canvas và Bottom Sheet cùng quan sát một `SeatViewModel` |
| Xoay màn hình | Giữ ghế đã chọn, bộ lọc, trạng thái sheet, **mức zoom và vị trí sơ đồ**; có layout riêng cho màn hình ngang |

Quy tắc chọn ghế: ghế đã đặt và ghế thuộc loại đang bị ẩn không chọn được (có Toast giải thích); tối đa 8 ghế một lần; ghế đang chọn luôn bỏ chọn được, kể cả khi loại ghế của nó vừa bị ẩn.

## 2. Hướng dẫn chạy

Yêu cầu: Android Studio (bản mới, có sẵn JDK 17), Android SDK 36. Thiết bị/emulator Android 7.0 (API 24) trở lên.

1. `git clone` repository rồi mở thư mục `CineSeat` bằng Android Studio (**File › Open**).
2. Chờ Gradle sync xong, chọn thiết bị và bấm **Run ▶**.

Dòng lệnh:

```bash
./gradlew assembleDebug        # build APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew test                 # chạy 21 unit test (JVM, không cần emulator)
```

Trên emulator: giữ **Ctrl** và kéo chuột để giả lập thao tác chụm hai ngón; **Ctrl + ←/→** (hoặc nút xoay trên thanh công cụ) để xoay màn hình.

## 3. Kiến trúc mã nguồn

```
app/src/main/java/com/example/cineseat/
├── model/                     Dữ liệu – Java thuần, không phụ thuộc Android
│   ├── SeatType               NORMAL / VIP / COUPLE: tên, nhãn khu, giá
│   ├── SeatStatus             AVAILABLE / BOOKED
│   ├── Seat                   id, hàng, loại, trạng thái, hình chữ nhật (tọa độ bản đồ)
│   ├── ZoneLabel              nhãn khu và vị trí
│   ├── CinemaHall             danh sách ghế + nhãn (bất biến), hit-test findSeatAt()
│   └── MockData               sinh sơ đồ 161 ghế
├── SeatViewModel              Trạng thái: ghế đã chọn, loại ghế bị ẩn (SavedStateHandle)
├── MainActivity               Nối View ↔ ViewModel: bảng chú thích, bộ lọc, bottom sheet
└── ui/
    ├── Viewport               Phép biến đổi bản đồ ↔ màn hình, giới hạn pan/zoom (Java thuần)
    ├── SeatMapView            Lớp vẽ: một Canvas, nhận cử chỉ, không giữ trạng thái nghiệp vụ
    └── SelectedSeatAdapter    Danh sách ghế đã chọn trong bottom sheet (RecyclerView)

app/src/main/res/layout/        activity_main = part_controls + part_map + part_sheet
app/src/main/res/layout-land/   cùng các phần đó, sắp xếp 2 cột cho màn hình ngang
```

Luồng dữ liệu một chiều:

```mermaid
flowchart LR
  A[SeatMapView] -- "chạm ghế / lọc" --> M[MainActivity]
  B[SelectedSeatAdapter] -- "bấm X" --> M
  M -- "sự kiện" --> VM["SeatViewModel<br/>(nguồn sự thật duy nhất)"]
  VM -- "LiveData: setSelectedIds / setVisibleTypes / submit" --> A
  VM -- "LiveData" --> B
```

`SeatMapView` chỉ báo “ghế nào vừa bị chạm” qua `OnSeatTapListener`; việc có được chọn hay không do `SeatViewModel.evaluate()` quyết định (hàm thuần, có unit test). Nhờ vậy dữ liệu, trạng thái và lớp vẽ tách biệt.

## 4. Cách tổ chức dữ liệu

- Mọi kích thước của sơ đồ tính bằng **đơn vị bản đồ (world units)**, độc lập với màn hình: sơ đồ rộng 348 (gồm lề 8 mỗi bên), ghế thường/VIP 20×20, ghế đôi 44×20, khoảng cách 4.
- `MockData` sinh 13 hàng: A–C ghế thường, D–K ghế VIP, L–M ghế đôi. Ghế đánh số từ phải sang trái như rạp thật; ghế đôi có mã như `M4,M3`. Ghế đã đặt sinh bằng một hàm băm cố định theo (hàng, cột), dày hơn ở vùng giữa rạp, nên mỗi lần chạy cho cùng một sơ đồ.
- `CinemaHall` và `Seat` là **bất biến**. Trạng thái “đang chọn” **không** nằm trong `Seat`, mà là tập mã ghế trong ViewModel, nên bỏ chọn sẽ trả ghế về đúng trạng thái gốc.
- `SeatViewModel` lưu `ArrayList<String>` mã ghế đã chọn (giữ thứ tự chọn) và `ArrayList<String>` tên loại ghế bị ẩn, đều trong `SavedStateHandle`.
- Màu ghế nằm trong `res/values/colors.xml`, dùng chung cho Canvas và bảng chú thích.

## 5. Công thức chuyển đổi tọa độ

`Viewport` giữ tỷ lệ `scale` và độ dịch `(tx, ty)`:

```
bản đồ → màn hình:   sx = wx · scale + tx          sy = wy · scale + ty
màn hình → bản đồ:   wx = (sx − tx) / scale        wy = (sy − ty) / scale
```

Trong `onDraw`: `canvas.translate(tx, ty); canvas.scale(scale, scale);` rồi vẽ mọi thứ bằng tọa độ bản đồ.

- **Góc nhìn mặc định:** `fitScale = min(viewW / contentW, viewH / contentH)`, căn giữa: `tx = (viewW − contentW·fitScale) / 2` (tương tự với `ty`).
- **Zoom quanh tâm (fx, fy):** `scale' = clamp(scale · factor, fitScale·1, fitScale·4)`, `f = scale' / scale`, khi đó `tx' = fx − (fx − tx)·f` và `ty' = fy − (fy − ty)·f`. Điểm bản đồ nằm dưới hai ngón tay không đổi vị trí trên màn hình. Nếu hai ngón vừa chụm vừa di chuyển, sơ đồ được kéo theo độ dời của tâm trước khi zoom.
- **Giới hạn pan:** với `overflow = viewW − contentW·scale`, ta có `tx ∈ [min(0, overflow), max(0, overflow)]` (tương tự với `ty`). Khi sơ đồ nhỏ hơn view thì nó luôn nằm trọn trong view; khi lớn hơn thì mép sơ đồ không thể lọt vào trong view.
- **Định vị ghế:** `tx = viewW/2 − cx·scale`, `ty = viewH/2 − cy·scale`, sau đó áp giới hạn pan.
- **Reset View / định vị có hiệu ứng:** `ValueAnimator` nội suy tuyến tính `(scale, tx, ty)` giữa góc nhìn hiện tại và góc nhìn đích, với `DecelerateInterpolator`.

## 6. Phương pháp hit-testing

1. `GestureDetector.onSingleTapUp` lấy điểm chạm `(sx, sy)` trên màn hình.
2. Đổi sang tọa độ bản đồ: `wx = (sx − tx)/scale`, `wy = (sy − ty)/scale`. Vì luôn đi qua phép biến đổi ngược của chính `Viewport` dùng để vẽ, kết quả **đúng ở mọi mức zoom và vị trí pan**.
3. `CinemaHall.findSeatAt(wx, wy, slop)` duyệt các ghế:
   - điểm nằm trong hình chữ nhật của ghế thì trả về ghế đó ngay;
   - nếu không, chọn ghế có khoảng cách tới mép nhỏ nhất trong phạm vi `slop`. Khoảng cách là `hypot(dx, dy)`, với `dx`, `dy` là phần nằm ngoài hình chữ nhật.
4. `slop = 8dp / scale`: vùng nới luôn là 8dp **trên màn hình** dù đang zoom bao nhiêu. Nhờ đó chạm vào khe giữa hai ghế hoặc sát mép ngoài sơ đồ vẫn trúng ghế gần nhất, và chạm vào khoảng trống thì không trúng ghế nào.

Kiểm chứng: `HitTestAfterTransformTest` zoom 3× rồi pan, sau đó chạm vào tâm G7 và sát mép G7 (trong khe với G8). Cả hai lần đều trả về G7.

Duyệt tuyến tính O(n) với n = 161 chỉ chạy một lần mỗi lần chạm, nên đủ nhanh. Với hàng nghìn ghế thì có thể chia lưới theo hàng.

## 7. Quản lý trạng thái

| Trạng thái | Lưu ở đâu | Khi xoay màn hình / hệ thống huỷ tiến trình |
|---|---|---|
| Ghế đã chọn | `SeatViewModel` → `SavedStateHandle` (`selected_ids`) | Giữ nguyên |
| Loại ghế bị ẩn (bộ lọc) | `SeatViewModel` → `SavedStateHandle` (`hidden_types`) | Giữ nguyên |
| Mức zoom + điểm ở giữa sơ đồ | `SeatMapView.onSaveInstanceState` | Khôi phục bằng `Viewport.centerOn()` sau khi đo lại kích thước |
| Bottom sheet thu gọn/mở rộng | `BottomSheetBehavior` (CoordinatorLayout tự lưu) | Giữ nguyên |
| Dữ liệu phòng chiếu | `SeatViewModel.hall` (bất biến) | ViewModel sống qua xoay màn hình |

- Mọi thay đổi đều tạo `ArrayList` mới rồi `setValue`, không sửa danh sách đang được quan sát. `MainActivity` quan sát hai LiveData, rồi đẩy kết quả vào `SeatMapView` (vẽ lại) và `SelectedSeatAdapter` (danh sách).
- Bộ lọc chỉ làm mờ ghế, **không xóa** ghế đang chọn. Reset View chỉ đổi `Viewport`. Hai thao tác này không ảnh hưởng nhau, và bottom sheet luôn hiển thị đúng danh sách sau khi lọc hoặc reset.
- Khi view đổi kích thước (xoay màn hình, bottom sheet đo xong chiều cao), `SeatMapView` giữ lại mức zoom và điểm bản đồ đang ở giữa thay vì reset góc nhìn.

## 8. Tối ưu hiệu năng

- **Không cấp phát trong `onDraw`.** Mọi `Paint`, `Path`, `RectF`, `RadialGradient` được tạo trong constructor hoặc `setHall()`. Hình chữ nhật của 161 ghế dựng sẵn một lần (`seatRects`). Vòng lặp dùng chỉ số (không tạo Iterator), kiểm tra “đang chọn” bằng `HashSet.contains`.
- **Vẽ lại khi cần:** chỉ gọi `invalidate()` khi có cử chỉ, hiệu ứng đang chạy, hoặc dữ liệu/bộ lọc thay đổi.
- **Một phép biến đổi Canvas** (`translate` + `scale`) cho cả sơ đồ, thay vì tính lại tọa độ từng ghế.
- **Một `ValueAnimator` dùng lại** cho cả Reset View lẫn định vị; chạm vào sơ đồ thì hiệu ứng dừng ngay.
- Màu đọc từ resource một lần trong constructor. Danh sách ghế đã chọn có tối đa 8 dòng nên dùng `notifyDataSetChanged`.
- Logic tính toán (`Viewport`, `CinemaHall`, quy tắc chọn ghế) là Java thuần, có **21 unit test** chạy trên JVM.

## 9. Nhật ký sử dụng AI Agent

**AI Agent sử dụng:** Claude Code (mô hình Claude Opus 5.5 của Anthropic), chạy trong terminal, có quyền đọc/ghi file của dự án, chạy Gradle và git.

| # | Nhiệm vụ giao cho Agent | Kết quả của Agent | Lỗi / hạn chế | Sinh viên kiểm tra, điều chỉnh |
|---|---|---|---|---|
| 1 | Vẽ mockup giao diện trước khi code | Mockup HTML tương tác (dọc, zoom, mở rộng sheet, không có kết quả, ngang) | Bản đầu quá phức tạp so với ảnh tham khảo; font và icon chưa giống | Yêu cầu làm đơn giản đúng như ảnh, đổi font Open Sans, bộ icon Phosphor, bộ lọc kiểu tick đơn giản; yêu cầu Agent rà lại xem bản đơn giản có vi phạm đề không, rồi duyệt 4 chỗ sửa |
| 2 | Pan, pinch-zoom có giới hạn | Tách `Viewport` (Java thuần) + `ViewportTest` | Agent không kiểm tra được cử chỉ thật | Tự thử kéo/zoom trên emulator (Ctrl + kéo) |
| 3 | Chạm chọn ghế | `onSingleTapUp`, `HitTestAfterTransformTest` | — | Sinh viên viết `SeatViewModel` (quy tắc chọn ghế, `SavedStateHandle`) và `SeatViewModelTest`; Agent nối hit-test vào ViewModel |
| 4 | Bảng chú thích + bộ lọc + Reset View | Layout, `colors.xml`, `ValueAnimator` reset | Màu khai báo trùng ở 2 nơi (đã gom vào `colors.xml`); dùng `new Locale(...)` đã deprecated | Đọc cảnh báo khi build, yêu cầu sửa sang `Locale.forLanguageTag` |
| 5 | Bottom sheet | `part_sheet`, `SelectedSeatAdapter`, định vị ghế (`Viewport.centerOn`) | Ban đầu xoay màn hình làm mất mức zoom | Đối chiếu danh mục kiểm tra của đề, yêu cầu giữ cả zoom/vị trí khi xoay |
| 6 | Màn hình ngang + README | `layout-land`, tách layout thành các phần dùng chung, README | — | Đọc lại README, đối chiếu với mã nguồn |

**Cách kiểm tra kết quả của AI:**
- Mỗi bước đều build (`assembleDebug`) và chạy toàn bộ unit test trước khi commit. Kết quả cuối: 21/21 test qua.
- Các phần toán học (phép biến đổi, zoom quanh tâm, giới hạn pan, hit-test sau pan/zoom, giữ góc nhìn khi xoay) đều có unit test.
- Cử chỉ, giao diện, xoay màn hình được thử thủ công trên emulator và quay lại trong video.
- Đọc và hiểu toàn bộ mã trước khi commit; mỗi commit tương ứng một bước, thông điệp mô tả rõ thay đổi.
