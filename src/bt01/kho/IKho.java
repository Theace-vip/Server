package bt01.kho;

import java.util.List;

/**
 * Kho hàng dùng chung giữa các tuyến phục vụ.
 * Có 3 cách cài đặt: Kho (synchronized), KhoArrayBlockingQueue, KhoKhongAnToan.
 *
 * R6 – Xử lý lỗi mạng: hai hàm thêm/lấy hàng có thời gian chờ tối đa,
 * để tuyến phục vụ còn kiểm tra client có mất mạng hay không.
 */
public interface IKho {

    /**
     * Thêm 1 hàng vào kho. Chờ nếu kho đầy.
     * Trả về false nếu chờ quá choToiDaMs mà kho vẫn đầy (choToiDaMs = 0: chờ mãi).
     */
    boolean datHang(String maHang, String tenTuyen, String ipClient, int choToiDaMs)
            throws InterruptedException;

    /**
     * Lấy 1 hàng khỏi kho. Chờ nếu kho trống.
     * Trả về null nếu chờ quá choToiDaMs mà kho vẫn trống (choToiDaMs = 0: chờ mãi).
     */
    String layHang(String tenTuyen, String ipClient, int choToiDaMs) throws InterruptedException;

    /** Thêm 1 hàng vào kho, chờ mãi khi kho đầy. */
    default void datHang(String maHang, String tenTuyen, String ipClient)
            throws InterruptedException {
        datHang(maHang, tenTuyen, ipClient, 0);
    }

    /** Lấy 1 hàng khỏi kho, chờ mãi khi kho trống. */
    default String layHang(String tenTuyen, String ipClient) throws InterruptedException {
        return layHang(tenTuyen, ipClient, 0);
    }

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
