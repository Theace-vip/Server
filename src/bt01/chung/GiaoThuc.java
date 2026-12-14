package bt01.chung;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Mỗi thông điệp TCP là một dòng UTF-8 kết thúc bằng LF. */
public final class GiaoThuc {

    private final BufferedReader vao;
    private final BufferedWriter ra;

    public GiaoThuc(Socket socket) throws IOException {
        vao = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        ra = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    // R6 kiểm tra kết nối khi chờ kho qua cùng bộ đệm đọc lệnh.
    public int docKyTu() throws IOException {
        return vao.read();
    }

    public String nhan() throws IOException {
        String dong = vao.readLine();
        if (dong == null) {
            throw new EOFException("Đầu bên kia đã đóng kết nối");
        }
        return dong;
    }

    public void gui(String dong) throws IOException {
        if (dong.indexOf('\r') >= 0 || dong.indexOf('\n') >= 0) {
            throw new IOException("Thông điệp chứa ký tự xuống dòng");
        }
        ra.write(dong);
        ra.write('\n');
        ra.flush();
    }

    /** Mô tả IP cục bộ và IP server đã phân giải, để in ra log. */
    public static String moTaDiaChi(Socket socket) {
        return "IP của tôi: " + socket.getLocalAddress().getHostAddress()
                + " | Server đã phân giải: " + socket.getInetAddress().getHostAddress()
                + ":" + socket.getPort();
    }
}
