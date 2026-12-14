package bt01.ui;

import bt01.chung.CauHinh;
import bt01.chung.CauHinhMang;
import bt01.client.PhienMonitor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Cửa sổ Monitor: đăng ký nhận gói UDP và vẽ kho theo thời gian thực. */
public class ManHinhMonitor extends JPanel {

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JTextField oMayChu = ThanhPhanUI.o("127.0.0.1", 14);
    private final JTextField oCong = ThanhPhanUI.o(String.valueOf(CauHinh.CONG_TCP), 6);
    private final JTextField oCongUdp = ThanhPhanUI.o(String.valueOf(CauHinh.CONG_UDP), 6);

    private final JButton nutBatDau = ThanhPhanUI.nut("Bắt đầu theo dõi");
    private final JButton nutDung = ThanhPhanUI.nut("Dừng");
    private final JButton nutXoaLog = ThanhPhanUI.nut("Xóa nhật ký");

    private final JLabel nhanTrangThai = new JLabel("Chưa chạy");
    private final JLabel nhanSoLuong = new JLabel("–");
    private final BangKho bangKho = new BangKho();
    private final javax.swing.JTextArea vungLog = ThanhPhanUI.vungLog();

    private PhienMonitor monitor;
    private Thread tuyen;

    public ManHinhMonitor() {
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel tren = ThanhPhanUI.hangNgang(
                new JLabel("Máy server:"), oMayChu,
                new JLabel("Cổng TCP:"), oCong,
                new JLabel("Cổng UDP nhận:"), oCongUdp,
                nutBatDau, nutDung, nutXoaLog);

        JPanel giua = new JPanel(new BorderLayout(6, 6));
        JPanel khungKho = new JPanel(new BorderLayout());
        khungKho.setBorder(BorderFactory.createTitledBorder("Trạng thái kho (1 gói/giây)"));
        khungKho.add(bangKho, BorderLayout.CENTER);
        khungKho.add(nhanSoLuong, BorderLayout.SOUTH);

        JPanel khungLog = new JPanel(new BorderLayout());
        khungLog.setBorder(BorderFactory.createTitledBorder("Nhật ký Monitor"));
        khungLog.add(ThanhPhanUI.cuon(vungLog), BorderLayout.CENTER);

        giua.add(khungKho, BorderLayout.NORTH);
        giua.add(khungLog, BorderLayout.CENTER);

        JPanel duoi = new JPanel(new BorderLayout());
        duoi.setBorder(new EmptyBorder(4, 4, 0, 4));
        duoi.add(nhanTrangThai, BorderLayout.WEST);

        add(tren, BorderLayout.NORTH);
        add(giua, BorderLayout.CENTER);
        add(duoi, BorderLayout.SOUTH);

        nutBatDau.addActionListener(e -> batDau());
        nutDung.addActionListener(e -> dung());
        nutXoaLog.addActionListener(e -> vungLog.setText(""));
        nutDung.setEnabled(false);
        datTrangThai("Chưa chạy", ThanhPhanUI.MAU_DUNG);
    }

    private void batDau() {
        if (tuyen != null) {
            return;
        }
        CauHinhMang mang;
        int congUdp;
        try {
            mang = CauHinhMang.doc(new String[]{
                "--host", oMayChu.getText().trim(),
                "--port", oCong.getText().trim()
            });
            congUdp = Integer.parseInt(oCongUdp.getText().trim());
            if (congUdp < 1 || congUdp > 65535) {
                throw new IllegalArgumentException("Cổng UDP phải trong khoảng 1–65535: " + congUdp);
            }
        } catch (IllegalArgumentException e) {
            ThanhPhanUI.baoLoi(this, e.getMessage());
            return;
        }

        java.util.function.Consumer<String> ghi = dong
                -> SwingUtilities.invokeLater(() -> ThanhPhanUI.themDong(vungLog,
                        LocalTime.now().format(GIO) + "  " + dong));

        PhienMonitor.NguoiNghe nguoiNghe = new PhienMonitor.NguoiNghe() {
            @Override
            public void capNhatKho(int k, int n) {
                SwingUtilities.invokeLater(() -> {
                    bangKho.dat(n, layDanhSach(k, n));
                    nhanSoLuong.setText("Kho " + k + "/" + n);
                    nhanSoLuong.setForeground(ThanhPhanUI.MAU_CHAY);
                    datTrangThai("Đang nhận tín hiệu từ " + mang.mayChu() + ":" + mang.cong(),
                            ThanhPhanUI.MAU_CHAY);
                });
            }

            @Override
            public void matTinHieu(long giay) {
                SwingUtilities.invokeLater(() -> {
                    nhanSoLuong.setText("MẤT TÍN HIỆU – " + giay + " giây");
                    nhanSoLuong.setForeground(ThanhPhanUI.MAU_LOI);
                    datTrangThai("Mất tín hiệu UDP", ThanhPhanUI.MAU_LOI);
                });
            }
        };

        monitor = new PhienMonitor(mang, congUdp, ghi, nguoiNghe);
        tuyen = new Thread(monitor, "Monitor");
        tuyen.setDaemon(true);
        tuyen.start();

        datTrangThai("Đang đăng ký Monitor với " + mang.mayChu() + ":" + mang.cong(),
                ThanhPhanUI.MAU_CHAY);
        nutBatDau.setEnabled(false);
        nutDung.setEnabled(true);
        oMayChu.setEnabled(false);
        oCong.setEnabled(false);
        oCongUdp.setEnabled(false);
    }

    /** Tạo danh sách hiển thị: k ô có hàng, phần còn lại trống. */
    private static List<String> layDanhSach(int k, int n) {
        java.util.ArrayList<String> ds = new java.util.ArrayList<>();
        for (int i = 0; i < Math.min(k, n); i++) {
            ds.add("có hàng");
        }
        return ds;
    }

    private void dung() {
        if (monitor != null) {
            monitor.yeuCauDung();
            monitor = null;
        }
        if (tuyen != null) {
            tuyen.interrupt();
            tuyen = null;
        }
        datTrangThai("Đã dừng", ThanhPhanUI.MAU_DUNG);
        nutBatDau.setEnabled(true);
        nutDung.setEnabled(false);
        oMayChu.setEnabled(true);
        oCong.setEnabled(true);
        oCongUdp.setEnabled(true);
        ThanhPhanUI.themDong(vungLog, "Đã yêu cầu dừng.");
    }

    private void datTrangThai(String chu, Color mau) {
        nhanTrangThai.setText(chu);
        nhanTrangThai.setForeground(mau);
    }
}
