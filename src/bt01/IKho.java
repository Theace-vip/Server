package bt01;

import java.util.List;

/**
 * Kho hàng dùng chung giữa các tuyến phục vụ.
 * Có 3 cách cài đặt: Kho (synchronized), KhoArrayBlockingQueue, KhoKhongAnToan.
 */
public interface IKho {

    /** Thêm 1 hàng vào kho. Chờ nếu kho đầy. */
    void datHang(String maHang, String tenTuyen, String ipClient) throws InterruptedException;

    /** Lấy 1 hàng khỏi kho. Chờ nếu kho trống. */
    String layHang(String tenTuyen, String ipClient) throws InterruptedException;

    /**
     * Trả lại hàng đã lấy ra nhưng gửi cho client thất bại.
     * Không ném InterruptedException: hàng phải được trả lại kể cả khi tuyến bị dừng,
     * để không bị mất hàng.
     */
    void traLai(String maHang, String tenTuyen, String ipClient);

    /** Danh sách mã hàng đang có trong kho, theo thứ tự. */
    List<String> danhSach();

    /** Số hàng hiện có. */
    int soLuong();

    /** Sức chứa N. */
    int sucChua();

    /** Tên cách cài đặt, dùng cho log và báo cáo. */
    String tenKieu();
}
