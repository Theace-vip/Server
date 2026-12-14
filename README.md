# BT01 – Kho hàng Producer–Consumer qua mạng (nhóm 05)

Project NetBeans (Java Application, Ant). Ngôn ngữ Java, giao diện console.
Máy chạy cần JDK 17 trở lên.

| Tham số | Giá trị |
|---|---|
| Mã nhóm | 05 |
| Dòng chào | `[G05] KhoHang Producer-Consumer` |
| Cổng TCP | 7005 |
| Cổng UDP | 8005 |
| Sức chứa kho N | 3 ô |

## 1. Mở project trong NetBeans

1. NetBeans > **File > Open Project**.
2. Chọn thư mục `NHOM05_BT01` (thư mục có `build.xml` và `nbproject`).
3. Bấm **Open Project**.

Nếu NetBeans báo thiếu `nbproject/build-impl.xml`: đóng project rồi mở lại, NetBeans tự tạo lại file này.
Project dùng `build.xml` riêng nên vẫn build và chạy bình thường.

## 2. Các lớp trong `src/bt01`

| Lớp | Việc nó làm |
|---|---|
| `CauHinh` | Tham số nhóm: cổng, N, dòng chào |
| `Kho` | Kho đồng bộ: `synchronized` + `wait()`/`notifyAll()` |
| `KhoArrayBlockingQueue` | Kho cùng chức năng, cài bằng `ArrayBlockingQueue` (nâng cao) |
| `KhoKhongAnToan` | Kho cố ý sai, chỉ dùng cho bước demo 6 |
| `IKho` | Giao diện chung của 3 kiểu kho |
| `ThongKe` | Đếm PUT, GET, tồn kho, mã trùng, mã mất |
| `KhoServer` | Server đa tuyến, gửi UDP cho Monitor, in thống kê |
| `TuyenPhucVu` | Một tuyến phục vụ một client (PUT/GET/STATUS/QUIT/MONITOR) |
| `ProducerClient` | Client Producer |
| `ConsumerClient` | Client Consumer |
| `MonitorClient` | Client Monitor (biểu đồ kho, báo mất tín hiệu) |
| `SoSanhKho` | So sánh `Kho` với `ArrayBlockingQueue` |

## 3. Cách chạy

### Cách A: trong NetBeans

Chuột phải project > **Properties** > **Run** > **Arguments**: điền tham số cho chương trình.
Main class mặc định là `bt01.KhoServer`.

Muốn chạy nhanh từng vai trò thì chuột phải chọn lớp (`ProducerClient`, `ConsumerClient`,
`MonitorClient`) > **Run File**. Sau đó sửa tham số trong **Properties > Run > Arguments**.

### Cách B: dòng lệnh (Ant)

```text
ant compile
ant run                 # server, SAFE_MODE = true
ant run-unsafe          # server, SAFE_MODE = false (chỉ để minh họa lỗi)
ant run-queue           # server, kho ArrayBlockingQueue
ant run-producer        # sửa tham số trong build.xml hoặc -Dproducer.args="..."
ant run-consumer
ant run-monitor
ant run-sosanh
```

### Cách C: dòng lệnh (javac/java)

```text
javac -encoding UTF-8 -d build/classes src/bt01/*.java

java -cp build/classes bt01.KhoServer
java -cp build/classes bt01.ProducerClient <ip-server> P1
java -cp build/classes bt01.ConsumerClient <ip-server> C1
java -cp build/classes bt01.MonitorClient <ip-server> 8005
java -cp build/classes bt01.SoSanhKho
```

Tham số thứ ba của Producer/Consumer là số lần gửi/lấy. Bỏ trống thì chạy mãi.

Trên Windows, nếu chữ tiếng Việt bị lỗi trong `cmd`, chạy `chcp 65001` trước.

## 4. Giao thức

Mỗi lệnh và phản hồi là một chuỗi `writeUTF()`/`readUTF()`.

| Lệnh | Phản hồi |
|---|---|
| `PUT <mã>` | `OK PUT <mã> kho=<k>/<N>` |
| `GET` | `OK GET <mã> kho=<k>/<N>` |
| `STATUS` | `KHO <k>/<N> [danh sách mã]` |
| `STATUS STATS` | Báo cáo thống kê đầy đủ |
| `MONITOR <cổng UDP>` | `OK MONITOR <ip>:<cổng>` |
| `QUIT` | `BYE` |

Khi kết nối, server gửi ngay dòng chào `[G05] KhoHang Producer-Consumer`.
Lệnh sai (rỗng, thiếu mã hàng, thừa tham số, cổng UDP sai) được trả `ERR ...`
và phiên vẫn tiếp tục.

## 5. Kịch bản demo

**Bước 0 – Kiểm tra mạng.** Trên mỗi máy chạy `ipconfig`, rồi `ping <ip-server>` và
`tracert <ip-server>`. Ghi lại IP máy S và IP từng máy client. Client phải dùng IP mà
máy server thấy được, không dùng `127.0.0.1`.

**Bước 1 – Máy S chạy server.**

```text
java -cp build/classes bt01.KhoServer
```

Thấy dòng `[G05] KhoHang Producer-Consumer`, `N = 3`, cổng TCP 7005.

**Bước 2 – Client chạy trên máy riêng.** C1 là Producer, C2 là Consumer. C3, C4 thêm vai trò.

```text
java -cp build/classes bt01.ProducerClient <ip-server> P1
java -cp build/classes bt01.ConsumerClient <ip-server> C1
```

Log server ghi `Tuyen-01 ... ip=...`. Hàng đi từ máy Producer sang máy Consumer.

**Bước 3 – Chỉ ra lúc kho đầy và lúc kho trống.** Chỉ chạy Producer: kho đầy 3/3,
log có `Tuyen-xx chờ – kho đầy (3/3) ip=...`. Chỉ chạy Consumer: log có
`Tuyen-xx chờ – kho trống (0/3) ip=...`.

**Bước 4 – Tắt Consumer 10 giây.** Producer bị chặn khi kho đầy. Chạy lại Consumer thì
Producer tiếp tục.

**Bước 5 – Dừng hệ thống.** Gõ `stop` ở console server (hoặc `stats` để xem trước).
Server in tổng PUT, tổng GET, tồn kho, kết quả kiểm tra `PUT = GET + tồn kho`,
mã bị lấy trùng, mã bị mất. Khi dừng, server đóng các kết nối client để tiến trình thoát hẳn.

**Bước 6 – Chạy với `SAFE_MODE = false`.**

```text
java -cp build/classes bt01.KhoServer --unsafe
```

Cho tất cả client chạy cùng lúc. Báo cáo hiện `SAI`, có mã bị mất (và có thể có mã bị lấy trùng).
Đây là chế độ cố ý sai để so sánh, không dùng khi demo đúng.

## 6. Monitor (phần nâng cao)

```text
java -cp build/classes bt01.MonitorClient <ip-server> 8005
```

- Monitor đăng ký qua TCP bằng lệnh `MONITOR 8005`.
- Server lấy IP từ kết nối TCP đó, mỗi giây gửi gói UDP `KHO k/3` tới cổng đó.
- Monitor vẽ biểu đồ: `KHO [##.] 2/3`.
- Quá 3 giây không nhận gói, Monitor in `MẤT TÍN HIỆU`.

Nếu chạy Monitor trên cùng máy với Server, dùng cổng UDP khác (ví dụ 8015) vì server
đang dùng 8005.

## 7. So sánh `Kho` với `ArrayBlockingQueue`

```text
java -cp build/classes bt01.SoSanhKho
```

Chương trình chạy 2 Producer và 2 Consumer trên từng kiểu kho, in kết quả và số dòng
mã nguồn của hai lớp. `ArrayBlockingQueue` ngắn hơn vì không phải tự viết
`synchronized`, `wait()`, `notifyAll()`.

## 8. Ghi chú kỹ thuật

- `Kho` kiểm tra điều kiện trong vòng `while`, không dùng `if`, vì sau khi được đánh thức
  tuyến khác có thể đã lấy hoặc thêm hàng trước.
- Dùng `notifyAll()` vì kho có cả Producer và Consumer cùng chờ. `notify()` chỉ đánh thức
  một tuyến, có thể đánh thức nhầm loại tuyến và làm cả hai bên cùng chờ.
- Consumer ngắt kết nối khi tuyến đang chờ hàng: tuyến vẫn nhận hàng khi có hàng vào kho,
  gửi thất bại, sau đó trả hàng lại kho bằng `traLai()` và đóng tuyến.
  `traLai()` không bao giờ làm mất hàng, kể cả khi tuyến bị dừng.
- `GET` chỉ được tính vào thống kê sau khi gửi phản hồi thành công.
- Đăng ký Monitor được xóa khi kết nối TCP của Monitor đóng, server không gửi UDP cho
  Monitor đã ngắt.
- Ghi chú về TCP: nếu client đóng kết nối mà server chưa thấy, lần ghi đầu tiên vẫn có thể
  thành công. Khi đó hàng được tính là đã giao. Server trả hàng lại kho khi lần ghi báo lỗi.
