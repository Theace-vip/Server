package bt01;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.List;

/**
 * Một tuyến phục vụ một client.
 * Đọc lệnh bằng DataInputStream.readUTF(), trả lời bằng DataOutputStream.writeUTF().
 */
public class TuyenPhucVu implements Runnable {

    private final KhoServer server;
    private final Socket socket;
    private final String tenTuyen;
    private final String ipClient;

    private DataInputStream vao;
    private DataOutputStream ra;
    private KhoServer.MonitorDangKy dangKyMonitor;

    public TuyenPhucVu(KhoServer server, Socket socket, String tenTuyen, String ipClient) {
        this.server = server;
        this.socket = socket;
        this.tenTuyen = tenTuyen;
        this.ipClient = ipClient;
    }

    @Override
    public void run() {
        try {
            socket.setTcpNoDelay(true);
            // R6: không nhận lệnh trong 120 giây thì coi như client mất mạng
            socket.setSoTimeout(CauHinh.THOI_GIAN_CHO_LENH_MS);
            vao = new DataInputStream(socket.getInputStream());
            ra = new DataOutputStream(socket.getOutputStream());

            // Dòng chào gửi cho client ngay khi kết nối
            ra.writeUTF(CauHinh.DONG_CHAO);
            ra.flush();
            NhatKy.ghi(tenTuyen + " gửi dòng chào tới ip=" + ipClient);

            while (!socket.isClosed()) {
                String lenh;
                try {
                    lenh = vao.readUTF().trim();
                } catch (java.net.SocketTimeoutException e) {
                    NhatKy.ghi(tenTuyen + " không nhận lệnh trong "
                            + CauHinh.THOI_GIAN_CHO_LENH_MS / 1000
                            + " giây – đóng socket, xóa khỏi danh sách kết nối (ip="
                            + ipClient + ")");
                    break;
                }
                if (lenh.isEmpty()) {
                    gui("ERR lệnh rỗng");
                    continue;
                }
                NhatKy.ghi(tenTuyen + " nhận lệnh: " + lenh + " (ip=" + ipClient + ")");
                if (!xuLy(lenh)) {
                    break;
                }
            }
        } catch (java.io.EOFException | java.net.SocketException e) {
            NhatKy.ghi(tenTuyen + " client mất kết nối đột ngột (ip=" + ipClient
                    + ") – đóng socket, xóa khỏi danh sách kết nối");
        } catch (IOException e) {
            NhatKy.ghi(tenTuyen + " lỗi mạng: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            NhatKy.ghi(tenTuyen + " bị dừng khi đang chờ kho");
        } finally {
            server.xoaMonitor(dangKyMonitor);
            server.xoaKetNoi(socket);
            dong();
            NhatKy.ghi(tenTuyen + " đã dọn xong, còn " + server.soKetNoi()
                    + " kết nối đang phục vụ");
        }
    }

    /** Xử lý một lệnh. Trả về false khi kết thúc phiên. */
    private boolean xuLy(String lenh) throws IOException, InterruptedException {
        String[] phan = lenh.split("\\s+", 3);
        String ten = phan[0].toUpperCase();

        switch (ten) {
            case "PUT": {
                if (phan.length != 2) {
                    gui("ERR PUT chỉ nhận đúng 1 mã hàng, ví dụ: PUT G05-P1-001");
                    return true;
                }
                String maHang = phan[1];
                if (!themHang(maHang)) {
                    return false; // client mất mạng khi đang chờ chỗ trong kho
                }
                server.thongKe().ghiPut(maHang);
                gui("OK PUT " + maHang + " kho=" + server.kho().soLuong() + "/"
                        + server.kho().sucChua());
                return true;
            }
            case "GET": {
                if (phan.length != 1) {
                    gui("ERR GET không có tham số");
                    return true;
                }
                String maHang = layHang();
                if (maHang == null) {
                    return false; // client mất mạng khi đang chờ hàng
                }
                try {
                    gui("OK GET " + maHang + " kho=" + server.kho().soLuong() + "/"
                            + server.kho().sucChua());
                    server.thongKe().ghiGet(maHang);
                } catch (IOException e) {
                    // Client đã ngắt khi đang chờ hàng: hàng đã lấy ra phải trả lại kho
                    NhatKy.ghi(tenTuyen + " gửi thất bại – trả lại kho " + maHang
                            + " (ip=" + ipClient + ")");
                    server.kho().traLai(maHang, tenTuyen, ipClient);
                    throw e;
                }
                return true;
            }
            case "STATUS": {
                if (phan.length > 1 && phan[1].equalsIgnoreCase("STATS")) {
                    gui(server.thongKe().baoCao(server.kho()));
                    NhatKy.ghi(tenTuyen + " xem thống kê (STATUS STATS) từ ip=" + ipClient);
                } else {
                    List<String> ds = server.kho().danhSach();
                    gui("KHO " + server.kho().soLuong() + "/" + server.kho().sucChua()
                            + " " + ds);
                }
                return true;
            }
            case "MONITOR": {
                if (phan.length != 2) {
                    gui("ERR dùng: MONITOR <cổng UDP>");
                    return true;
                }
                int congUdp;
                try {
                    congUdp = Integer.parseInt(phan[1]);
                } catch (NumberFormatException e) {
                    gui("ERR cổng UDP không hợp lệ");
                    return true;
                }
                if (congUdp < 1 || congUdp > 65535) {
                    gui("ERR cổng UDP phải trong khoảng 1–65535");
                    return true;
                }
                if (!server.coCuaUdp()) {
                    gui("ERR server không mở được cổng UDP " + CauHinh.CONG_UDP);
                    return true;
                }
                dangKyMonitor = server.dangKyMonitor(ipClient, congUdp);
                // Monitor chỉ nhận UDP, không gửi lệnh nên không áp dụng thời gian chờ lệnh
                socket.setSoTimeout(0);
                gui("OK MONITOR " + ipClient + ":" + congUdp);
                NhatKy.ghi(tenTuyen + " đăng ký Monitor " + ipClient + ":" + congUdp);
                return true;
            }
            case "QUIT":
                gui("BYE");
                NhatKy.ghi(tenTuyen + " kết thúc phiên (ip=" + ipClient + ")");
                return false;
            default:
                gui("ERR lệnh không hợp lệ: " + lenh);
                return true;
        }
    }

    /**
     * Thêm hàng vào kho. Kho đầy thì chờ theo từng khoảng ngắn để còn kiểm tra client (R6).
     * Trả về false khi client mất mạng trong lúc chờ.
     */
    private boolean themHang(String maHang) throws InterruptedException {
        while (!server.kho().datHang(maHang, tenTuyen, ipClient,
                CauHinh.THOI_GIAN_KIEM_TRA_KET_NOI_MS)) {
            if (!clientConSong()) {
                NhatKy.ghi(tenTuyen + " client mất mạng khi đang chờ kho đầy (ip=" + ipClient
                        + ") – bỏ mã " + maHang + ", đóng socket, xóa khỏi danh sách kết nối");
                return false;
            }
        }
        return true;
    }

    /**
     * Lấy hàng khỏi kho. Kho trống thì chờ theo từng khoảng ngắn để còn kiểm tra client (R6).
     * Trả về null khi client mất mạng trong lúc chờ.
     */
    private String layHang() throws InterruptedException {
        while (true) {
            String maHang = server.kho().layHang(tenTuyen, ipClient,
                    CauHinh.THOI_GIAN_KIEM_TRA_KET_NOI_MS);
            if (maHang != null) {
                return maHang;
            }
            if (!clientConSong()) {
                NhatKy.ghi(tenTuyen + " client mất mạng khi đang chờ hàng (ip=" + ipClient
                        + ") – đóng socket, xóa khỏi danh sách kết nối");
                return null;
            }
        }
    }

    /**
     * Kiểm tra nhanh kết nối còn sống không: đọc 1 byte với thời gian chờ 1 ms.
     * - Hết giờ: client không gửi gì (đúng, vì client đang chờ phản hồi) → còn sống.
     * - Đọc được -1 hoặc lỗi: client đã đóng kết nối → đã mất mạng.
     */
    private boolean clientConSong() {
        try {
            socket.setSoTimeout(1);
            int b;
            try {
                b = vao.read();
            } finally {
                socket.setSoTimeout(CauHinh.THOI_GIAN_CHO_LENH_MS);
            }
            if (b < 0) {
                return false;
            }
            // Client đang chờ phản hồi mà vẫn gửi thêm dữ liệu: sai giao thức
            NhatKy.ghi(tenTuyen + " nhận dữ liệu ngoài lệnh khi đang chờ kho (ip="
                    + ipClient + ")");
            return false;
        } catch (java.net.SocketTimeoutException e) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private void gui(String thongDiep) throws IOException {
        ra.writeUTF(thongDiep);
        ra.flush();
    }

    private void dong() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
            // bỏ qua
        }
    }
}
