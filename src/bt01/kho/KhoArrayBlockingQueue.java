package bt01.kho;
import bt01.chung.NhatKy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Kho cài đặt bằng ArrayBlockingQueue (phần nâng cao).
 * Không cần synchronized, wait() hay notifyAll() vì BlockingQueue tự lo.
 */
public class KhoArrayBlockingQueue implements IKho {

    private final BlockingQueue<String> hang;
    private final int sucChua;

    public KhoArrayBlockingQueue(int sucChua) {
        this.sucChua = sucChua;
        this.hang = new ArrayBlockingQueue<>(sucChua);
    }

    @Override
    public boolean datHang(String maHang, String tenTuyen, String ipClient, int choToiDaMs)
            throws InterruptedException {
        long hetHan = choToiDaMs <= 0 ? Long.MAX_VALUE : System.currentTimeMillis() + choToiDaMs;
        boolean daBao = false;
        // offer có hạn thời gian để biết "có phải chờ" mà vẫn ghi được log
        while (true) {
            long conLai = hetHan - System.currentTimeMillis();
            if (conLai <= 0) {
                return false; // kho vẫn đầy sau thời gian chờ
            }
            if (hang.offer(maHang, Math.min(conLai, 200), TimeUnit.MILLISECONDS)) {
                return true;
            }
            if (!daBao) {
                NhatKy.ghi(tenTuyen + " chờ – kho đầy (" + hang.size() + "/" + sucChua
                        + ") ip=" + ipClient);
                daBao = true;
            }
        }
    }

    @Override
    public String layHang(String tenTuyen, String ipClient, int choToiDaMs)
            throws InterruptedException {
        long hetHan = choToiDaMs <= 0 ? Long.MAX_VALUE : System.currentTimeMillis() + choToiDaMs;
        boolean daBao = false;
        while (true) {
            long conLai = hetHan - System.currentTimeMillis();
            if (conLai <= 0) {
                return null; // kho vẫn trống sau thời gian chờ
            }
            String maHang = hang.poll(Math.min(conLai, 200), TimeUnit.MILLISECONDS);
            if (maHang != null) {
                return maHang;
            }
            if (!daBao) {
                NhatKy.ghi(tenTuyen + " chờ – kho trống (0/" + sucChua + ") ip=" + ipClient);
                daBao = true;
            }
        }
    }

    @Override
    public void traLai(String maHang, String tenTuyen, String ipClient) {
        boolean daBao = false;
        while (true) {
            try {
                if (hang.offer(maHang, 200, TimeUnit.MILLISECONDS)) {
                    return;
                }
            } catch (InterruptedException e) {
                // Tuyến bị dừng khi đang trả hàng: thử trả ngay, không chờ
                Thread.currentThread().interrupt();
                break;
            }
            if (!daBao) {
                NhatKy.ghi(tenTuyen + " chờ – kho đầy khi trả lại " + maHang
                        + " (" + hang.size() + "/" + sucChua + ") ip=" + ipClient);
                daBao = true;
            }
        }
        if (!hang.offer(maHang)) {
            NhatKy.ghi(tenTuyen + " cảnh báo: không trả lại được " + maHang
                    + " vì kho đầy (" + hang.size() + "/" + sucChua + ")");
        }
    }

    @Override
    public List<String> danhSach() {
        return new ArrayList<>(hang);
    }

    @Override
    public int soLuong() {
        return hang.size();
    }

    @Override
    public int sucChua() {
        return sucChua;
    }

    @Override
    public String tenKieu() {
        return "ArrayBlockingQueue, N=" + sucChua;
    }
}
