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
            vao = new DataInputStream(socket.getInputStream());
            ra = new DataOutputStream(socket.getOutputStream());

            // Dòng chào gửi cho client ngay khi kết nối
            ra.writeUTF(CauHinh.DONG_CHAO);
            ra.flush();
            NhatKy.ghi(tenTuyen + " gửi dòng chào tới ip=" + ipClient);

            while (!socket.isClosed()) {
                String lenh = vao.readUTF().trim();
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
            NhatKy.ghi(tenTuyen + " client đóng kết nối (ip=" + ipClient + ")");
        } catch (IOException e) {
            NhatKy.ghi(tenTuyen + " lỗi mạng: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            NhatKy.ghi(tenTuyen + " bị dừng khi đang chờ kho");
        } finally {
            server.xoaMonitor(dangKyMonitor);
            server.xoaKetNoi(socket);
            dong();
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
                server.kho().datHang(maHang, tenTuyen, ipClient);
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
                String maHang = server.kho().layHang(tenTuyen, ipClient);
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
