package bt01.client;

import bt01.chung.CauHinh;
import bt01.chung.CauHinhMang;
import bt01.chung.GiaoThuc;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Một phiên Producer: sinh mã hàng "G05-&lt;tên&gt;-&lt;số thứ tự&gt;" tại thời điểm ngẫu nhiên
 * 200–1000 ms, gửi PUT và chờ phản hồi của server.
 *
 * R6 – Mất kết nối thì in lý do rõ ràng rồi tự kết nối lại
 * (tối đa CauHinh.SO_LAN_KET_NOI_LAI lần). Số thứ tự đã tăng nên mã không bị trùng.
 */
public class PhienProducer implements Runnable {

    private final CauHinhMang mang;
    private final String ten;
    private final int soLan; // 0 = gửi mãi
    private final Consumer<String> log;
    private volatile boolean dung;
    private Thread tuyen;

    public PhienProducer(CauHinhMang mang, String ten, int soLan, Consumer<String> log) {
        this.mang = mang;
        this.ten = ten;
        this.soLan = soLan;
        this.log = log;
    }

    /** Yêu cầu dừng: phiên gửi QUIT nếu còn kết nối, rồi đóng. */
    public void yeuCauDung() {
        dung = true;
        Thread t = tuyen;
        if (t != null) {
            t.interrupt();
        }
    }

    @Override
    public void run() {
        tuyen = Thread.currentThread();
        Random ngauNhien = new Random();
        int soThuTu = 0;
        int lanThu = 0;

        log.accept(mang.moTa());
        ghi("Tên Producer: " + ten + ", số lần gửi: "
                + (soLan == 0 ? "không giới hạn" : soLan));

        while (!dung) {
            ghi("Kết nối tới " + mang.mayChu() + ":" + mang.cong()
                    + " (chờ tối đa " + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)");
            try (Socket socket = ketNoi(mang)) {
                lanThu = 0;
                GiaoThuc kenh = new GiaoThuc(socket);
                ghi(GiaoThuc.moTaDiaChi(socket));
                ghi("Dòng chào: " + kenh.nhan());
                // Sau dòng chào: kho có thể đầy nên chờ phản hồi không giới hạn thời gian
                socket.setSoTimeout(0);

                while (!dung && (soLan == 0 || soThuTu < soLan)) {
                    if (!nghi(200 + ngauNhien.nextInt(801))) { // 200–1000 ms
                        return;
                    }
                    soThuTu++;
                    String maHang = CauHinh.TIEN_TO_MA_HANG + "-" + ten + "-"
                            + String.format("%03d", soThuTu);
                    kenh.gui("PUT " + maHang);

                    String phanHoi;
                    try {
                        phanHoi = kenh.nhan();
                    } catch (IOException e) {
                        ghi("Đã gửi PUT " + maHang + " nhưng chưa nhận phản hồi (mã có thể đã vào kho).");
                        throw e;
                    }
                    if (phanHoi.startsWith("ERR ")) {
                        ghi("Server báo lỗi: " + phanHoi);
                        return;
                    }
                    ghi("Đã gửi PUT " + maHang + " → nhận: " + phanHoi);
                }

                if (dung) {
                    ghi("Dừng theo yêu cầu, đã gửi " + soThuTu + " mã hàng");
                    return;
                }
                kenh.gui("QUIT");
                ghi("Nhận: " + kenh.nhan());
                ghi("Kết thúc, đã gửi " + soThuTu + " mã hàng");
                return;
            } catch (IOException e) {
                if (dung) {
                    ghi("Dừng theo yêu cầu, đã gửi " + soThuTu + " mã hàng");
                    return;
                }
                lanThu++;
                ghi("MẤT KẾT NỐI tới " + mang.mayChu() + ":" + mang.cong()
                        + " – " + moTaLoi(e));
                if (lanThu > CauHinh.SO_LAN_KET_NOI_LAI) {
                    ghi("Đã thử kết nối lại " + CauHinh.SO_LAN_KET_NOI_LAI
                            + " lần nhưng không được. Dừng client (đã gửi " + soThuTu + " mã hàng).");
                    return;
                }
                ghi("Kết nối lại lần " + lanThu + "/" + CauHinh.SO_LAN_KET_NOI_LAI
                        + " sau " + CauHinh.NGHI_KET_NOI_LAI_MS / 1000 + " giây...");
                if (!nghi(CauHinh.NGHI_KET_NOI_LAI_MS)) {
                    return;
                }
            }
        }
        ghi("Dừng theo yêu cầu, đã gửi " + soThuTu + " mã hàng");
    }

    private void ghi(String dong) {
        log.accept(dong);
    }

    /** Mở kết nối TCP có timeout, dùng địa chỉ và cổng từ cấu hình client. */
    static Socket ketNoi(CauHinhMang mang) throws IOException {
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

    /** Nghỉ ms. Trả về false nếu phiên bị yêu cầu dừng. */
    private boolean nghi(int ms) {
        try {
            Thread.sleep(ms);
            return !dung;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Mô tả lỗi mạng bằng câu dễ hiểu. */
    static String moTaLoi(IOException e) {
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
