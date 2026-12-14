package bt01.ui;

import bt01.chung.CauHinh;
import bt01.chung.NhatKy;
import bt01.kho.IKho;
import bt01.kho.Kho;
import bt01.kho.KhoArrayBlockingQueue;
import bt01.kho.KhoKhongAnToan;
import bt01.server.KhoServer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.io.IOException;
import java.net.BindException;
import java.util.List;

/** Cửa sổ Server: bật/tắt server, xem kho, thống kê và nhật ký. */
public class ManHinhServer extends JPanel {

    private static final String[] KIEU_KHO = {
        "Kho tự viết (synchronized)", "ArrayBlockingQueue", "Không an toàn (demo lỗi)"
    };

    private final JComboBox<String> chonKieu = new JComboBox<>(KIEU_KHO);
    private final JSpinner chonN = ThanhPhanUI.so(CauHinh.SUC_CHUA, 1, 20);
    private final JButton nutBatDau = ThanhPhanUI.nut("Bắt đầu server");
    private final JButton nutDung = ThanhPhanUI.nut("Dừng server");
    private final JButton nutThongKe = ThanhPhanUI.nut("Xem thống kê");
    private final JButton nutXoaLog = ThanhPhanUI.nut("Xóa nhật ký");

    private final JTextArea vungLog = ThanhPhanUI.vungLog();
    private final JLabel nhanTrangThai = new JLabel("Chưa chạy");
    private final JLabel nhanPut = new JLabel("0");
    private final JLabel nhanGet = new JLabel("0");
    private final JLabel nhanTon = new JLabel("0/3");
    private final JLabel nhanKetLuan = new JLabel("–");
    private final JLabel nhanKetNoi = new JLabel("Kết nối: 0   Monitor: 0");
    private final BangKho bangKho = new BangKho();

    private final NhatKy.NguoiNhan nguoiNhanLog
            = dong -> SwingUtilities.invokeLater(() -> ThanhPhanUI.themDong(vungLog, dong));

    private KhoServer server;

    public ManHinhServer() {
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        add(taoThanhDieuKhien(), BorderLayout.NORTH);
        add(taoNoiDung(), BorderLayout.CENTER);
        add(taoThanhTrangThai(), BorderLayout.SOUTH);

        nutBatDau.addActionListener(e -> batDau());
        nutDung.addActionListener(e -> dung());
        nutThongKe.addActionListener(e -> {
            if (server != null) {
                server.inBaoCaoNgay("Yêu cầu từ giao diện");
            } else {
                ThanhPhanUI.themDong(vungLog, "Server chưa chạy.");
            }
        });
        nutXoaLog.addActionListener(e -> vungLog.setText(""));

        NhatKy.themNguoiNhan(nguoiNhanLog);
        datTrangThai("Chưa chạy", ThanhPhanUI.MAU_DUNG);
        capNhatNut();

        Timer dongHo = new Timer(400, e -> capNhat());
        dongHo.start();
    }

    private JPanel taoThanhDieuKhien() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JPanel dong1 = ThanhPhanUI.hangNgang(
                new JLabel("Kiểu kho:"), chonKieu,
                new JLabel("Sức chứa N:"), chonN,
                nutBatDau, nutDung, nutThongKe, nutXoaLog);

        JLabel thongTin = new JLabel("Cổng TCP " + CauHinh.CONG_TCP
                + " · Cổng UDP " + CauHinh.CONG_UDP + " (cho Monitor) · Dòng chào: "
                + CauHinh.DONG_CHAO);
        thongTin.setBorder(new EmptyBorder(2, 8, 4, 4));

        p.add(dong1);
        p.add(thongTin);
        return p;
    }

    private JSplitPane taoNoiDung() {
        JPanel trai = new JPanel();
        trai.setLayout(new BoxLayout(trai, BoxLayout.Y_AXIS));
        trai.setBorder(new EmptyBorder(0, 0, 0, 6));

        JPanel khungKho = new JPanel(new BorderLayout());
        khungKho.setBorder(BorderFactory.createTitledBorder("Kho hàng"));
        khungKho.add(bangKho, BorderLayout.CENTER);
        khungKho.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 140));
        khungKho.setAlignmentX(LEFT_ALIGNMENT);

        JPanel soLieu = new JPanel(new GridLayout(0, 2, 6, 4));
        soLieu.setBorder(BorderFactory.createTitledBorder("Thống kê"));
        soLieu.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 190));
        soLieu.setAlignmentX(LEFT_ALIGNMENT);
        soLieu.add(new JLabel("Tổng PUT:"));
        soLieu.add(nhanPut);
        soLieu.add(new JLabel("Tổng GET:"));
        soLieu.add(nhanGet);
        soLieu.add(new JLabel("Tồn kho:"));
        soLieu.add(nhanTon);
        soLieu.add(new JLabel("Kiểm tra PUT = GET + tồn:"));
        soLieu.add(nhanKetLuan);
        soLieu.add(new JLabel("Kết nối đang phục vụ:"));
        soLieu.add(nhanKetNoi);

        trai.add(khungKho);
        trai.add(soLieu);

        JPanel khungLog = new JPanel(new BorderLayout());
        khungLog.setBorder(BorderFactory.createTitledBorder("Nhật ký server"));
        khungLog.add(ThanhPhanUI.cuon(vungLog), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, trai, khungLog);
        split.setResizeWeight(0.4);
        split.setBorder(null);
        return split;
    }

    private JPanel taoThanhTrangThai() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(4, 4, 0, 4));
        p.add(nhanTrangThai, BorderLayout.WEST);
        return p;
    }

    private void batDau() {
        if (server != null) {
            return;
        }
        int n = (Integer) chonN.getValue();
        int kieu = chonKieu.getSelectedIndex();
        IKho kho = switch (kieu) {
            case 1 ->
                new KhoArrayBlockingQueue(n);
            case 2 ->
                new KhoKhongAnToan(n);
            default ->
                new Kho(n);
        };

        try {
            server = new KhoServer(kho, kieu != 2);
        } catch (BindException e) {
            ThanhPhanUI.baoLoi(this, "Không mở được cổng TCP " + CauHinh.CONG_TCP
                    + ". Có thể một server khác đang chạy hoặc cổng bị chương trình khác chiếm.");
            server = null;
            return;
        } catch (IOException e) {
            ThanhPhanUI.baoLoi(this, "Lỗi khởi động server: " + e.getMessage());
            server = null;
            return;
        }

        server.chayNen();
        datTrangThai("Đang chạy – lắng nghe cổng TCP " + CauHinh.CONG_TCP, ThanhPhanUI.MAU_CHAY);
        capNhatNut();
        capNhat();
    }

    private void dung() {
        if (server == null) {
            return;
        }
        server.dungServer();
        server = null;
        bangKho.dat(CauHinh.SUC_CHUA, List.of());
        datTrangThai("Đã dừng – cổng TCP " + CauHinh.CONG_TCP + " đã đóng", ThanhPhanUI.MAU_DUNG);
        capNhatNut();
    }

    private void capNhatNut() {
        boolean chay = server != null;
        nutBatDau.setEnabled(!chay);
        nutDung.setEnabled(chay);
        nutThongKe.setEnabled(chay);
        chonKieu.setEnabled(!chay);
        chonN.setEnabled(!chay);
    }

    private void datTrangThai(String chu, Color mau) {
        nhanTrangThai.setText(chu);
        nhanTrangThai.setForeground(mau);
    }

    /** Cập nhật kho và số liệu 400 ms một lần. */
    private void capNhat() {
        if (server == null) {
            return;
        }
        IKho kho = server.kho();
        bangKho.dat(kho.sucChua(), kho.danhSach());
        int put = server.thongKe().tongPut();
        int get = server.thongKe().tongGet();
        int ton = kho.soLuong();
        nhanPut.setText(String.valueOf(put));
        nhanGet.setText(String.valueOf(get));
        nhanTon.setText(ton + "/" + kho.sucChua());
        boolean dungSo = put == get + ton;
        nhanKetLuan.setText(dungSo ? "ĐÚNG (" + put + " = " + get + " + " + ton + ")" : "SAI");
        nhanKetLuan.setForeground(dungSo ? ThanhPhanUI.MAU_CHAY : ThanhPhanUI.MAU_LOI);
        nhanKetNoi.setText(server.soKetNoi() + " kết nối, " + server.soMonitor() + " monitor");
    }
}
