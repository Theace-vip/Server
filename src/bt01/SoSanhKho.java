package bt01;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Phần nâng cao: so sánh lớp Kho tự viết với ArrayBlockingQueue.
 * Chạy 2 Producer và 2 Consumer trên cùng một kho, mỗi bên 30 hàng, in kết quả và
 * số dòng mã nguồn của hai lớp.
 *
 * Cách chạy: java bt01.SoSanhKho
 */
public class SoSanhKho {

    private static final int SO_HANG_MOI_BEN = 30;
    private static final int SO_PRODUCER = 2;
    private static final int SO_CONSUMER = 2;

    public static void main(String[] args) throws Exception {
        System.out.println("So sánh 2 cách cài đặt kho (N=" + CauHinh.SUC_CHUA + ")");
        System.out.println();

        chayThu("Kho tự viết", new Kho(CauHinh.SUC_CHUA));
        System.out.println();
        chayThu("ArrayBlockingQueue", new KhoArrayBlockingQueue(CauHinh.SUC_CHUA));
        System.out.println();

        System.out.println("Độ dài mã nguồn (không tính dòng trống và dòng chú thích):");
        System.out.println("  Kho.java                  : " + demDong("Kho.java") + " dòng");
        System.out.println("  KhoArrayBlockingQueue.java: " + demDong("KhoArrayBlockingQueue.java") + " dòng");
        System.out.println();
        System.out.println("Nhận xét:");
        System.out.println("  - Kho tự viết phải tự dùng synchronized + while + wait()/notifyAll(),");
        System.out.println("    tự kiểm tra lại điều kiện sau mỗi lần được đánh thức.");
        System.out.println("  - ArrayBlockingQueue lo phần chờ và đánh thức, nên lớp cài đặt ngắn hơn");
        System.out.println("    và không cần wait()/notifyAll().");
        System.out.println("  - Cả hai cho cùng kết quả: PUT = GET + tồn kho, không mã trùng.");
    }

    private static void chayThu(String ten, IKho kho) throws InterruptedException {
        System.out.println("=== " + ten + " ===");
        ThongKe thongKe = new ThongKe();
        AtomicInteger dem = new AtomicInteger();
        List<Thread> ds = new ArrayList<>();
        long batDau = System.currentTimeMillis();

        for (int p = 1; p <= SO_PRODUCER; p++) {
            final int soP = p;
            ds.add(new Thread(() -> {
                for (int i = 0; i < SO_HANG_MOI_BEN; i++) {
                    String ma = CauHinh.TIEN_TO_MA_HANG + "-P" + soP + "-" + String.format("%03d", dem.incrementAndGet());
                    try {
                        kho.datHang(ma, "Producer-" + soP, "local");
                        thongKe.ghiPut(ma);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }, "Producer-" + soP));
        }
        for (int c = 1; c <= SO_CONSUMER; c++) {
            final int soC = c;
            ds.add(new Thread(() -> {
                for (int i = 0; i < SO_HANG_MOI_BEN; i++) {
                    try {
                        String ma = kho.layHang("Consumer-" + soC, "local");
                        thongKe.ghiGet(ma);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }, "Consumer-" + soC));
        }

        for (Thread t : ds) {
            t.start();
        }
        for (Thread t : ds) {
            t.join();
        }

        long thoiGian = System.currentTimeMillis() - batDau;
        System.out.println(thongKe.baoCao(kho));
        System.out.println("Thời gian chạy: " + thoiGian + " ms");
    }

    /** Đếm dòng mã thực (bỏ dòng trống và dòng chỉ có chú thích). */
    private static int demDong(String tenFile) {
        List<Path> ungVien = new ArrayList<>();
        // Tìm ngược lên vài cấp từ thư mục đang chạy
        Path goc = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int i = 0; i < 4 && goc != null; i++) {
            ungVien.add(goc.resolve("src").resolve("bt01").resolve(tenFile));
            goc = goc.getParent();
        }
        // Tìm ngược lên từ thư mục chứa file .class (build/classes)
        try {
            Path cs = Path.of(SoSanhKho.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI());
            Path goc2 = Files.isDirectory(cs) ? cs : cs.getParent();
            for (int i = 0; i < 5 && goc2 != null; i++) {
                ungVien.add(goc2.resolve("src").resolve("bt01").resolve(tenFile));
                goc2 = goc2.getParent();
            }
        } catch (Exception ignored) {
            // không tìm được thì bỏ qua
        }
        for (Path p : ungVien) {
            if (Files.isRegularFile(p)) {
                try {
                    int dem = 0;
                    for (String dong : Files.readAllLines(p)) {
                        String t = dong.trim();
                        if (!t.isEmpty() && !t.startsWith("//") && !t.startsWith("*")
                                && !t.startsWith("/*")) {
                            dem++;
                        }
                    }
                    return dem;
                } catch (Exception e) {
                    return -1;
                }
            }
        }
        return -1;
    }
}
