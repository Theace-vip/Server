package bt01.kho;
import bt01.chung.NhatKy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Kho (CubbyHole mở rộng) đồng bộ bằng synchronized + wait()/notifyAll().
 * Không thêm khi kho đầy, không lấy khi kho trống, mỗi mã hàng chỉ lấy một lần.
 */
public class Kho implements IKho {

    private final Deque<String> hang = new ArrayDeque<>();
    private final int sucChua;
    private int soLanChoDay;
    private int soLanChoTrong;

    public Kho(int sucChua) {
        if (sucChua < 1) {
            throw new IllegalArgumentException("Sức chứa phải lớn hơn 0");
        }
        this.sucChua = sucChua;
    }

    @Override
    public synchronized boolean datHang(String maHang, String tenTuyen, String ipClient,
            int choToiDaMs) throws InterruptedException {
        long hetHan = choToiDaMs <= 0 ? Long.MAX_VALUE : System.currentTimeMillis() + choToiDaMs;
        boolean daBao = false;
        while (hang.size() >= sucChua) {
            long conLai = hetHan - System.currentTimeMillis();
            if (conLai <= 0) {
                notifyAll();
                return false; // kho vẫn đầy sau thời gian chờ
            }
            if (!daBao) {
                soLanChoDay++;
                NhatKy.ghi(tenTuyen + " chờ – kho đầy (" + hang.size() + "/" + sucChua
                        + ") ip=" + ipClient);
                daBao = true;
            }
            wait(conLai); // phải kiểm tra lại điều kiện sau khi được đánh thức
        }
        hang.addLast(maHang);
        notifyAll(); // đánh thức cả Producer đang chờ chỗ và Consumer đang chờ hàng
        return true;
    }

    @Override
    public synchronized String layHang(String tenTuyen, String ipClient, int choToiDaMs)
            throws InterruptedException {
        long hetHan = choToiDaMs <= 0 ? Long.MAX_VALUE : System.currentTimeMillis() + choToiDaMs;
        boolean daBao = false;
        while (hang.isEmpty()) {
            long conLai = hetHan - System.currentTimeMillis();
            if (conLai <= 0) {
                notifyAll();
                return null; // kho vẫn trống sau thời gian chờ
            }
            if (!daBao) {
                soLanChoTrong++;
                NhatKy.ghi(tenTuyen + " chờ – kho trống (0/" + sucChua + ") ip=" + ipClient);
                daBao = true;
            }
            wait(conLai);
        }
        String maHang = hang.removeFirst();
        notifyAll();
        return maHang;
    }

    @Override
    public synchronized void traLai(String maHang, String tenTuyen, String ipClient) {
        while (hang.size() >= sucChua) {
            soLanChoDay++;
            NhatKy.ghi(tenTuyen + " chờ – kho đầy khi trả lại " + maHang
                    + " (" + hang.size() + "/" + sucChua + ") ip=" + ipClient);
            try {
                wait();
            } catch (InterruptedException e) {
                // Tuyến bị dừng khi đang trả hàng: vẫn trả để không mất hàng
                Thread.currentThread().interrupt();
                break;
            }
        }
        hang.addFirst(maHang); // trả lại đúng vị trí đầu kho
        if (hang.size() > sucChua) {
            NhatKy.ghi(tenTuyen + " cảnh báo: kho vượt sức chứa khi trả lại " + maHang
                    + " (" + hang.size() + "/" + sucChua + ")");
        }
        notifyAll();
    }

    @Override
    public synchronized List<String> danhSach() {
        return new ArrayList<>(hang);
    }

    @Override
    public synchronized int soLuong() {
        return hang.size();
    }

    @Override
    public int sucChua() {
        return sucChua;
    }

    /** Số lần phải chờ vì kho đầy. */
    public synchronized int soLanChoDay() {
        return soLanChoDay;
    }

    /** Số lần phải chờ vì kho trống. */
    public synchronized int soLanChoTrong() {
        return soLanChoTrong;
    }

    @Override
    public String tenKieu() {
        return "Kho tự viết (synchronized + wait/notifyAll), N=" + sucChua;
    }
}
