package bt01;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Random;

/**
 * Client Producer: sinh mã hàng "G05-<tên>-<số thứ tự>" tại thời điểm ngẫu nhiên
 * 200–1000 ms, gửi PUT và chờ phản hồi của server.
 *
 * R3 – Địa chỉ server lấy từ --host/--port, từ tệp --config, hoặc từ tham số vị trí đầu.
 *
 * R6 – Xử lý lỗi mạng:
 * - Kết nối TCP có timeout (CauHinh.THOI_GIAN_KET_NOI_MS).
 * - Mất kết nối: client in lý do rõ ràng rồi tự kết nối lại (tối đa CauHinh.SO_LAN_KET_NOI_LAI lần).
 * - Mã hàng đã tăng số thứ tự nên lần gửi lại không trùng mã đã gửi thành công.
 *
 * Cách chạy: java bt01.ProducerClient [--host <ip>] [--port <cổng>] [--config <tệp>]
 *                                        [tên-producer] [số-lần, 0 = vô hạn]
 */
public class ProducerClient {

    public static void main(String[] args) {
        if (CauHinhMang.coYeuCauTroGiup(args)) {
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        CauHinhMang mang;
        try {
            mang = CauHinhMang.doc(args);
        } catch (IllegalArgumentException e) {
            System.out.println("[Producer] " + e.getMessage());
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        List<String> conLai = mang.thamSoTuDo();
        String ten = conLai.size() > 0 ? conLai.get(0) : "P1";
        int soLan = 0; // 0 = gửi mãi
        if (conLai.size() > 1) {
            try {
                soLan = Integer.parseInt(conLai.get(1));
            } catch (NumberFormatException e) {
                System.out.println("[Producer] Số lần gửi không hợp lệ: " + conLai.get(1));
                System.out.println(CauHinhMang.huongDan());
                return;
            }
            if (soLan < 0) {
                System.out.println("[Producer] Số lần gửi phải >= 0");
                return;
            }
        }

        Random ngauNhien = new Random();
        int soThuTu = 0;
        int lanThu = 0;

        System.out.println("[Producer " + ten + "] " + mang.moTa());

        while (true) {
            System.out.println("[Producer " + ten + "] Kết nối tới " + mang.mayChu() + ":"
                    + mang.cong() + " (chờ tối đa "
                    + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)");
            try (Socket socket = ketNoi(mang)) {
                lanThu = 0;
                GiaoThuc kenh = new GiaoThuc(socket);
                GiaoThuc.inDiaChi(socket);

                System.out.println("[Producer " + ten + "] Dòng chào: " + kenh.nhan());
                // Sau dòng chào: kho có thể đầy nên chờ phản hồi không giới hạn thời gian
                socket.setSoTimeout(0);

                while (soLan == 0 || soThuTu < soLan) {
                    if (!nghi(200 + ngauNhien.nextInt(801), ten)) { // 200–1000 ms
                        return;
                    }

                    soThuTu++;
                    String maHang = CauHinh.TIEN_TO_MA_HANG + "-" + ten + "-"
                            + String.format("%03d", soThuTu);
                    kenh.gui("PUT " + maHang);

                    String phanHoi;
                    try {
                        phanHoi = kenh.nhan();
                        if (phanHoi.startsWith("ERR ")) {
                            System.out.println(phanHoi);
                            return;
                        }
                    } catch (IOException e) {
                        System.out.println("[Producer " + ten + "] Đã gửi PUT " + maHang
                                + " nhưng chưa nhận phản hồi (mã có thể đã vào kho).");
                        throw e;
                    }
                    System.out.println("[Producer " + ten + "] Đã gửi PUT " + maHang
                            + " → nhận: " + phanHoi);
                }

                kenh.gui("QUIT");
                System.out.println("[Producer " + ten + "] Nhận: " + kenh.nhan());
                System.out.println("[Producer " + ten + "] Kết thúc, đã gửi " + soThuTu + " mã hàng");
                return;
            } catch (IOException e) {
                lanThu++;
                System.out.println("[Producer " + ten + "] MẤT KẾT NỐI tới " + mang.mayChu() + ":"
                        + mang.cong() + " – " + moTaLoi(e));
                if (lanThu > CauHinh.SO_LAN_KET_NOI_LAI) {
                    System.out.println("[Producer " + ten + "] Đã thử kết nối lại "
                            + CauHinh.SO_LAN_KET_NOI_LAI + " lần nhưng không được."
                            + " Dừng client (đã gửi " + soThuTu + " mã hàng).");
                    return;
                }
                System.out.println("[Producer " + ten + "] Kết nối lại lần " + lanThu + "/"
                        + CauHinh.SO_LAN_KET_NOI_LAI + " sau "
                        + CauHinh.NGHI_KET_NOI_LAI_MS / 1000 + " giây...");
                if (!nghi(CauHinh.NGHI_KET_NOI_LAI_MS, ten)) {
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

    /** Nghỉ ms. Trả về false nếu tuyến bị ngắt. */
    private static boolean nghi(int ms, String ten) {
        try {
            Thread.sleep(ms);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("[Producer " + ten + "] Dừng theo yêu cầu.");
            return false;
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
