package bt01;

import java.io.IOException;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Monitor (phần nâng cao): đăng ký với server qua TCP, nhận gói UDP "KHO k/N" mỗi giây,
 * hiển thị biểu đồ kho bằng ký tự và báo "mất tín hiệu" nếu quá 3 giây không nhận gói.
 *
 * R3 – Địa chỉ server lấy từ --host/--port, từ tệp --config, hoặc từ tham số vị trí đầu.
 * Cách chạy: java bt01.MonitorClient [--host <ip>] [--port <cổng>] [--udp <cổng-UDP>]
 *                                        [cổng-UDP] [--config <tệp>]
 * Chú ý: không chạy Monitor trên cùng máy với Server nếu dùng cùng cổng 8005.
 */
public class MonitorClient {

    public static void main(String[] args) {
        if (CauHinhMang.coYeuCauTroGiup(args)) {
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        CauHinhMang mang;
        try {
            mang = CauHinhMang.doc(args);
        } catch (IllegalArgumentException e) {
            System.out.println("[Monitor] " + e.getMessage());
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        List<String> conLai = mang.thamSoTuDo();
        int congUdp = mang.congUdp();
        if (!conLai.isEmpty()) {
            try {
                congUdp = Integer.parseInt(conLai.get(0));
            } catch (NumberFormatException e) {
                System.out.println("[Monitor] Cổng UDP không hợp lệ: " + conLai.get(0));
                System.out.println(CauHinhMang.huongDan());
                return;
            }
        }
        if (congUdp < 1 || congUdp > 65535) {
            System.out.println("[Monitor] Cổng UDP phải trong khoảng 1–65535: " + congUdp);
            return;
        }

        System.out.println("[Monitor] " + mang.moTa());

        try (DatagramSocket udp = new DatagramSocket(congUdp)) {
            chay(udp, mang, congUdp);
        } catch (BindException e) {
            System.out.println("[Monitor] Không mở được cổng UDP " + congUdp
                    + " (cổng đang bị chương trình khác dùng). Chọn một cổng UDP khác.");
        } catch (IOException e) {
            System.out.println("[Monitor] Lỗi mạng: " + e.getMessage());
        }
    }

    private static void chay(DatagramSocket udp, CauHinhMang mang, int congUdp) throws IOException {
        try (Socket tcp = ketNoi(mang)) {
            // R6: nhận UDP bằng setSoTimeout, mỗi lần chờ tối đa 500 ms rồi kiểm tra mất tín hiệu
            udp.setSoTimeout(CauHinh.THOI_GIAN_CHO_UDP_MS);

            GiaoThuc kenh = new GiaoThuc(tcp);
            GiaoThuc.inDiaChi(tcp);

            System.out.println("[Monitor] Dòng chào: " + kenh.nhan());
            tcp.setSoTimeout(0);
            System.out.println("[Monitor] Lắng nghe UDP trên cổng " + congUdp);

            // Đăng ký: server lấy IP từ kết nối TCP này, cổng UDP do Monitor khai báo
            kenh.gui("MONITOR " + congUdp);
            String phanHoi = kenh.nhan();
            System.out.println("[Monitor] Đăng ký: " + phanHoi);
            if (phanHoi.startsWith("ERR")) {
                System.out.println("[Monitor] Server từ chối đăng ký, dừng Monitor.");
                return;
            }
            System.out.println("[Monitor] Nhấn Ctrl+C để dừng");
            System.out.println();

            byte[] dem = new byte[256];
            long lanCuoi = System.currentTimeMillis();
            boolean dangMatTinHieu = false;
            int k = 0;
            int n = CauHinh.SUC_CHUA;

            while (true) {
                DatagramPacket goi = new DatagramPacket(dem, dem.length);
                try {
                    udp.receive(goi);
                    String noiDung = new String(goi.getData(), 0, goi.getLength(),
                            StandardCharsets.UTF_8).trim();
                    lanCuoi = System.currentTimeMillis();
                    dangMatTinHieu = false;

                    String[] phan = noiDung.split("\\s+");
                    if (phan.length >= 2 && phan[0].equalsIgnoreCase("KHO")) {
                        String[] so = phan[1].split("/");
                        try {
                            k = Integer.parseInt(so[0]);
                            n = Integer.parseInt(so[1]);
                        } catch (NumberFormatException e) {
                            // giữ giá trị cũ nếu gói sai định dạng
                        }
                    }
                    System.out.println("\r" + veBieuDo(k, n) + "   " + noiDung
                            + "  (từ " + goi.getAddress().getHostAddress() + ")");
                } catch (SocketTimeoutException e) {
                    if (!dangMatTinHieu
                            && System.currentTimeMillis() - lanCuoi > CauHinh.MUC_MAT_TIN_HIEU_MS) {
                        dangMatTinHieu = true;
                        long giay = (System.currentTimeMillis() - lanCuoi) / 1000;
                        System.out.println("\rMẤT TÍN HIỆU – đã " + giay
                                + " giây không nhận gói UDP từ server      ");
                    }
                } catch (IOException e) {
                    System.out.println();
                    System.out.println("[Monitor] Lỗi nhận gói UDP: " + e.getMessage());
                    return;
                }
            }
        } catch (IOException e) {
            // Không kết nối được TCP tới server
            String lyDo = e instanceof SocketTimeoutException
                    ? "hết thời gian chờ kết nối (" + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)"
                    : e.getMessage();
            System.out.println("[Monitor] MẤT KẾT NỐI – không kết nối được tới server "
                    + mang.mayChu() + ":" + mang.cong() + " (" + lyDo + ")");
        }
    }

    /** Mở kết nối TCP có timeout (R6), dùng địa chỉ và cổng từ cấu hình client. */
    private static Socket ketNoi(CauHinhMang mang) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(mang.mayChu(), mang.cong()),
                    CauHinh.THOI_GIAN_KET_NOI_MS);
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(CauHinh.THOI_GIAN_CHO_CHAO_MS);
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    /** Biểu đồ kho dạng ký tự: [###..] k/N */
    private static String veBieuDo(int k, int n) {
        StringBuilder sb = new StringBuilder("KHO [");
        for (int i = 0; i < n; i++) {
            sb.append(i < k ? "#" : ".");
        }
        sb.append("] ").append(k).append("/").append(n);
        return sb.toString();
    }
}
