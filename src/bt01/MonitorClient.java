package bt01;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * Monitor (phần nâng cao): đăng ký với server qua TCP, nhận gói UDP "KHO k/N" mỗi giây,
 * hiển thị biểu đồ kho bằng ký tự và báo "mất tín hiệu" nếu quá 3 giây không nhận gói.
 *
 * Cách chạy: java bt01.MonitorClient <ip-server> [cổng-UDP-của-monitor]
 * Chú ý: không chạy Monitor trên cùng máy với Server nếu dùng cùng cổng 8005.
 */
public class MonitorClient {

    public static void main(String[] args) {
        String ipServer = args.length > 0 ? args[0] : "127.0.0.1";
        int congUdp = CauHinh.CONG_UDP;
        if (args.length > 1) {
            try {
                congUdp = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("[Monitor] Cổng UDP không hợp lệ: " + args[1]);
                System.out.println("Cách chạy: java bt01.MonitorClient <ip-server> [cổng-UDP]");
                return;
            }
        }
        if (congUdp < 1 || congUdp > 65535) {
            System.out.println("[Monitor] Cổng UDP phải trong khoảng 1–65535: " + congUdp);
            return;
        }

        try (DatagramSocket udp = new DatagramSocket(congUdp)) {
            chay(udp, ipServer, congUdp);
        } catch (BindException e) {
            System.out.println("[Monitor] Không mở được cổng UDP " + congUdp
                    + " (cổng đang bị chương trình khác dùng). Chọn một cổng UDP khác.");
        } catch (IOException e) {
            System.out.println("[Monitor] Lỗi mạng: " + e.getMessage());
        }
    }

    private static void chay(DatagramSocket udp, String ipServer, int congUdp) throws IOException {
        try (Socket tcp = new Socket(ipServer, CauHinh.CONG_TCP)) {
            udp.setSoTimeout(500);
            tcp.setTcpNoDelay(true);

            DataInputStream vao = new DataInputStream(tcp.getInputStream());
            DataOutputStream ra = new DataOutputStream(tcp.getOutputStream());

            System.out.println("[Monitor] Dòng chào: " + vao.readUTF());
            System.out.println("[Monitor] Lắng nghe UDP trên cổng " + congUdp);

            // Đăng ký: server lấy IP từ kết nối TCP này, cổng UDP do Monitor khai báo
            ra.writeUTF("MONITOR " + congUdp);
            ra.flush();
            String phanHoi = vao.readUTF();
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
            System.out.println("[Monitor] Không kết nối được tới server " + ipServer + ":"
                    + CauHinh.CONG_TCP + " (" + e.getMessage() + ")");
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
