package bt01.ui;

import bt01.chung.CauHinh;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Cửa sổ chính: mỗi phần việc là một thẻ riêng (Server, Producer, Consumer, Monitor, So sánh).
 *
 * Cách chạy: java -cp build/classes bt01.ui.UngDungUI
 */
public class UngDungUI {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // dùng giao diện mặc định của Java
            }
            taoCuaSo().setVisible(true);
        });
    }

    /** Tạo cửa sổ chính, chưa hiển thị. */
    public static JFrame taoCuaSo() {
        JFrame khung = new JFrame("Kho hàng Producer–Consumer – Nhóm " + CauHinh.MA_NHOM);
        khung.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        khung.setLayout(new BorderLayout());

        JTabbedPane the = new JTabbedPane();
        the.addTab("Server", new ManHinhServer());
        the.addTab("Producer", new ManHinhClient(true, "P1"));
        the.addTab("Consumer", new ManHinhClient(false, "C1"));
        the.addTab("Monitor", new ManHinhMonitor());
        the.addTab("So sánh kho", new ManHinhSoSanh());

        JLabel day = new JLabel(" " + CauHinh.DONG_CHAO
                + "   ·   TCP " + CauHinh.CONG_TCP + "   ·   UDP " + CauHinh.CONG_UDP
                + "   ·   N = " + CauHinh.SUC_CHUA);
        day.setFont(day.getFont().deriveFont(Font.PLAIN, 11f));
        day.setBorder(new EmptyBorder(4, 6, 4, 6));

        khung.add(the, BorderLayout.CENTER);
        khung.add(day, BorderLayout.SOUTH);
        khung.setSize(new Dimension(1040, 720));
        khung.setMinimumSize(new Dimension(880, 600));
        khung.setLocationRelativeTo(null);
        return khung;
    }
}
