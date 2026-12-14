package bt01.client;

import bt01.chung.CauHinh;
import bt01.chung.CauHinhMang;
import bt01.chung.GiaoThuc;

import java.io.IOException;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Một phiên Consumer: lặp gửi GET và in mã hàng nhận được.
 *
 * R6 – Mất kết nối thì in lý do rõ ràng rồi tự kết nối lại
 * (tối đa CauHinh.SO_LAN_KET_NOI_LAI lần).
 */
public class PhienConsumer implements Runnable {

    private final CauHinhMang mang;
    private final String ten;
    private final int soLan; // 0 = lấy mãi
    private final Consumer<String> log;
    private volatile boolean dung;
    private Thread tuyen;

    public PhienConsumer(CauHinhMang mang, String ten, int soLan, Consumer<String> log) {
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
        int soLanNhan = 0;
        int lanThu = 0;

        log.accept(mang.moTa());
        ghi("Tên Consumer: " + ten + ", số lần lấy: "
                + (soLan == 0 ? "không giới hạn" : soLan));

        while (!dung) {
            ghi("Kết nối tới " + mang.mayChu() + ":" + mang.cong()
                    + " (chờ tối đa " + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)");
            try (Socket socket = PhienProducer.ketNoi(mang)) {
                lanThu = 0;
                GiaoThuc kenh = new GiaoThuc(socket);
                ghi(GiaoThuc.moTaDiaChi(socket));
                ghi("Dòng chào: " + kenh.nhan());
                // Sau dòng chào: kho có thể trống nên chờ hàng không giới hạn thời gian
                socket.setSoTimeout(0);

                while (!dung && (soLan == 0 || soLanNhan < soLan)) {
                    kenh.gui("GET");

                    String phanHoi;
                    try {
                        phanHoi = kenh.nhan();
                    } catch (IOException e) {
                        ghi("Đã gửi GET nhưng chưa nhận hàng.");
                        throw e;
                    }
                    if (phanHoi.startsWith("ERR ")) {
                        ghi("Server báo lỗi: " + phanHoi);
                        return;
                    }
                    soLanNhan++;
                    ghi("Nhận: " + phanHoi);
                }

                if (dung) {
                    ghi("Dừng theo yêu cầu, đã lấy " + soLanNhan + " mã hàng");
                    return;
                }
                kenh.gui("QUIT");
                ghi("Nhận: " + kenh.nhan());
                ghi("Kết thúc, đã lấy " + soLanNhan + " mã hàng");
                return;
            } catch (IOException e) {
                if (dung) {
                    ghi("Dừng theo yêu cầu, đã lấy " + soLanNhan + " mã hàng");
                    return;
                }
                lanThu++;
                ghi("MẤT KẾT NỐI tới " + mang.mayChu() + ":" + mang.cong()
                        + " – " + PhienProducer.moTaLoi(e));
                if (lanThu > CauHinh.SO_LAN_KET_NOI_LAI) {
                    ghi("Đã thử kết nối lại " + CauHinh.SO_LAN_KET_NOI_LAI
                            + " lần nhưng không được. Dừng client (đã lấy " + soLanNhan + " mã hàng).");
                    return;
                }
                ghi("Kết nối lại lần " + lanThu + "/" + CauHinh.SO_LAN_KET_NOI_LAI
                        + " sau " + CauHinh.NGHI_KET_NOI_LAI_MS / 1000 + " giây...");
                try {
                    Thread.sleep(CauHinh.NGHI_KET_NOI_LAI_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        ghi("Dừng theo yêu cầu, đã lấy " + soLanNhan + " mã hàng");
    }

    private void ghi(String dong) {
        log.accept(dong);
    }
}
