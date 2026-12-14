package bt01;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.List;

/**
 * Client Consumer: lặp gửi GET, in mã hàng nhận được.
 *
 * R3 – Địa chỉ server lấy từ --host/--port, từ tệp --config, hoặc từ tham số vị trí đầu.
 *
 * R6 – Xử lý lỗi mạng:
 * - Kết nối TCP có timeout (CauHinh.THOI_GIAN_KET_NOI_MS).
 * - Mất kết nối: client in lý do rõ ràng rồi tự kết nối lại (tối đa CauHinh.SO_LAN_KET_NOI_LAI lần).
 *
 * Cách chạy: java bt01.ConsumerClient [--host <ip>] [--port <cổng>] [--config <tệp>]
 *                                        [tên-consumer] [số-lần, 0 = vô hạn]
 */
public class ConsumerClient {

    public static void main(String[] args) {
        if (CauHinhMang.coYeuCauTroGiup(args)) {
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        CauHinhMang mang;
        try {
            mang = CauHinhMang.doc(args);
        } catch (IllegalArgumentException e) {
            System.out.println("[Consumer] " + e.getMessage());
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        List<String> conLai = mang.thamSoTuDo();
        String ten = conLai.size() > 0 ? conLai.get(0) : "C1";
        int soLan = 0; // 0 = lấy mãi
        if (conLai.size() > 1) {
            try {
                soLan = Integer.parseInt(conLai.get(1));
            } catch (NumberFormatException e) {
                System.out.println("[Consumer] Số lần lấy không hợp lệ: " + conLai.get(1));
                System.out.println(CauHinhMang.huongDan());
                return;
            }
            if (soLan < 0) {
                System.out.println("[Consumer] Số lần lấy phải >= 0");
                return;
            }
        }

        int soLanNhan = 0;
        int lanThu = 0;

        System.out.println("[Consumer " + ten + "] " + mang.moTa());

        while (true) {
            System.out.println("[Consumer " + ten + "] Kết nối tới " + mang.mayChu() + ":"
                    + mang.cong() + " (chờ tối đa "
                    + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)");
            try (Socket socket = ketNoi(mang)) {
                lanThu = 0;
                GiaoThuc kenh = new GiaoThuc(socket);
                GiaoThuc.inDiaChi(socket);

                System.out.println("[Consumer " + ten + "] Dòng chào: " + kenh.nhan());
                // Sau dòng chào: kho có thể trống nên chờ hàng không giới hạn thời gian
                socket.setSoTimeout(0);

                while (soLan == 0 || soLanNhan < soLan) {
                    kenh.gui("GET");

                    String phanHoi;
                    try {
                        phanHoi = kenh.nhan();
                        if (phanHoi.startsWith("ERR ")) {
                            System.out.println(phanHoi);
                            return;
                        }
                    } catch (IOException e) {
                        System.out.println("[Consumer " + ten
                                + "] Đã gửi GET nhưng chưa nhận hàng.");
                        throw e;
                    }
                    soLanNhan++;
                    System.out.println("[Consumer " + ten + "] Nhận: " + phanHoi);
                }

                kenh.gui("QUIT");
                System.out.println("[Consumer " + ten + "] Nhận: " + kenh.nhan());
                System.out.println("[Consumer " + ten + "] Kết thúc, đã lấy " + soLanNhan + " mã hàng");
                return;
            } catch (IOException e) {
                lanThu++;
                System.out.println("[Consumer " + ten + "] MẤT KẾT NỐI tới " + mang.mayChu() + ":"
                        + mang.cong() + " – " + moTaLoi(e));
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

    /** Mở kết nối TCP có timeout, dùng địa chỉ và cổng từ cấu hình client. */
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
