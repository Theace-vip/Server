package bt01.chung;

import java.io.IOException;
import java.io.Reader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Địa chỉ server của tiến trình client (yêu cầu R3).
 * Client nhận địa chỉ server và cổng theo 1 trong 2 cách:
 *  - tham số dòng lệnh: --host <ip-hoặc-tên-máy> --port <cổng>
 *  - tệp cấu hình: --config <tệp>
 * Kiểu cũ vẫn dùng được: tham số vị trí đầu tiên là địa chỉ server.
 *
 * Thứ tự ưu tiên: --host/--port > tệp cấu hình > tham số vị trí > giá trị mặc định.
 * Khi đã có --host hoặc tệp cấu hình, tham số vị trí đầu tiên là tên client.
 */
public final class CauHinhMang {

    private final String mayChu;
    private final int cong;
    private final int congUdp;
    private final String nguon;
    private final List<String> thamSoTuDo;

    private CauHinhMang(String mayChu, int cong, int congUdp, String nguon,
            List<String> thamSoTuDo) {
        this.mayChu = mayChu;
        this.cong = cong;
        this.congUdp = congUdp;
        this.nguon = nguon;
        this.thamSoTuDo = thamSoTuDo;
    }

    /** Địa chỉ (IP hoặc tên máy) của server. */
    public String mayChu() {
        return mayChu;
    }

    /** Cổng TCP của server. */
    public int cong() {
        return cong;
    }

    /** Cổng UDP của Monitor (cổng máy client tự mở để nhận gói trạng thái kho). */
    public int congUdp() {
        return congUdp;
    }

    /** Nguồn của cấu hình, dùng để in ra cho người dùng thấy. */
    public String nguon() {
        return nguon;
    }

    /** Các tham số còn lại (tên client, số lần, ...). */
    public List<String> thamSoTuDo() {
        return new ArrayList<>(thamSoTuDo);
    }

    /** In cấu hình kết nối, ví dụ: Server 10.0.0.5:7005 (nguồn: tệp cau-hinh.properties). */
    public String moTa() {
        return "Server " + mayChu + ":" + cong + " (nguồn: " + nguon + ")";
    }

    /** In địa chỉ server đã phân giải và địa chỉ cục bộ của máy đang chạy client. */
    public String moTaKetNoi(Socket socket) {
        return "Server đã phân giải: " + socket.getInetAddress().getHostAddress()
                + ":" + socket.getPort()
                + " | máy này: " + socket.getLocalAddress().getHostAddress()
                + ":" + socket.getLocalPort();
    }

    /** Người dùng gõ --help thì các client in hướng dẫn rồi thoát. */
    public static boolean coYeuCauTroGiup(String[] args) {
        for (String arg : args) {
            String a = arg.toLowerCase();
            if (a.equals("--help") || a.equals("-h") || a.equals("-?")) {
                return true;
            }
        }
        return false;
    }

    /** Hướng dẫn dùng chung cho các client. */
    public static String huongDan() {
        return String.join(System.lineSeparator(),
                "Cách nhận địa chỉ server:",
                "  - Tham số dòng lệnh: --host <ip-hoặc-tên-máy> --port <cổng>",
                "  - Tệp cấu hình    : --config cau-hinh.properties",
                "                      nội dung: may.chu=<ip-hoặc-tên-máy>",
                "                                cong=<cổng TCP>",
                "  - Kiểu cũ         : <ip-server> (cổng mặc định " + CauHinh.CONG_TCP + ")",
                "Ví dụ: java bt01.ProducerClient --host 192.168.1.20 --port "
                        + CauHinh.CONG_TCP + " P1 10");
    }

    /**
     * Đọc cấu hình kết nối từ tham số dòng lệnh và tệp cấu hình.
     *
     * @throws IllegalArgumentException khi tham số hoặc tệp cấu hình không hợp lệ
     */
    public static CauHinhMang doc(String[] args) {
        String mayChu = null;
        Integer cong = null;
        Integer congUdp = null;
        Path tep = null;
        List<String> tuDo = new ArrayList<>();

        for (int i = 0; i < args.length; i++) {
            String ten = args[i];
            switch (ten.toLowerCase()) {
                case "--host":
                    mayChu = giaTri(args, ++i, ten);
                    break;
                case "--port":
                    cong = so(giaTri(args, ++i, ten), ten);
                    break;
                case "--udp":
                    congUdp = so(giaTri(args, ++i, ten), ten);
                    break;
                case "--config":
                    tep = Path.of(giaTri(args, ++i, ten));
                    break;
                default:
                    tuDo.add(ten);
                    break;
            }
        }

        String nguon = mayChu != null ? "tham số dòng lệnh" : "giá trị mặc định";

        if (tep != null) {
            Properties p = docTep(tep);
            if (mayChu == null) {
                mayChu = khoa(p, "may.chu");
                nguon = "tệp " + tep;
            }
            if (cong == null) {
                cong = soTrongTep(p, tep, "cong");
            }
            if (congUdp == null) {
                congUdp = soTrongTep(p, tep, "cong.udp");
            }
        }

        // Kiểu cũ: tham số vị trí đầu tiên là địa chỉ server.
        if (mayChu == null && !tuDo.isEmpty()) {
            mayChu = tuDo.remove(0);
            nguon = "tham số vị trí";
        }
        if (mayChu == null) {
            mayChu = "127.0.0.1";
        }
        mayChu = mayChu.trim();
        if (mayChu.isEmpty()) {
            throw new IllegalArgumentException("Địa chỉ server rỗng");
        }

        int congCuoi = cong != null ? cong : CauHinh.CONG_TCP;
        int congUdpCuoi = congUdp != null ? congUdp : CauHinh.CONG_UDP;
        kiemTraCong(congCuoi, "TCP");
        kiemTraCong(congUdpCuoi, "UDP");

        return new CauHinhMang(mayChu, congCuoi, congUdpCuoi, nguon, tuDo);
    }

    /** Đọc tệp cấu hình; tệp phải có khóa may.chu. */
    private static Properties docTep(Path tep) {
        if (!Files.isRegularFile(tep)) {
            throw new IllegalArgumentException("Không thấy tệp cấu hình: "
                    + tep.toAbsolutePath());
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(tep, StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Không đọc được tệp cấu hình "
                    + tep + ": " + e.getMessage());
        }
        if (khoa(p, "may.chu") == null) {
            throw new IllegalArgumentException("Tệp cấu hình " + tep
                    + " thiếu khóa may.chu=<ip-hoặc-tên-máy>");
        }
        return p;
    }

    /** Giá trị của một khóa trong tệp, null nếu không có hoặc rỗng. */
    private static String khoa(Properties p, String ten) {
        String v = p.getProperty(ten);
        return v == null || v.trim().isEmpty() ? null : v.trim();
    }

    private static Integer soTrongTep(Properties p, Path tep, String ten) {
        String v = khoa(p, ten);
        if (v == null) {
            return null;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Giá trị \"" + v + "\" của " + ten
                    + " trong tệp " + tep + " phải là số");
        }
    }

    private static String giaTri(String[] args, int i, String tenThamSo) {
        if (i >= args.length) {
            throw new IllegalArgumentException("Tham số " + tenThamSo + " cần một giá trị");
        }
        return args[i];
    }

    private static int so(String giaTri, String tenThamSo) {
        try {
            return Integer.parseInt(giaTri.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Tham số " + tenThamSo
                    + " phải là số, nhận được: " + giaTri);
        }
    }

    private static void kiemTraCong(int cong, String loai) {
        if (cong < 1 || cong > 65535) {
            throw new IllegalArgumentException("Cổng " + loai
                    + " phải trong khoảng 1–65535, nhận được: " + cong);
        }
    }
}
