package bt01;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;

/**
 * Client Consumer: lặp gửi GET, in mã hàng nhận được.
 *
 * R6 – Xử lý lỗi mạng:
 * - Kết nối TCP có timeout (CauHinh.THOI_GIAN_KET_NOI_MS).
 * - Mất kết nối: client in lý do rõ ràng rồi tự kết nối lại (tối đa CauHinh.SO_LAN_KET_NOI_LAI lần).
 *
 * Cách chạy: java bt01.ConsumerClient <ip-server> [tên-consumer] [số-lần, 0 = vô hạn]
 */
public class ConsumerClient {

    public static void main(String[] args) {
        String ipServer = args.length > 0 ? args[0] : "127.0.0.1";
        String ten = args.length > 1 ? args[1] : "C1";
        int soLan = 0; // 0 = lấy mãi
        if (args.length > 2) {
            try {
                soLan = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                System.out.println("[Consumer] Số lần lấy không hợp lệ: " + args[2]);
                System.out.println("Cách chạy: java bt01.ConsumerClient <ip-server> [tên] [số lần]");
                return;
            }
            if (soLan < 0) {
                System.out.println("[Consumer] Số lần lấy phải >= 0");
                return;
            }
        }

        int soLanNhan = 0;
        int lanThu = 0;

        while (true) {
            System.out.println("[Consumer " + ten + "] Kết nối tới " + ipServer + ":"
                    + CauHinh.CONG_TCP + " (chờ tối đa "
                    + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)");
            try (Socket socket = ketNoi(ipServer)) {
                lanThu = 0;
                DataInputStream vao = new DataInputStream(socket.getInputStream());
                DataOutputStream ra = new DataOutputStream(socket.getOutputStream());

                System.out.println("[Consumer " + ten + "] Dòng chào: " + vao.readUTF());
                // Sau dòng chào: kho có thể trống nên chờ hàng không giới hạn thời gian
                socket.setSoTimeout(0);

                while (soLan == 0 || soLanNhan < soLan) {
                    ra.writeUTF("GET");
                    ra.flush();

                    String phanHoi;
                    try {
                        phanHoi = vao.readUTF();
                    } catch (IOException e) {
                        System.out.println("[Consumer " + ten
                                + "] Đã gửi GET nhưng chưa nhận hàng.");
                        throw e;
                    }
                    soLanNhan++;
                    System.out.println("[Consumer " + ten + "] Nhận: " + phanHoi);
                }

                ra.writeUTF("QUIT");
                ra.flush();
                System.out.println("[Consumer " + ten + "] Nhận: " + vao.readUTF());
                System.out.println("[Consumer " + ten + "] Kết thúc, đã lấy " + soLanNhan + " mã hàng");
                return;
            } catch (IOException e) {
                lanThu++;
                System.out.println("[Consumer " + ten + "] MẤT KẾT NỐI tới " + ipServer + ":"
                        + CauHinh.CONG_TCP + " – " + moTaLoi(e));
                if (lanThu > CauHinh.SO_LAN_KET_NOI_LAI) {
                    System.out.println("[Consumer " + ten + "] Đã thử kết nối lại "
                            + CauHinh.SO_LAN_KET_NOI_LAI + " lần nhưng không được."
                            + " Dừng client (đã lấy " + soLanNhan + " mã hàng).");
                    return;
                }
                System.out.println("[Consumer " + ten + "] Kết nối lại lần " + lanThu + "/"
                        + CauHinh.SO_LAN_KET_NOI_LAI + " sau "
                        + CauHinh.NGHI_KET_NOI_LAI_MS / 1000 + " giây...");
                try {
                    Thread.sleep(CauHinh.NGHI_KET_NOI_LAI_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    System.out.println("[Consumer " + ten + "] Dừng theo yêu cầu.");
                    return;
                }
            }
        }
    }

    /** Mở kết nối TCP có timeout. */
    private static Socket ketNoi(String ipServer) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ipServer, CauHinh.CONG_TCP),
                    CauHinh.THOI_GIAN_KET_NOI_MS);
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(CauHinh.THOI_GIAN_CHO_CHAO_MS);
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    /** Mô tả lỗi mạng bằng câu dễ hiểu. */
    private static String moTaLoi(IOException e) {
        if (e instanceof SocketTimeoutException) {
            return "hết thời gian chờ kết nối/phản hồi";
        }
        if (e instanceof ConnectException) {
            return "không kết nối được (server chưa chạy hoặc chặn cổng?)";
        }
        String msg = e.getMessage();
        return msg == null ? e.getClass().getSimpleName() : msg;
    }
}
