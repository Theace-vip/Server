package bt01;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Kho cố ý làm SAI, chỉ dùng cho bước demo 6 (SAFE_MODE = false).
 * Lỗi được tạo ra có chủ đích:
 *  - datHang() không kiểm tra sức chứa, nên kho có thể vượt N ô.
 *  - layHang() đọc phần tử đầu rồi mới xóa, có khoảng nghỉ ở giữa, nên hai tuyến
 *    có thể cùng đọc một mã hàng (mã bị lấy trùng) và một mã khác bị bỏ sót.
 * Không dùng bản này khi demo đúng.
 */
public class KhoKhongAnToan implements IKho {

    private final List<String> hang = new CopyOnWriteArrayList<>();
    private final int sucChua;

    public KhoKhongAnToan(int sucChua) {
        this.sucChua = sucChua;
    }

    @Override
    public void datHang(String maHang, String tenTuyen, String ipClient) throws InterruptedException {
        // Không kiểm tra sức chứa: kho đầy thì ghi đè ô đầu, mã cũ bị MẤT
        if (hang.size() >= sucChua) {
            hang.set(0, maHang);
        } else {
            hang.add(maHang);
        }
    }

    @Override
    public String layHang(String tenTuyen, String ipClient) throws InterruptedException {
        while (hang.isEmpty()) {
            Thread.sleep(5);
        }
        String maHang = hang.get(0);  // đọc trước
        Thread.sleep(20);             // khe thời gian để tuyến khác chen vào
        hang.remove(0);               // rồi mới xóa: hai tuyến có thể cùng đọc một mã
        return maHang;
    }

    @Override
    public void traLai(String maHang, String tenTuyen, String ipClient) {
        hang.add(0, maHang);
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
        return "Kho KHÔNG an toàn (không synchronized), N=" + sucChua;
    }
}
