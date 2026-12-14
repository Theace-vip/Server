package bt01.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;

/** Các thành phần giao diện dùng chung cho mọi cửa sổ. */
public final class ThanhPhanUI {

    public static final Font PHONG_LOG = new Font("Consolas", Font.PLAIN, 12);
    public static final Color MAU_CHAY = new Color(0x1B7F3B);
    public static final Color MAU_DUNG = new Color(0x8A8A8A);
    public static final Color MAU_LOI = new Color(0xB3261E);

    private ThanhPhanUI() {
    }

    public static JTextField o(String giaTri, int cot) {
        JTextField o = new JTextField(giaTri, cot);
        o.setMaximumSize(o.getPreferredSize());
        return o;
    }

    public static JSpinner so(int giaTri, int nhoNhat, int lonNhat) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(giaTri, nhoNhat, lonNhat, 1));
        s.setMaximumSize(s.getPreferredSize());
        return s;
    }

    public static JButton nut(String nhan) {
        JButton b = new JButton(nhan);
        b.setFocusPainted(false);
        return b;
    }

    public static JTextArea vungLog() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(PHONG_LOG);
        area.setLineWrap(true);
        area.setWrapStyleWord(false);
        return area;
    }

    public static JScrollPane cuon(Component c) {
        JScrollPane p = new JScrollPane(c);
        p.setBorder(BorderFactory.createLineBorder(new Color(0xD0D0D0)));
        return p;
    }

    /** Một dòng có nhãn và ô nhập, xếp ngang. */
    public static JPanel hang(String nhan, JComponent o) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        p.add(new JLabel(nhan));
        p.add(o);
        return p;
    }

    /** Nhiều thành phần xếp ngang. */
    public static JPanel hangNgang(Component... thanhPhan) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (Component c : thanhPhan) {
            p.add(c);
        }
        return p;
    }

    /** Thêm một dòng vào vùng log và tự cuộn xuống cuối. */
    public static void themDong(JTextArea area, String dong) {
        area.append(dong);
        area.append("\n");
        area.setCaretPosition(area.getDocument().getLength());
    }

    public static void baoLoi(Component cha, String thongDiep) {
        JOptionPane.showMessageDialog(cha, thongDiep, "Không chạy được", JOptionPane.ERROR_MESSAGE);
    }
}
