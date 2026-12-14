package bt01;

import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Ghi log ra màn hình, có giờ, tên tuyến và nội dung. */
public final class NhatKy {

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    // Mỗi luồng trong pool chỉ giữ thông tin của phiên đang phục vụ.
    private static final ThreadLocal<String> phien = new ThreadLocal<>();

    static void batDau(Socket socket) {
        phien.set("ip=" + socket.getInetAddress().getHostAddress()
                + " host=" + socket.getInetAddress().getHostName()
                + " port=" + socket.getPort());
    }

    static String thongTin() {
        return phien.get();
    }

    static void ketThuc() {
        phien.remove();
    }

    private NhatKy() {
    }

    public static synchronized void ghi(String noiDung) {
        System.out.println("[" + LocalDateTime.now().format(GIO) + "] "
                + Thread.currentThread().getName() + " | " + (phien.get() == null ? "" : phien.get() + " | ")
                + noiDung);
        System.out.flush();
    }
}
