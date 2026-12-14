package bt01.client;

import bt01.chung.CauHinhMang;

import java.util.List;

/**
 * Client Producer chạy ở console.
 *
 * R3 – Địa chỉ server lấy từ --host/--port, từ tệp --config, hoặc từ tham số vị trí đầu.
 * R6 – Kết nối có timeout và tự kết nối lại do {@link PhienProducer} xử lý.
 *
 * Cách chạy: java bt01.client.ProducerClient [--host &lt;ip&gt;] [--port &lt;cổng&gt;]
 *            [--config &lt;tệp&gt;] [tên-producer] [số-lần, 0 = vô hạn]
 */
public class ProducerClient {

    public static void main(String[] args) {
        if (CauHinhMang.coYeuCauTroGiup(args)) {
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        CauHinhMang mang;
        try {
            mang = CauHinhMang.doc(args);
        } catch (IllegalArgumentException e) {
            System.out.println("[Producer] " + e.getMessage());
            System.out.println(CauHinhMang.huongDan());
            return;
        }

        List<String> conLai = mang.thamSoTuDo();
        String ten = conLai.size() > 0 ? conLai.get(0) : "P1";
        int soLan = 0; // 0 = gửi mãi
        if (conLai.size() > 1) {
            try {
                soLan = Integer.parseInt(conLai.get(1));
            } catch (NumberFormatException e) {
                System.out.println("[Producer] Số lần gửi không hợp lệ: " + conLai.get(1));
                System.out.println(CauHinhMang.huongDan());
                return;
            }
            if (soLan < 0) {
                System.out.println("[Producer] Số lần gửi phải >= 0");
                return;
            }
        }

        System.out.println("[Producer " + ten + "] Bắt đầu");
        new PhienProducer(mang, ten, soLan,
                dong -> System.out.println("[Producer " + ten + "] " + dong)).run();
    }
}
