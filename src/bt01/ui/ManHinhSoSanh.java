package bt01.ui;

import bt01.client.SoSanhKho;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;

/** Cửa sổ so sánh Kho tự viết với ArrayBlockingQueue. */
public class ManHinhSoSanh extends JPanel {

    private final JButton nutChay = ThanhPhanUI.nut("Chạy so sánh");
    private final JLabel nhanTrangThai = new JLabel("Chưa chạy");
    private final javax.swing.JTextArea vungKetQua = ThanhPhanUI.vungLog();

    public ManHinhSoSanh() {
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel tren = new JPanel(new BorderLayout());
        tren.add(ThanhPhanUI.hangNgang(nutChay,
                new JLabel("Chạy 2 Producer và 2 Consumer trên mỗi kiểu kho.")), BorderLayout.WEST);

        JPanel khung = new JPanel(new BorderLayout());
        khung.setBorder(BorderFactory.createTitledBorder("Kết quả"));
        khung.add(ThanhPhanUI.cuon(vungKetQua), BorderLayout.CENTER);

        JPanel duoi = new JPanel(new BorderLayout());
        duoi.setBorder(new EmptyBorder(4, 4, 0, 4));
        duoi.add(nhanTrangThai, BorderLayout.WEST);

        add(tren, BorderLayout.NORTH);
        add(khung, BorderLayout.CENTER);
        add(duoi, BorderLayout.SOUTH);

        nutChay.addActionListener(e -> chay());
        nhanTrangThai.setForeground(ThanhPhanUI.MAU_DUNG);
    }

    private void chay() {
        nutChay.setEnabled(false);
        vungKetQua.setText("");
        nhanTrangThai.setText("Đang chạy...");
        nhanTrangThai.setForeground(ThanhPhanUI.MAU_CHAY);

        Thread t = new Thread(() -> {
            try {
                SoSanhKho.chay(dong -> SwingUtilities.invokeLater(
                        () -> ThanhPhanUI.themDong(vungKetQua, dong)));
                SwingUtilities.invokeLater(() -> {
                    nhanTrangThai.setText("Đã xong");
                    nhanTrangThai.setForeground(ThanhPhanUI.MAU_CHAY);
                });
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                SwingUtilities.invokeLater(() -> {
                    nhanTrangThai.setText("Đã dừng");
                    nhanTrangThai.setForeground(ThanhPhanUI.MAU_LOI);
                });
            } finally {
                SwingUtilities.invokeLater(() -> nutChay.setEnabled(true));
            }
        }, "SoSanh");
        t.setDaemon(true);
        t.start();
    }
}
