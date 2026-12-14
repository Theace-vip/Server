package bt01.client;

import bt01.chung.CauHinh;
import bt01.chung.CauHinhMang;
import bt01.chung.GiaoThuc;

import java.io.IOException;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Một phiên Monitor: đăng ký với server qua TCP, nhận gói UDP "KHO k/N" mỗi giây,
 * báo số hàng trong kho và báo "mất tín hiệu" nếu quá 3 giây không nhận gói.
 *
 * Giao diện đăng ký NguoiNghe để vẽ biểu đồ; console in biểu đồ bằng ký tự.
 */
public class PhienMonitor implements Runnable {

    /** Nơi nhận kết quả cập nhật của Monitor. */
    public interface NguoiNghe {

        void capNhatKho(int k, int n);

        void matTinHieu(long giay);
    }

    private final CauHinhMang mang;
    private final int congUdp;
    private final Consumer<String> log;
    private final NguoiNghe nguoiNghe;
    private volatile boolean dung;
    private DatagramSocket udp;
    private Socket tcp;

    public PhienMonitor(CauHinhMang mang, int congUdp, Consumer<String> log, NguoiNghe nguoiNghe) {
        this.mang = mang;
        this.congUdp = congUdp;
        this.log = log;
        this.nguoiNghe = nguoiNghe;
    }

    /** Dừng Monitor: đóng cổng UDP và kết nối TCP. */
    public void yeuCauDung() {
        dung = true;
        if (udp != null) {
            udp.close();
        }
        if (tcp != null) {
            try {
                tcp.close();
            } catch (IOException ignored) {
                // bỏ qua
            }
        }
    }

    @Override
    public void run() {
        log.accept(mang.moTa());
        try {
            udp = new DatagramSocket(congUdp);
        } catch (BindException e) {
            ghi("Không mở được cổng UDP " + congUdp
                    + " (cổng đang bị chương trình khác dùng). Chọn một cổng UDP khác.");
            return;
        } catch (IOException e) {
            ghi("Lỗi mạng: " + e.getMessage());
            return;
        }

        try {
            tcp = PhienProducer.ketNoi(mang);
            // R6: nhận UDP bằng setSoTimeout, mỗi lần chờ tối đa 500 ms rồi kiểm tra mất tín hiệu
            udp.setSoTimeout(CauHinh.THOI_GIAN_CHO_UDP_MS);

            GiaoThuc kenh = new GiaoThuc(tcp);
            ghi(GiaoThuc.moTaDiaChi(tcp));
            ghi("Dòng chào: " + kenh.nhan());
            tcp.setSoTimeout(0);
            ghi("Lắng nghe UDP trên cổng " + congUdp);

            // Đăng ký: server lấy IP từ kết nối TCP này, cổng UDP do Monitor khai báo
            kenh.gui("MONITOR " + congUdp);
            String phanHoi = kenh.nhan();
            ghi("Đăng ký: " + phanHoi);
            if (phanHoi.startsWith("ERR")) {
                ghi("Server từ chối đăng ký, dừng Monitor.");
                return;
            }

            byte[] dem = new byte[256];
            long lanCuoi = System.currentTimeMillis();
            boolean dangMatTinHieu = false;
            int k = 0;
            int n = CauHinh.SUC_CHUA;

            while (!dung) {
                DatagramPacket goi = new DatagramPacket(dem, dem.length);
                try {
                    udp.receive(goi);
                    String noiDung = new String(goi.getData(), 0, goi.getLength(),
                            StandardCharsets.UTF_8).trim();
                    lanCuoi = System.currentTimeMillis();
                    if (dangMatTinHieu) {
                        ghi("Đã có tín hiệu trở lại từ server");
                    }
                    dangMatTinHieu = false;

                    String[] phan = noiDung.split("\\s+");
                    if (phan.length >= 2 && phan[0].equalsIgnoreCase("KHO")) {
                        String[] so = phan[1].split("/");
                        try {
                            k = Integer.parseInt(so[0]);
                            n = Integer.parseInt(so[1]);
                        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                            // giữ giá trị cũ nếu gói sai định dạng
                        }
                    }
                    if (nguoiNghe != null) {
                        nguoiNghe.capNhatKho(k, n);
                    }
                } catch (SocketTimeoutException e) {
                    if (!dangMatTinHieu
                            && System.currentTimeMillis() - lanCuoi > CauHinh.MUC_MAT_TIN_HIEU_MS) {
                        dangMatTinHieu = true;
                        long giay = (System.currentTimeMillis() - lanCuoi) / 1000;
                        ghi("MẤT TÍN HIỆU – đã " + giay + " giây không nhận gói UDP từ server");
                        if (nguoiNghe != null) {
                            nguoiNghe.matTinHieu(giay);
                        }
                    }
                } catch (IOException e) {
                    if (!dung) {
                        ghi("Lỗi nhận gói UDP: " + e.getMessage());
                    }
                    return;
                }
            }
        } catch (IOException e) {
            if (!dung) {
                String lyDo = e instanceof SocketTimeoutException
                        ? "hết thời gian chờ kết nối (" + CauHinh.THOI_GIAN_KET_NOI_MS / 1000 + " giây)"
                        : e.getMessage();
                ghi("MẤT KẾT NỐI – không kết nối được tới server "
                        + mang.mayChu() + ":" + mang.cong() + " (" + lyDo + ")");
            }
        } finally {
            yeuCauDung();
        }
    }

    private void ghi(String dong) {
        log.accept(dong);
    }

    /** Biểu đồ kho dạng ký tự: KHO [###..] k/N (dùng cho console). */
    public static String veBieuDo(int k, int n) {
        StringBuilder sb = new StringBuilder("KHO [");
        for (int i = 0; i < n; i++) {
            sb.append(i < k ? "#" : ".");
        }
        sb.append("] ").append(k).append("/").append(n);
        return sb.toString();
    }
}
