package bt01.chung;
import bt01.kho.IKho;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Đếm và kiểm tra hàng hóa: tổng PUT, tổng GET, tồn kho, mã bị lấy trùng, mã bị mất.
 */
public class ThongKe {

    private final AtomicInteger tongPut = new AtomicInteger();
    private final AtomicInteger tongGet = new AtomicInteger();

    private final Set<String> maDaPut = ConcurrentHashMap.newKeySet();
    private final List<String> putTrung = Collections.synchronizedList(new ArrayList<>());

    private final Set<String> maDaLay = ConcurrentHashMap.newKeySet();
    private final List<String> getTrung = Collections.synchronizedList(new ArrayList<>());

    /** Ghi nhận một lần thêm hàng thành công. */
    public void ghiPut(String maHang) {
        tongPut.incrementAndGet();
        if (!maDaPut.add(maHang)) {
            putTrung.add(maHang);
        }
    }

    /** Ghi nhận một lần lấy hàng đã gửi thành công cho client. */
    public void ghiGet(String maHang) {
        tongGet.incrementAndGet();
        if (!maDaLay.add(maHang)) {
            getTrung.add(maHang);
        }
    }

    public int tongPut() {
        return tongPut.get();
    }

    public int tongGet() {
        return tongGet.get();
    }

    /** Danh sách mã đã gửi cho Consumer, dùng để đối chiếu giữa các máy. */
    public List<String> maDaTra() {
        return new ArrayList<>(maDaLay);
    }

    /** Báo cáo thống kê và kết quả kiểm tra. */
    public String baoCao(IKho kho) {
        List<String> trongKho = kho.danhSach();
        int ton = kho.soLuong();
        int put = tongPut.get();
        int get = tongGet.get();

        List<String> maMat = new ArrayList<>();
        for (String ma : new LinkedHashSet<>(maDaPut)) {
            if (!maDaLay.contains(ma) && !trongKho.contains(ma)) {
                maMat.add(ma);
            }
        }

        boolean canBang = put == get + ton;

        StringBuilder sb = new StringBuilder();
        sb.append("===== THỐNG KÊ KHO HÀNG (nhóm ").append(CauHinh.MA_NHOM).append(") =====")
                .append(System.lineSeparator());
        sb.append("Kiểu kho        : ").append(kho.tenKieu()).append(System.lineSeparator());
        sb.append("Sức chứa N      : ").append(kho.sucChua()).append(System.lineSeparator());
        sb.append("Tổng PUT        : ").append(put).append(System.lineSeparator());
        sb.append("Tổng GET        : ").append(get).append(System.lineSeparator());
        sb.append("Tồn kho         : ").append(ton).append("/").append(kho.sucChua())
                .append(" ").append(trongKho).append(System.lineSeparator());
        sb.append("Kiểm tra        : PUT = GET + tồn kho -> ")
                .append(canBang ? "ĐÚNG (" + put + " = " + get + " + " + ton + ")" : "SAI")
                .append(System.lineSeparator());
        sb.append("Mã PUT trùng    : ").append(putTrung.size())
                .append(putTrung.isEmpty() ? "" : " " + rutGon(putTrung)).append(System.lineSeparator());
        sb.append("Mã GET trùng    : ").append(getTrung.size())
                .append(getTrung.isEmpty() ? "" : " " + rutGon(getTrung)).append(System.lineSeparator());
        sb.append("Mã bị mất       : ").append(maMat.size())
                .append(maMat.isEmpty() ? "" : " " + rutGon(maMat)).append(System.lineSeparator());
        sb.append("Kết luận        : ")
                .append(canBang && getTrung.isEmpty() && maMat.isEmpty()
                        ? "không có mã hàng bị lấy trùng, không bỏ sót"
                        : "CÓ LỖI – có mã bị lấy trùng hoặc bị mất")
                .append(System.lineSeparator());
        return sb.toString();
    }

    private static String rutGon(List<String> ds) {
        if (ds.size() <= 10) {
            return ds.toString();
        }
        return ds.subList(0, 10).toString() + " ... (" + ds.size() + " mã)";
    }
}
