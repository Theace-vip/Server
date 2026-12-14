package bt01;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Ghi log ra màn hình, có giờ, tên tuyến và nội dung. */
public final class NhatKy {

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private NhatKy() {
    }

    public static synchronized void ghi(String noiDung) {
        System.out.println("[" + LocalTime.now().format(GIO) + "] "
                + Thread.currentThread().getName() + " | " + noiDung);
        System.out.flush();
    }
}
