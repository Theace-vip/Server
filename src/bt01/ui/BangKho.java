package bt01.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/** Vẽ kho thành N ô: ô có hàng tô màu, ô trống để trắng. */
public class BangKho extends JPanel {

    private static final Color VIEN = new Color(0xC8C8C8);
    private static final Color O_TRONG = new Color(0xF6F7F9);
    private static final Color O_CO_HANG = new Color(0x2E7D32);
    private static final Color CHU_HANG = Color.WHITE;

    private int sucChua = 3;
    private List<String> hang = new ArrayList<>();

    public BangKho() {
        setPreferredSize(new Dimension(360, 100));
        setBackground(Color.WHITE);
    }

    /** Cập nhật số ô và danh sách mã hàng đang có. */
    public void dat(int sucChua, List<String> hang) {
        this.sucChua = Math.max(1, sucChua);
        this.hang = hang == null ? new ArrayList<>() : new ArrayList<>(hang);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int le = 10;
        int khoang = 8;
        int rong = Math.max(20, (getWidth() - 2 * le - (sucChua - 1) * khoang) / sucChua);
        int cao = Math.max(30, getHeight() - 2 * le - 18);
        Font phongMa = new Font("Consolas", Font.BOLD, 11);

        for (int i = 0; i < sucChua; i++) {
            int x = le + i * (rong + khoang);
            boolean coHang = i < hang.size();
            g2.setColor(coHang ? O_CO_HANG : O_TRONG);
            g2.fillRoundRect(x, le, rong, cao, 10, 10);
            g2.setColor(VIEN);
            g2.drawRoundRect(x, le, rong, cao, 10, 10);

            if (coHang) {
                g2.setColor(CHU_HANG);
                g2.setFont(phongMa);
                FontMetrics fm = g2.getFontMetrics();
                String ma = hang.get(i);
                String hien = ma;
                while (fm.stringWidth(hien) > rong - 8 && hien.length() > 4) {
                    hien = hien.substring(0, hien.length() - 2);
                }
                g2.drawString(hien, x + (rong - fm.stringWidth(hien)) / 2,
                        le + cao / 2 + fm.getAscent() / 2 - 2);
            }

            g2.setColor(new Color(0x666666));
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            String nhan = "ô " + (i + 1);
            int rongNhan = g2.getFontMetrics().stringWidth(nhan);
            g2.drawString(nhan, x + (rong - rongNhan) / 2, le + cao + 13);
        }
    }
}
