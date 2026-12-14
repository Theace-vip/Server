package bt01.chung;

import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Ghi log có giờ, tên tuyến và nội dung.
 * Giao diện đăng ký một NguoiNhan để nhận từng dòng log và hiển thị lên cửa sổ.
 */
public final class NhatKy {

    /** Nơi nhận từng dòng log (giao diện Swing dùng để hiển thị). */
    public interface NguoiNhan {

        void nhan(String dong);
    }

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final List<NguoiNhan> DS_NGUOI_NHAN = new CopyOnWriteArrayList<>();

    // Mỗi luồng trong pool chỉ giữ thông tin của phiên đang phục vụ.
    private static final ThreadLocal<String> phien = new ThreadLocal<>();

    private NhatKy() {
    }

    /** Đăng ký nhận log. */
    public static void themNguoiNhan(NguoiNhan nguoiNhan) {
        DS_NGUOI_NHAN.add(nguoiNhan);
    }

    /** Bỏ đăng ký nhận log. */
    public static void boNguoiNhan(NguoiNhan nguoiNhan) {
        DS_NGUOI_NHAN.remove(nguoiNhan);
    }

    public static void batDau(Socket socket) {
        phien.set("ip=" + socket.getInetAddress().getHostAddress()
                + " host=" + socket.getInetAddress().getHostName()
                + " port=" + socket.getPort());
    }

    public static String thongTin() {
        return phien.get();
    }

    public static void ketThuc() {
        phien.remove();
    }

    /** Ghi một dòng có giờ và tên tuyến. */
    public static synchronized void ghi(String noiDung) {
        dong("[" + LocalDateTime.now().format(GIO) + "] "
                + Thread.currentThread().getName() + " | "
                + (phien.get() == null ? "" : phien.get() + " | ")
                + noiDung);
    }

    /** Ghi một dòng nguyên văn, không thêm giờ (dùng cho banner khởi động). */
    public static synchronized void dong(String noiDung) {
        System.out.println(noiDung);
        System.out.flush();
        for (NguoiNhan n : DS_NGUOI_NHAN) {
            n.nhan(noiDung);
        }
    }
}
