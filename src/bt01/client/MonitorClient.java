package bt01.client;

import bt01.chung.CauHinhMang;

import java.util.List;

/**
 * Monitor chạy ở console: in biểu đồ kho bằng ký tự mỗi khi nhận gói UDP.
 *
 * R3 – Địa chỉ server lấy từ --host/--port, từ tệp --config, hoặc từ tham số vị trí đầu.
 * Cách chạy: java bt01.client.MonitorClient [--host &lt;ip&gt;] [--port &lt;cổng&gt;]
 *            [--udp &lt;cổng-UDP&gt;] [cổng-UDP] [--config &lt;tệp&gt;]
 * Chú ý: không chạy Monitor trên cùng máy với Server nếu dùng cùng cổng 8005.
 */
public class MonitorClient {

    public static void main(String[] args) {
        if (CauHinhMang.coYeuCauTroGiup(args)) {
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        CauHinhMang mang;
        try {
            mang = CauHinhMang.doc(args);
        } catch (IllegalArgumentException e) {
            System.out.println("[Monitor] " + e.getMessage());
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        List<String> conLai = mang.thamSoTuDo();
        int congUdp = mang.congUdp();
        if (!conLai.isEmpty()) {
            try {
                congUdp = Integer.parseInt(conLai.get(0));
            } catch (NumberFormatException e) {
                System.out.println("[Monitor] Cổng UDP không hợp lệ: " + conLai.get(0));
                System.out.println(CauHinhMang.huongDan());
                return;
            }
        }
        if (congUdp < 1 || congUdp > 65535) {
            System.out.println("[Monitor] Cổng UDP phải trong khoảng 1–65535: " + congUdp);
            return;
        }

        PhienMonitor.NguoiNghe inBieuDo = new PhienMonitor.NguoiNghe() {
            @Override
            public void capNhatKho(int k, int n) {
                System.out.println(PhienMonitor.veBieuDo(k, n));
            }

            @Override
            public void matTinHieu(long giay) {
                // PhienMonitor đã in dòng MẤT TÍN HIỆU
            }
        };

        System.out.println("[Monitor] Bắt đầu");
        new PhienMonitor(mang, congUdp,
                dong -> System.out.println("[Monitor] " + dong), inBieuDo).run();
    }
}
