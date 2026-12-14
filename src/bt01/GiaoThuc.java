package bt01;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Mỗi thông điệp TCP là một dòng UTF-8 kết thúc bằng LF. */
final class GiaoThuc {
    private final BufferedReader vao;
    private final BufferedWriter ra;

    GiaoThuc(Socket socket) throws IOException {
        vao = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        ra = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    // R6 kiểm tra kết nối khi chờ kho qua cùng bộ đệm đọc lệnh.
    int docKyTu() throws IOException {
        return vao.read();
    }

    String nhan() throws IOException {
        String dong = vao.readLine();
        if (dong == null) {
            throw new EOFException("Đầu bên kia đã đóng kết nối");
        }
        return dong;
    }

    void gui(String dong) throws IOException {
        if (dong.indexOf('\r') >= 0 || dong.indexOf('\n') >= 0) {
            throw new IOException("Thông điệp chứa ký tự xuống dòng");
        }
        ra.write(dong);
        ra.write('\n');
        ra.flush();
    }

    static void inDiaChi(Socket socket) {
        System.out.println("IP của tôi: " + socket.getLocalAddress().getHostAddress()
                + " | Server đã phân giải: " + socket.getInetAddress().getHostAddress()
                + ":" + socket.getPort());
    }
}
