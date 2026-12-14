package bt01.client;

import bt01.chung.CauHinhMang;

import java.util.List;

/**
 * Client Consumer chạy ở console.
 *
 * R3 – Địa chỉ server lấy từ --host/--port, từ tệp --config, hoặc từ tham số vị trí đầu.
 * R6 – Kết nối có timeout và tự kết nối lại do {@link PhienConsumer} xử lý.
 *
 * Cách chạy: java bt01.client.ConsumerClient [--host &lt;ip&gt;] [--port &lt;cổng&gt;]
 *            [--config &lt;tệp&gt;] [tên-consumer] [số-lần, 0 = vô hạn]
 */
public class ConsumerClient {

    public static void main(String[] args) {
        if (CauHinhMang.coYeuCauTroGiup(args)) {
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        CauHinhMang mang;
        try {
            mang = CauHinhMang.doc(args);
        } catch (IllegalArgumentException e) {
            System.out.println("[Consumer] " + e.getMessage());
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        List<String> conLai = mang.thamSoTuDo();
        String ten = conLai.size() > 0 ? conLai.get(0) : "C1";
        int soLan = 0; // 0 = lấy mãi
        if (conLai.size() > 1) {
            try {
                soLan = Integer.parseInt(conLai.get(1));
            } catch (NumberFormatException e) {
                System.out.println("[Consumer] Số lần lấy không hợp lệ: " + conLai.get(1));
                System.out.println(CauHinhMang.huongDan());
                return;
            }
            if (soLan < 0) {
                System.out.println("[Consumer] Số lần lấy phải >= 0");
                return;
            }
        }

        System.out.println("[Consumer " + ten + "] Bắt đầu");
        new PhienConsumer(mang, ten, soLan,
                dong -> System.out.println("[Consumer " + ten + "] " + dong)).run();
    }
}
