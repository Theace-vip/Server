package bt01.ui;

import bt01.chung.CauHinh;
import bt01.chung.CauHinhMang;
import bt01.client.PhienConsumer;
import bt01.client.PhienProducer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Cửa sổ Producer hoặc Consumer (cùng một bố cục, khác hành động). */
public class ManHinhClient extends JPanel {

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final boolean laProducer;
    private final String tenMac;
    private final JTextField oMayChu = ThanhPhanUI.o("127.0.0.1", 14);
    private final JTextField oCong = ThanhPhanUI.o(String.valueOf(CauHinh.CONG_TCP), 6);
    private final JTextField oTen;
    private final JSpinner oSoLan = ThanhPhanUI.so(0, 0, 1_000_000);

    private final JButton nutBatDau;
    private final JButton nutDung = ThanhPhanUI.nut("Dừng");
    private final JButton nutXoaLog = ThanhPhanUI.nut("Xóa nhật ký");
    private final JLabel nhanTrangThai = new JLabel("Chưa chạy");
    private final javax.swing.JTextArea vungLog = ThanhPhanUI.vungLog();

    private PhienProducer producer;
    private PhienConsumer consumer;
    private Thread tuyen;

    public ManHinhClient(boolean laProducer, String tenMac) {
        this.laProducer = laProducer;
        this.tenMac = tenMac;
        this.oTen = ThanhPhanUI.o(tenMac, 8);
        this.nutBatDau = ThanhPhanUI.nut(laProducer ? "Bắt đầu gửi hàng" : "Bắt đầu lấy hàng");

        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel tren = ThanhPhanUI.hangNgang(
                new JLabel("Máy server:"), oMayChu,
                new JLabel("Cổng TCP:"), oCong,
                new JLabel("Tên " + (laProducer ? "Producer:" : "Consumer:")), oTen,
                new JLabel("Số lần (0 = không giới hạn):"), oSoLan,
                nutBatDau, nutDung, nutXoaLog);

        JPanel khungLog = new JPanel(new BorderLayout());
        khungLog.setBorder(BorderFactory.createTitledBorder(
                laProducer ? "Nhật ký Producer" : "Nhật ký Consumer"));
        khungLog.add(ThanhPhanUI.cuon(vungLog), BorderLayout.CENTER);

        JPanel duoi = new JPanel(new BorderLayout());
        duoi.setBorder(new EmptyBorder(4, 4, 0, 4));
        duoi.add(nhanTrangThai, BorderLayout.WEST);

        add(tren, BorderLayout.NORTH);
        add(khungLog, BorderLayout.CENTER);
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
        try {
            mang = CauHinhMang.doc(new String[]{
                "--host", oMayChu.getText().trim(),
                "--port", oCong.getText().trim()
            });
        } catch (IllegalArgumentException e) {
            ThanhPhanUI.baoLoi(this, e.getMessage());
            return;
        }

        String ten = oTen.getText().trim().isEmpty() ? tenMac : oTen.getText().trim();
        int soLan = (Integer) oSoLan.getValue();

        java.util.function.Consumer<String> ghi = dong
                -> SwingUtilities.invokeLater(() -> ThanhPhanUI.themDong(vungLog,
                        LocalTime.now().format(GIO) + "  " + dong));

        if (laProducer) {
            producer = new PhienProducer(mang, ten, soLan, ghi);
            tuyen = new Thread(producer, "Producer-" + ten);
        } else {
            consumer = new PhienConsumer(mang, ten, soLan, ghi);
            tuyen = new Thread(consumer, "Consumer-" + ten);
        }
        tuyen.setDaemon(true);
        tuyen.start();

        datTrangThai("Đang chạy – server " + mang.mayChu() + ":" + mang.cong(), ThanhPhanUI.MAU_CHAY);
        nutBatDau.setEnabled(false);
        nutDung.setEnabled(true);
        oMayChu.setEnabled(false);
        oCong.setEnabled(false);
    }

    private void dung() {
        if (producer != null) {
            producer.yeuCauDung();
            producer = null;
        }
        if (consumer != null) {
            consumer.yeuCauDung();
            consumer = null;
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
        ThanhPhanUI.themDong(vungLog, "Đã yêu cầu dừng.");
    }

    private void datTrangThai(String chu, java.awt.Color mau) {
        nhanTrangThai.setText(chu);
        nhanTrangThai.setForeground(mau);
    }
}
