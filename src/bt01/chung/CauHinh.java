package bt01.chung;

/**
 * Tham số riêng của nhóm 05.
 * Nhóm 05 -> cổng TCP 7005, cổng UDP 8005, sức chứa kho N = (5 mod 3) + 1 = 3.
 */
public final class CauHinh {

    /** Mã nhóm 2 chữ số. */
    public static final String MA_NHOM = "05";

    /** Cổng TCP = 7000 + mã nhóm. */
    public static final int CONG_TCP = 7005;

    /** Cổng UDP = 8000 + mã nhóm (dùng cho Monitor). */
    public static final int CONG_UDP = 8005;

    /** Sức chứa kho N = (mã nhóm mod 3) + 1. */
    public static final int SUC_CHUA = 3;

    /** Tên ứng dụng. */
    public static final String TEN_UNG_DUNG = "KhoHang Producer-Consumer";

    /** Dòng chào server in khi khởi động và gửi cho mỗi client khi kết nối. */
    public static final String DONG_CHAO = "[G" + MA_NHOM + "] " + TEN_UNG_DUNG;

    /** Tiền tố mã hàng do Producer sinh ra. */
    public static final String TIEN_TO_MA_HANG = "G" + MA_NHOM;

    /** Chế độ an toàn: true = kho đồng bộ đúng; false = kho cố ý sai để minh họa. */
    public static final boolean SAFE_MODE = true;

    /** Server gửi gói UDP trạng thái kho mỗi 1000 ms. */
    public static final int CHU_KY_GUI_UDP_MS = 1000;

    /** Monitor báo "mất tín hiệu" nếu quá 3000 ms không nhận gói UDP. */
    public static final int MUC_MAT_TIN_HIEU_MS = 3000;

    /** Monitor chờ mỗi gói UDP tối đa 500 ms (setSoTimeout) rồi kiểm tra mất tín hiệu. */
    public static final int THOI_GIAN_CHO_UDP_MS = 500;

    /** Client chờ tối đa 5 giây để mở kết nối TCP tới server (R6). */
    public static final int THOI_GIAN_KET_NOI_MS = 5000;

    /** Client chờ tối đa 5 giây để nhận dòng chào sau khi kết nối. */
    public static final int THOI_GIAN_CHO_CHAO_MS = 5000;

    /** Server đóng phiên nếu client không gửi lệnh trong 120 giây (R6). */
    public static final int THOI_GIAN_CHO_LENH_MS = 120_000;

    /** Khi đang chờ kho, tuyến kiểm tra client còn sống mỗi 3 giây (R6). */
    public static final int THOI_GIAN_KIEM_TRA_KET_NOI_MS = 3000;

    /** Số lần client thử kết nối lại sau khi mất kết nối (R6). */
    public static final int SO_LAN_KET_NOI_LAI = 5;

    /** Client nghỉ 2 giây giữa hai lần kết nối lại (R6). */
    public static final int NGHI_KET_NOI_LAI_MS = 2000;

    private CauHinh() {
    }

    /** Mô tả tham số nhóm, in ra khi khởi động. */
    public static String moTa() {
        return String.join(System.lineSeparator(),
                CauHinh.DONG_CHAO,
                "Mã nhóm          : " + MA_NHOM,
                "Sức chứa kho N   : " + SUC_CHUA + " ô",
                "Cổng TCP         : " + CONG_TCP,
                "Cổng UDP         : " + CONG_UDP);
    }
}
