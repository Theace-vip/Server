package bt01;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.Random;

/**
 * Client Producer: sinh mã hàng "G05-<tên>-<số thứ tự>" tại thời điểm ngẫu nhiên
 * 200–1000 ms, gửi PUT và chờ phản hồi của server.
 *
 * Cách chạy: java bt01.ProducerClient <ip-server> [tên-producer] [số-lần, 0 = vô hạn]
 */
public class ProducerClient {

    public static void main(String[] args) {
        String ipServer = args.length > 0 ? args[0] : "127.0.0.1";
        String ten = args.length > 1 ? args[1] : "P1";
        int soLan = 0; // 0 = gửi mãi
        if (args.length > 2) {
            try {
                soLan = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                System.out.println("[Producer] Số lần gửi không hợp lệ: " + args[2]);
                System.out.println("Cách chạy: java bt01.ProducerClient <ip-server> [tên] [số lần]");
                return;
            }
            if (soLan < 0) {
                System.out.println("[Producer] Số lần gửi phải >= 0");
                return;
            }
        }

        Random ngauNhien = new Random();
        int soThuTu = 0;

        System.out.println("[Producer " + ten + "] Kết nối tới " + ipServer + ":"
                + CauHinh.CONG_TCP);

        try (Socket socket = new Socket(ipServer, CauHinh.CONG_TCP)) {
            socket.setTcpNoDelay(true);
            DataInputStream vao = new DataInputStream(socket.getInputStream());
            DataOutputStream ra = new DataOutputStream(socket.getOutputStream());

            System.out.println("[Producer " + ten + "] Dòng chào: " + vao.readUTF());

            while (soLan == 0 || soThuTu < soLan) {
                try {
                    Thread.sleep(200 + ngauNhien.nextInt(801)); // 200–1000 ms
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }

                soThuTu++;
                String maHang = CauHinh.TIEN_TO_MA_HANG + "-" + ten + "-"
                        + String.format("%03d", soThuTu);
                ra.writeUTF("PUT " + maHang);
                ra.flush();
                System.out.println("[Producer " + ten + "] Đã gửi PUT " + maHang);

                String phanHoi = vao.readUTF();
                System.out.println("[Producer " + ten + "] Nhận: " + phanHoi);
            }

            ra.writeUTF("QUIT");
            ra.flush();
            System.out.println("[Producer " + ten + "] Nhận: " + vao.readUTF());
            System.out.println("[Producer " + ten + "] Kết thúc, đã gửi " + soThuTu + " mã hàng");
        } catch (IOException e) {
            System.out.println("[Producer " + ten + "] Mất kết nối tới server: " + e.getMessage());
        }
    }
}
