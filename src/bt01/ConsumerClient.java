package bt01;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

/**
 * Client Consumer: lặp gửi GET, in mã hàng nhận được.
 *
 * Cách chạy: java bt01.ConsumerClient <ip-server> [tên-consumer] [số-lần, 0 = vô hạn]
 */
public class ConsumerClient {

    public static void main(String[] args) {
        String ipServer = args.length > 0 ? args[0] : "127.0.0.1";
        String ten = args.length > 1 ? args[1] : "C1";
        int soLan = 0; // 0 = lấy mãi
        if (args.length > 2) {
            try {
                soLan = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                System.out.println("[Consumer] Số lần lấy không hợp lệ: " + args[2]);
                System.out.println("Cách chạy: java bt01.ConsumerClient <ip-server> [tên] [số lần]");
                return;
            }
            if (soLan < 0) {
                System.out.println("[Consumer] Số lần lấy phải >= 0");
                return;
            }
        }

        int soLanNhan = 0;
        System.out.println("[Consumer " + ten + "] Kết nối tới " + ipServer + ":"
                + CauHinh.CONG_TCP);

        try (Socket socket = new Socket(ipServer, CauHinh.CONG_TCP)) {
            socket.setTcpNoDelay(true);
            DataInputStream vao = new DataInputStream(socket.getInputStream());
            DataOutputStream ra = new DataOutputStream(socket.getOutputStream());

            System.out.println("[Consumer " + ten + "] Dòng chào: " + vao.readUTF());

            while (soLan == 0 || soLanNhan < soLan) {
                ra.writeUTF("GET");
                ra.flush();
                String phanHoi = vao.readUTF();
                soLanNhan++;
                System.out.println("[Consumer " + ten + "] Nhận: " + phanHoi);
            }

            ra.writeUTF("QUIT");
            ra.flush();
            System.out.println("[Consumer " + ten + "] Nhận: " + vao.readUTF());
            System.out.println("[Consumer " + ten + "] Kết thúc, đã lấy " + soLanNhan + " mã hàng");
        } catch (IOException e) {
            System.out.println("[Consumer " + ten + "] Mất kết nối tới server: " + e.getMessage());
        }
    }
}
