# BT01 – Kho hàng Producer–Consumer qua mạng (nhóm 05)

Project NetBeans (Java Application, Ant). Ngôn ngữ Java, giao diện **Java Swing**.
Máy chạy cần JDK 17 trở lên.

| Tham số | Giá trị |
|---|---|
| Mã nhóm | 05 |
| Dòng chào | `[G05] KhoHang Producer-Consumer` |
| Cổng TCP | 7005 |
| Cổng UDP | 8005 |
| Sức chứa kho N | 3 ô |

Thành viên và phần phụ trách:

| Thành viên | GitHub | Phần phụ trách |
|---|---|---|
| Theace-vip | [Theace-vip](https://github.com/Theace-vip) | Khung project, kho, Producer/Consumer, Monitor, R6 (xử lý lỗi mạng) |
| Mai Quốc Lợi | [MaiQuocLoi4788](https://github.com/MaiQuocLoi4788) | R4 (nhật ký phiên), R5 (giao thức UTF-8 từng dòng) |
| quoctri_4548 | [htltri9-byte](https://github.com/htltri9-byte) | R2 (hiển thị trạng thái SAFE_MODE), R3 (cấu hình địa chỉ và cổng server) |

Lịch sử commit trên nhánh `main` giữ nguyên tác giả của từng người.

## 1. Mở project trong NetBeans

1. NetBeans > **File > Open Project**.
2. Chọn thư mục project có `build.xml` và `nbproject/project.xml`.
3. Bấm **Open Project**.
4. Bấm **Run Project (F6)**. Cửa sổ chính của chương trình mở ra.

Nếu nút **Open Project** bị mờ và ô **Project Name** trống: đang chọn sai thư mục,
hoặc thư mục thiếu `nbproject/project.xml`. Phải chọn đúng thư mục có tệp đó.

Nếu NetBeans báo thiếu `nbproject/build-impl.xml`: đóng project rồi mở lại, NetBeans tự tạo lại file này.
Project dùng `build.xml` riêng nên vẫn build và chạy bình thường.

## 2. Cấu trúc thư mục

Mỗi thư mục làm một việc riêng:

| Thư mục | Việc của thư mục |
|---|---|
| `src/bt01/ui` | Giao diện Swing: cửa sổ chính, cửa sổ Server, Producer, Consumer, Monitor, trang so sánh |
| `src/bt01/server` | Server đa tuyến và tuyến phục vụ một client |
| `src/bt01/client` | Client Producer, Consumer, Monitor và phần so sánh kho |
| `src/bt01/kho` | Các kiểu kho: tự viết, `ArrayBlockingQueue`, bản cố ý sai |
| `src/bt01/chung` | Tham số nhóm, cấu hình mạng, giao thức, nhật ký, thống kê |

Các lớp chính:

| Lớp | Việc nó làm |
|---|---|
| `ui.UngDungUI` | Cửa sổ chính, chứa 5 thẻ. Đây là lớp chạy mặc định |
| `ui.ManHinhServer` | Nút bật/dừng server, hình kho, thống kê, nhật ký |
| `ui.ManHinhClient` | Cửa sổ Producer và Consumer (cùng bố cục) |
| `ui.ManHinhMonitor` | Theo dõi kho qua UDP và báo mất tín hiệu |
| `ui.ManHinhSoSanh` | Chạy phép so sánh hai kiểu kho |
| `ui.BangKho` | Vẽ kho thành N ô |
| `server.KhoServer` | Server đa tuyến, gửi UDP cho Monitor, in thống kê |
| `server.TuyenPhucVu` | Một tuyến phục vụ một client (PUT/GET/STATUS/QUIT/MONITOR) |
| `client.PhienProducer` | Một phiên Producer, bật và dừng được từ giao diện |
| `client.PhienConsumer` | Một phiên Consumer |
| `client.PhienMonitor` | Một phiên Monitor |
| `client.ProducerClient`, `ConsumerClient`, `MonitorClient` | Bản chạy ở console, vẫn dùng được |
| `client.SoSanhKho` | So sánh `Kho` với `ArrayBlockingQueue` |
| `kho.Kho` | Kho đồng bộ: `synchronized` + `wait()`/`notifyAll()` |
| `kho.KhoArrayBlockingQueue` | Kho cùng chức năng, cài bằng `ArrayBlockingQueue` |
| `kho.KhoKhongAnToan` | Kho cố ý sai, chỉ dùng cho bước demo 6 |
| `chung.CauHinh` | Tham số nhóm: cổng, N, dòng chào, `SAFE_MODE` |
| `chung.CauHinhMang` | Client nhận địa chỉ server và cổng |
| `chung.GiaoThuc` | Gửi và nhận một dòng UTF-8 |
| `chung.NhatKy` | Nhật ký có giờ; giao diện đăng ký để nhận từng dòng |
| `chung.ThongKe` | Đếm PUT, GET, tồn kho, mã trùng, mã mất |

## 3. Cách chạy

### Cách A: giao diện (khuyên dùng khi demo)

```text
ant run
```

hoặc:

```text
javac -encoding UTF-8 -d build/classes -sourcepath src src/bt01/ui/UngDungUI.java
java -cp build/classes bt01.ui.UngDungUI
```

Cửa sổ có 5 thẻ:

1. **Server**: chọn kiểu kho, chọn N, bấm **Bắt đầu server**. Hình kho, số PUT, số GET,
   tồn kho và nhật ký cập nhật ngay. Bấm **Dừng server** khi xong.
2. **Producer**: nhập máy server, cổng, tên, số lần (0 = không giới hạn), bấm **Bắt đầu gửi hàng**.
3. **Consumer**: như thẻ Producer, bấm **Bắt đầu lấy hàng**.
4. **Monitor**: nhập cổng UDP nhận (chạy cùng máy với Server thì dùng 8015), bấm **Bắt đầu theo dõi**.
5. **So sánh kho**: bấm **Chạy so sánh**.

Chạy nhiều vai trò cùng lúc: bấm **Bắt đầu** ở thẻ Server, Producer, Consumer, Monitor.
Mỗi thẻ chạy độc lập nên một vai trò dừng không ảnh hưởng vai trò khác.

Chạy client ở máy khác: mở cùng chương trình, chỉ dùng thẻ Producer, Consumer hoặc Monitor,
nhập IP của máy Server vào ô **Máy server**.

### Cách B: dòng lệnh (Ant)

```text
ant compile
ant run                 # giao diện chính
ant run-server          # server ở console, SAFE_MODE = true
ant run-unsafe          # server ở console, SAFE_MODE = false (chỉ để minh họa lỗi)
ant run-queue           # server ở console, kho ArrayBlockingQueue
ant run-producer        # Producer ở console
ant run-consumer
ant run-monitor
ant run-sosanh
```

### Cách C: dòng lệnh (javac/java)

```text
javac -encoding UTF-8 -d build/classes -sourcepath src src/bt01/ui/UngDungUI.java
javac -encoding UTF-8 -d build/classes -sourcepath src src/bt01/server/KhoServer.java

java -cp build/classes bt01.ui.UngDungUI
java -cp build/classes bt01.server.KhoServer
java -cp build/classes bt01.client.ProducerClient <ip-server> P1
java -cp build/classes bt01.client.ConsumerClient <ip-server> C1
java -cp build/classes bt01.client.MonitorClient <ip-server> 8005
java -cp build/classes bt01.client.SoSanhKho
```

Tham số thứ ba của Producer/Consumer là số lần gửi/lấy. Bỏ trống thì chạy mãi.

### Cách D: tệp cấu hình hoặc tham số (R3)

Client console nhận địa chỉ server theo các cách dưới đây. Thứ tự ưu tiên:
`--host`/`--port` > tệp cấu hình > tham số vị trí. Nếu không chỉ định, dùng `127.0.0.1:7005`.
Khi đã có `--host` hoặc tệp cấu hình, tham số vị trí đầu tiên là tên client.

```text
# 1) Tham số dòng lệnh
java -cp build/classes bt01.client.ProducerClient --host 192.168.1.20 --port 7005 P1
java -cp build/classes bt01.client.ConsumerClient --host ten-may-chu --port 7005 C1
java -cp build/classes bt01.client.MonitorClient --host 192.168.1.20 --udp 8005

# 2) Tệp cấu hình: chỉ định bằng --config
java -cp build/classes bt01.client.ProducerClient --config cau-hinh.properties P1
java -cp build/classes bt01.client.ConsumerClient --config D:/cfg/may-c2.properties C1

# 3) Tham số vị trí cũ
java -cp build/classes bt01.client.ConsumerClient 192.168.1.20 C1
```

Nội dung tệp `cau-hinh.properties` (có sẵn trong project):

```properties
may.chu=127.0.0.1
cong=7005
```

Máy client đổi `may.chu` thành IP (hoặc tên máy) của máy Server S. Tệp phải có khóa `may.chu`.
Cổng UDP của Monitor đặt bằng `cong.udp` trong tệp hoặc `--udp` trên dòng lệnh.
Với Monitor, số đầu tiên còn lại sau các tuỳ chọn là cổng UDP nhận (mặc định là 8005).
Tham số sai (cổng không phải số, thiếu giá trị, thiếu tệp) in thông báo lỗi và hướng dẫn.
Gõ `--help` để xem hướng dẫn.

Client in IP đã phân giải và IP cục bộ ngay sau khi kết nối.

Trên Windows, nếu chữ tiếng Việt bị lỗi trong `cmd`, chạy `chcp 65001` trước.

## 4. Nhật ký (R4) và giao thức (R5)

Server ghi ra nhật ký ngày giờ đến mili giây, tên luồng thực tế, IP, tên máy
và cổng TCP nguồn của client cho từng phiên. Nếu DNS không phân giải ngược được,
`getHostName()` có thể trả lại IP. Log gửi UDP ghi thêm cổng UDP đích.
Mỗi client in IP cục bộ của socket và IP server đã phân giải khi kết nối.
Khi demo, lưu log có ít nhất hai IP client khác nhau thuộc mạng khác S
(hoặc IP VPN). Hai cổng khác nhau trên cùng IP chưa đủ.

TCP 7005 dùng UTF-8 chuẩn. Mỗi lệnh và phản hồi kết thúc bằng LF (0x0A).
Bên nhận cũng đọc được CRLF. Biên dịch lại cả server và client trước khi chạy.
Tên lệnh không phân biệt hoa thường. Mã hàng là một từ, không có khoảng trắng.
Client chờ phản hồi trước khi gửi lệnh tiếp theo. PUT chờ khi kho đầy, GET chờ khi kho rỗng.
QUIT hợp lệ đóng phiên sau BYE.
UDP gửi một chuỗi UTF-8 `KHO <k>/<N>` mỗi gói, không thêm LF.

| Lệnh | Phản hồi |
|---|---|
| `PUT <mã>` | `OK PUT <mã> kho=<k>/<N>` |
| `GET` | `OK GET <mã> kho=<k>/<N>` |
| `STATUS` | `KHO <k>/<N> [danh sách mã]` |
| `STATUS STATS` | `STATS <báo cáo>` trên một dòng, các mục cách nhau bằng dấu gạch đứng |
| `MONITOR <cổng UDP>` | `OK MONITOR <ip>:<cổng>` |
| `QUIT` | `BYE` |

Khi kết nối, server gửi ngay dòng chào `[G05] KhoHang Producer-Consumer`.
Lỗi có dạng `ERR <mã> <mô tả>`. Client có thể gửi tiếp lệnh trong cùng phiên.

| Mã | Ý nghĩa | Ví dụ |
|---|---|---|
| 400 | Lệnh rỗng hoặc sai tham số | `GET x`, `STATUS sai`, `QUIT x` |
| 404 | Không có lệnh này | `ABC` |
| 422 | Cổng UDP không phải số nguyên từ 1 đến 65535 | `MONITOR 0` |
| 503 | Server không mở được UDP | Đăng ký khi UDP 8005 bị chiếm |

## 5. Kịch bản demo

**Bước 0 – Kiểm tra mạng.** Trên mỗi máy chạy `ipconfig`, rồi `ping <ip-server>` và
`tracert <ip-server>`. Ghi lại IP máy S và IP từng máy client. Client phải dùng IP mà
máy server thấy được, không dùng `127.0.0.1`.

**Bước 1 – Máy S mở chương trình và bật server.** Thẻ **Server**, bấm **Bắt đầu server**.
Thấy dòng `[G05] KhoHang Producer-Consumer`, `N = 3`, cổng TCP 7005 và trạng thái
`Đang chạy – lắng nghe cổng TCP 7005`.

**Bước 2 – Client chạy trên máy riêng.** C1 là Producer, C2 là Consumer.
Mở chương trình trên mỗi máy, nhập IP máy S, bấm **Bắt đầu gửi hàng** và **Bắt đầu lấy hàng**.
Nhật ký server ghi `Tuyen-01 ... ip=...`. Hàng đi từ máy Producer sang máy Consumer.

**Bước 3 – Chỉ ra lúc kho đầy và lúc kho trống.** Chỉ bấm Producer: hình kho đầy 3 ô,
nhật ký có `Tuyen-xx chờ – kho đầy (3/3) ip=...`. Chỉ bấm Consumer: nhật ký có
`Tuyen-xx chờ – kho trống (0/3) ip=...`.

**Bước 4 – Tắt Consumer 10 giây.** Bấm **Dừng** ở thẻ Consumer. Producer bị chặn khi kho đầy.
Bấm **Bắt đầu lấy hàng** lại thì Producer tiếp tục.

**Bước 5 – Dừng hệ thống.** Bấm **Xem thống kê** rồi **Dừng server**.
Server in tổng PUT, tổng GET, tồn kho, kết quả kiểm tra `PUT = GET + tồn kho`,
mã bị lấy trùng, mã bị mất. Khi dừng, server đóng các kết nối client.

**Bước 6 – Chạy với `SAFE_MODE = false`.** Chọn kiểu kho **Không an toàn (demo lỗi)**
rồi bấm **Bắt đầu server**. Nhật ký in
`SAFE_MODE : false (TẮT cơ chế đồng bộ – chỉ để minh họa lỗi)`.
Cho tất cả client chạy cùng lúc. Bước 5 cho thấy `SAI`, có mã bị mất
(và có thể có mã bị lấy trùng). Đây là chế độ cố ý sai để so sánh, không dùng khi demo đúng.

Bản console của bước 6: `ant run-unsafe`.

## 6. Monitor (phần nâng cao)

Thẻ **Monitor**: nhập máy server, cổng TCP 7005, cổng UDP nhận, bấm **Bắt đầu theo dõi**.

- Monitor đăng ký qua TCP bằng lệnh `MONITOR <cổng UDP>`.
- Server lấy IP từ kết nối TCP đó, mỗi giây gửi gói UDP `KHO k/3` tới cổng đó.
- Monitor vẽ kho theo thời gian thực và ghi `Kho k/N`.
- Quá 3 giây không nhận gói, Monitor ghi `MẤT TÍN HIỆU` màu đỏ.

Nếu chạy Monitor trên cùng máy với Server, dùng cổng UDP khác (ví dụ 8015) vì server
đang dùng 8005.

## 7. So sánh `Kho` với `ArrayBlockingQueue`

Thẻ **So sánh kho**, bấm **Chạy so sánh**.

```text
java -cp build/classes bt01.client.SoSanhKho
```

Chương trình chạy 2 Producer và 2 Consumer trên từng kiểu kho, in kết quả và số dòng
mã nguồn của hai lớp. `ArrayBlockingQueue` ngắn hơn vì không phải tự viết
`synchronized`, `wait()`, `notifyAll()`.

## 8. R6 – Xử lý lỗi mạng

Mọi mốc thời gian nằm trong `chung/CauHinh.java`.

| Việc | Giá trị | Hằng số |
|---|---|---|
| Client chờ mở kết nối TCP | 5 giây | `THOI_GIAN_KET_NOI_MS` |
| Client chờ dòng chào | 5 giây | `THOI_GIAN_CHO_CHAO_MS` |
| Server đóng phiên không gửi lệnh | 120 giây | `THOI_GIAN_CHO_LENH_MS` |
| Số lần client tự kết nối lại | 5 lần | `SO_LAN_KET_NOI_LAI` |
| Nghỉ giữa hai lần kết nối lại | 2 giây | `NGHI_KET_NOI_LAI_MS` |
| Tuyến kiểm tra client khi đang chờ kho | 3 giây một lần | `THOI_GIAN_KIEM_TRA_KET_NOI_MS` |
| Monitor chờ mỗi gói UDP (`setSoTimeout`) | 500 ms | `THOI_GIAN_CHO_UDP_MS` |

### 8.1. Phía client

- Kết nối bằng `connect(địa chỉ, 5000)`, không dùng `new Socket(ip, cổng)` vì hàm này chờ vô hạn.
- Mất kết nối: ghi `MẤT KẾT NỐI tới <ip>:7005 – <lý do>` rồi tự kết nối lại.
  Lý do được viết rõ: `hết thời gian chờ kết nối/phản hồi`, `không kết nối được
  (server chưa chạy hoặc chặn cổng?)`, hoặc thông báo của Java.
- Sau khi kết nối lại, Producer gửi tiếp với số thứ tự mới nên không trùng mã đã gửi.
- Sau 5 lần không được, client ghi tổng số hàng đã gửi/lấy rồi dừng.
- Không đặt thời gian chờ cho lúc chờ phản hồi PUT/GET, vì kho có thể đầy hoặc
  trống rất lâu; khoảng chờ đó do server điều khiển.
- Monitor cũng kết nối có timeout và nhận UDP bằng `setSoTimeout(500)`.

### 8.2. Phía server

- Bật keep-alive cho mỗi socket nhận được.
- Mỗi client một tuyến riêng, nên một client mất mạng không làm dừng tuyến khác.
- Không nhận lệnh trong 120 giây: tuyến đóng socket và xóa kết nối khỏi danh sách dùng chung.
- Khi đang chờ kho (kho đầy hoặc kho trống), tuyến chờ từng khoảng 3 giây rồi thử đọc 1 byte
  với thời gian chờ 1 ms:
  - hết giờ, không có dữ liệu: client còn sống, chờ tiếp;
  - đọc được `-1` hoặc lỗi: client đã mất mạng, tuyến đóng socket, xóa kết nối và không
    giữ hàng. Với PUT thì mã chưa được tính; với GET thì hàng chưa bị lấy ra.
- Kết nối của Monitor được bỏ thời gian chờ lệnh, vì Monitor im lặng là bình thường.

### 8.3. Cách thử

**Thử 1 – client mất mạng khi đang chờ hàng.**

1. Bật server và 2 Consumer, chưa bật Producer.
2. Tắt đột ngột một Consumer (đóng cửa sổ chương trình ở máy đó).
3. Sau khoảng 3 giây, nhật ký server có:
   `Tuyen-xx client mất mạng khi đang chờ hàng (ip=...) – đóng socket, xóa khỏi danh sách kết nối`
   và `đã dọn xong, còn 1 kết nối đang phục vụ`.
4. Bật Producer: Consumer còn lại vẫn nhận đủ hàng.

**Thử 2 – client tự kết nối lại.**

1. Bật Consumer trước, khi server chưa chạy. Client ghi `MẤT KẾT NỐI ... không kết nối được`
   và `Kết nối lại lần 1/5`.
2. Trong 10 giây, bật server. Client nhận dòng chào và tiếp tục làm việc.

**Thử 3 – kết nối có timeout.**

1. Chạy `java -cp build/classes bt01.client.ProducerClient 192.0.2.1 P9 1`.
2. Sau 5 giây, client ghi `hết thời gian chờ kết nối/phản hồi` rồi thử lại 5 lần.

## 9. Chạy trên nhiều máy và khác mạng

Trong code không có gì chặn máy khác mạng:

- Server mở `ServerSocket(7005)` trên mọi cổng mạng của máy, không chỉ `127.0.0.1`.
- Client nhận địa chỉ IP hoặc tên miền trong ô **Máy server** hoặc ở tham số dòng lệnh.
- Khi khởi động, nhật ký server in danh sách IPv4 của máy, ghi rõ mạng LAN hay mạng ngoài.

Muốn máy khác kết nối được thì mạng phải cho phép. Làm theo thứ tự sau.

### 9.1. Máy cùng mạng LAN

1. Trên máy server, mở Windows Firewall cho hai cổng (cần quyền admin):

```text
netsh advfirewall firewall add rule name="BT01 TCP 7005" dir=in action=allow protocol=TCP localport=7005
netsh advfirewall firewall add rule name="BT01 UDP 8005" dir=in action=allow protocol=UDP localport=8005
```

2. Trên máy client, kiểm tra cổng trước khi chạy:

```text
powershell Test-NetConnection <ip-server> -Port 7005
```

3. Dùng đúng IP mà nhật ký server in ra (ví dụ `192.168.1.20`), không dùng `127.0.0.1`,
   trừ khi client chạy cùng máy với server.

### 9.2. Máy khác mạng (qua Internet)

Máy trong nhà hoặc trong trường thường nằm sau NAT, nên IP LAN không dùng được từ ngoài.
Chọn một trong hai cách:

**Cách A – IP công khai và mở cổng trên router.** Trên router, chuyển tiếp cổng TCP 7005
(và UDP 8005 nếu demo Monitor) về IP LAN của máy server. Lấy IP công khai bằng cách
mở trang kiểm tra IP trên máy server. Client nhập IP công khai đó.

**Cách B – Đường hầm khi không mở được cổng.** Dùng một máy có IP công khai (VPS) và
chạy trên máy server:

```text
ssh -R 7005:localhost:7005 <tài-khoản>@<ip-vps>
```

Sau đó client nối tới IP của VPS, cổng 7005. Cách này chỉ chuyển TCP, nên Monitor UDP
vẫn chỉ chạy trong LAN.

**Cách C – Mạng riêng ảo (VPN).** Cài cùng một VPN vào cả hai máy, ví dụ Tailscale
hoặc ZeroTier. Hai máy thấy nhau như cùng một mạng, không cần mở cổng. Server in IP của
VPN ở dòng ghi `mạng ngoài` (Tailscale thường là `100.x.x.x`). Client dùng IP đó.
Cách này dùng được UDP nên Monitor chạy được từ xa.

### 9.3. Lưu ý

- Đổi mạng (wifi khác, 4G) thì IP của máy thay đổi, phải xem lại IP.
- Nhiều mạng công cộng chặn cổng lạ; khi đó dùng cách B.
- Monitor dùng UDP, một số mạng chặn UDP: chạy Monitor trên máy cùng LAN với server.
- Lỗi `không kết nối được (server chưa chạy hoặc chặn cổng?)` là lỗi mạng, không phải
  lỗi code: kiểm tra firewall, IP và cổng đã mở chưa.

## 10. Ghi chú kỹ thuật

- `SAFE_MODE` là hằng trong `CauHinh` (mặc định `true`). Trong giao diện, chọn kiểu kho
  **Không an toàn (demo lỗi)** để tắt đồng bộ. Bản console dùng `--unsafe`
  (hoặc `--safe=false`) để tắt, `--safe` bật lại. Dòng khởi động in giá trị thật.
- `Kho` kiểm tra điều kiện trong vòng `while`, không dùng `if`, vì sau khi được đánh thức
  tuyến khác có thể đã lấy hoặc thêm hàng trước.
- `IKho.datHang(...)` và `IKho.layHang(...)` có tham số thời gian chờ. Truyền `0` là chờ mãi
  (dùng cho `SoSanhKho`); server truyền 3000 ms để còn kiểm tra client.
- Khi kho trống, log `chờ – kho trống` lặp lại khoảng 3 giây một lần, vì mỗi lần là một
  lượt chờ mới có kiểm tra kết nối.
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
- Giao diện chạy nền: `KhoServer.chayNen()` mở server không chặn cửa sổ; nút **Dừng server**
  gọi `dungServer()`. Thẻ Server đọc kho và thống kê 400 ms một lần.
