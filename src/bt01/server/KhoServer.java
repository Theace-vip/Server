package bt01.server;

import bt01.chung.CauHinh;
import bt01.chung.NhatKy;
import bt01.chung.ThongKe;
import bt01.kho.IKho;
import bt01.kho.Kho;
import bt01.kho.KhoArrayBlockingQueue;
import bt01.kho.KhoKhongAnToan;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Server đa tuyến: tuyến chính chỉ lắng nghe và chấp nhận kết nối.
 * Mỗi client được một tuyến riêng trong ExecutorService phục vụ.
 *
 * Có hai cách chạy:
 * - {@link #chayNen()}: chạy nền, dùng cho giao diện Swing.
 * - {@link #chay()}: chặn tuyến gọi và nhận lệnh stats/status/stop từ console.
 */
public class KhoServer {

    /** Một Monitor đã đăng ký qua TCP: IP lấy từ kết nối, cổng UDP do Monitor khai báo. */
    public static final class MonitorDangKy {

        private final String ip;
        private final int congUdp;
        private final String phien = NhatKy.thongTin();

        MonitorDangKy(String ip, int congUdp) {
            this.ip = ip;
            this.congUdp = congUdp;
        }

        public String ip() {
            return ip;
        }

        public int congUdp() {
            return congUdp;
        }

        @Override
        public String toString() {
            return ip + ":" + congUdp;
        }
    }

    private final IKho kho;
    /** Giá trị SAFE_MODE thực tế của lần chạy này (R2). */
    private final boolean anToan;
    private final ThongKe thongKe = new ThongKe();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private final ScheduledExecutorService henGio = Executors.newSingleThreadScheduledExecutor();
    private final List<MonitorDangKy> danhSachMonitor = new CopyOnWriteArrayList<>();
    private final Set<Socket> danhSachKetNoi = ConcurrentHashMap.newKeySet();
    private final AtomicInteger demTuyen = new AtomicInteger();
    private final AtomicBoolean daInBaoCao = new AtomicBoolean();
    private final AtomicBoolean daThemHook = new AtomicBoolean();
    private final ServerSocket serverSocket;
    private DatagramSocket guiUdp;
    private volatile boolean dangChay = true;

    public KhoServer(IKho kho, boolean anToan) throws IOException {
        this.kho = kho;
        this.anToan = anToan;
        this.serverSocket = new ServerSocket(CauHinh.CONG_TCP);
        try {
            this.guiUdp = new DatagramSocket(CauHinh.CONG_UDP);
        } catch (IOException e) {
            NhatKy.ghi("Không mở được cổng UDP " + CauHinh.CONG_UDP
                    + " (" + e.getMessage() + ") – phần Monitor sẽ không chạy");
        }
    }

    public static void main(String[] args) {
        boolean anToan = CauHinh.SAFE_MODE;
        boolean dungQueue = false;
        for (String arg : args) {
            String a = arg.toLowerCase();
            if (a.equals("--unsafe") || a.equals("--safe=false")) {
                anToan = false;
            } else if (a.equals("--safe") || a.equals("--safe=true")) {
                anToan = true;
            } else if (a.equals("--queue") || a.equals("--blockingqueue")) {
                dungQueue = true;
            }
        }

        IKho kho;
        if (!anToan) {
            kho = new KhoKhongAnToan(CauHinh.SUC_CHUA);
        } else if (dungQueue) {
            kho = new KhoArrayBlockingQueue(CauHinh.SUC_CHUA);
        } else {
            kho = new Kho(CauHinh.SUC_CHUA);
        }

        try {
            new KhoServer(kho, anToan).chay();
        } catch (BindException e) {
            System.err.println("Không mở được cổng TCP " + CauHinh.CONG_TCP + " cho server.");
            System.err.println("Có thể một server khác đang chạy hoặc cổng đã bị chương trình khác chiếm.");
        } catch (IOException e) {
            System.err.println("Lỗi khởi động server: " + e.getMessage());
        }
    }

    public IKho kho() {
        return kho;
    }

    public ThongKe thongKe() {
        return thongKe;
    }

    public boolean anToan() {
        return anToan;
    }

    public boolean dangChay() {
        return dangChay;
    }

    /** Số Monitor đang đăng ký, dùng cho giao diện. */
    public int soMonitor() {
        return danhSachMonitor.size();
    }

    /**
     * Chạy server ở chế độ console: in bảng khởi động, nhận lệnh từ bàn phím,
     * rồi chặn tuyến gọi cho tới khi dừng.
     */
    public void chay() {
        inThongTinKhoiDong();
        khoiDongPhuTro();

        Thread lenhServer = new Thread(this::vongLapLenhServer, "Console-Server");
        lenhServer.setDaemon(true);
        lenhServer.start();

        NhatKy.ghi("Tuyến chính đang lắng nghe cổng TCP " + CauHinh.CONG_TCP);
        vongLapChapNhan();
        inBaoCao("Server dừng");
    }

    /** Chạy server ở chế độ nền (giao diện Swing gọi hàm này). */
    public void chayNen() {
        inThongTinKhoiDong();
        khoiDongPhuTro();

        NhatKy.ghi("Tuyến chính đang lắng nghe cổng TCP " + CauHinh.CONG_TCP);
        Thread tuyenChinh = new Thread(this::vongLapChapNhan, "Tuyen-chinh");
        tuyenChinh.setDaemon(true);
        tuyenChinh.start();
    }

    /** Bật gửi UDP định kỳ và móc dừng khi tiến trình thoát. */
    private void khoiDongPhuTro() {
        if (guiUdp != null) {
            henGio.scheduleAtFixedRate(this::guiTrangThaiUdp, CauHinh.CHU_KY_GUI_UDP_MS,
                    CauHinh.CHU_KY_GUI_UDP_MS, TimeUnit.MILLISECONDS);
        }
        if (daThemHook.compareAndSet(false, true)) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                dangChay = false;
                dongTaiNguyen();
                inBaoCao("Server dừng (shutdown hook)");
            }, "Shutdown-Server"));
        }
    }

    private void vongLapChapNhan() {
        try {
            while (dangChay) {
                Socket socket = serverSocket.accept();
                // R6: giữ kết nối để phát hiện client mất mạng đột ngột
                socket.setKeepAlive(true);
                socket.setTcpNoDelay(true);
                danhSachKetNoi.add(socket);
                String ip = socket.getInetAddress().getHostAddress();
                String tenTuyen = "Tuyen-" + String.format("%02d", demTuyen.incrementAndGet());
                pool.execute(new TuyenPhucVu(this, socket, tenTuyen, ip));
            }
        } catch (IOException e) {
            if (dangChay) {
                NhatKy.ghi("Lỗi khi chấp nhận kết nối: " + e.getMessage());
            }
        }
    }

    private void inThongTinKhoiDong() {
        NhatKy.dong("==================================================");
        NhatKy.dong(CauHinh.moTa());
        NhatKy.dong("Kiểu kho         : " + kho.tenKieu());
        NhatKy.dong("SAFE_MODE        : " + anToan
                + (anToan ? " – bật cơ chế đồng bộ"
                        : " – TẮT cơ chế đồng bộ (chỉ để minh họa lỗi)"));
        NhatKy.dong("Lệnh trên server : stats | status | stop");
        for (String dong : diaChiMang()) {
            NhatKy.dong(dong);
        }
        NhatKy.dong("==================================================");
    }

    /**
     * Danh sách địa chỉ IPv4 của máy này để nhập vào client ở máy khác.
     * Server lắng nghe trên mọi cổng mạng của máy, nên chỉ cần đúng IP và cổng.
     */
    public List<String> diaChiMang() {
        List<String> ketQua = new ArrayList<>();
        ketQua.add("Địa chỉ cho client: " + CauHinh.CONG_TCP + " (TCP)"
                + (guiUdp == null ? "" : ", " + CauHinh.CONG_UDP + " (UDP cho Monitor)"));
        boolean timThay = false;
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                for (InetAddress diaChi : Collections.list(ni.getInetAddresses())) {
                    if (!(diaChi instanceof Inet4Address)) {
                        continue;
                    }
                    String loai = diaChi.isSiteLocalAddress() ? "mạng LAN" : "mạng ngoài";
                    ketQua.add("  " + diaChi.getHostAddress() + "  (" + loai
                            + ", " + ni.getDisplayName() + ")");
                    timThay = true;
                }
            }
        } catch (SocketException e) {
            NhatKy.ghi("Không đọc được danh sách địa chỉ mạng: " + e.getMessage());
        }
        if (!timThay) {
            ketQua.add("  (không tìm thấy địa chỉ IPv4 nào, dùng ipconfig để xem)");
        }
        return ketQua;
    }

    /** Gửi gói UDP "KHO k/N" mỗi giây tới từng Monitor đã đăng ký. */
    private void guiTrangThaiUdp() {
        if (guiUdp == null || danhSachMonitor.isEmpty()) {
            return;
        }
        String noiDung = "KHO " + kho.soLuong() + "/" + kho.sucChua();
        byte[] duLieu = noiDung.getBytes(StandardCharsets.UTF_8);
        for (MonitorDangKy m : danhSachMonitor) {
            try {
                DatagramPacket goi = new DatagramPacket(duLieu, duLieu.length,
                        InetAddress.getByName(m.ip()), m.congUdp());
                guiUdp.send(goi);
                NhatKy.ghi(m.phien + " | Gửi UDP " + m.congUdp() + ": " + noiDung);
            } catch (IOException e) {
                NhatKy.ghi(m.phien + " | Gửi UDP tới " + m + " thất bại: " + e.getMessage());
            }
        }
    }

    /** Đăng ký Monitor mới; bỏ đăng ký cũ trùng IP và cổng UDP. */
    public MonitorDangKy dangKyMonitor(String ip, int congUdp) {
        danhSachMonitor.removeIf(m -> m.ip().equals(ip) && m.congUdp() == congUdp);
        MonitorDangKy moi = new MonitorDangKy(ip, congUdp);
        danhSachMonitor.add(moi);
        return moi;
    }

    /** Bỏ đăng ký Monitor khi kết nối TCP của nó đóng. */
    public void xoaMonitor(MonitorDangKy dangKy) {
        if (dangKy != null && danhSachMonitor.remove(dangKy)) {
            NhatKy.ghi("Monitor " + dangKy + " đã ngắt kết nối, ngừng gửi UDP");
        }
    }

    /** Xóa kết nối đã đóng khỏi danh sách dùng chung (R6). */
    public void xoaKetNoi(Socket socket) {
        danhSachKetNoi.remove(socket);
    }

    /** Số kết nối client đang mở, dùng cho log khi một client mất mạng. */
    public int soKetNoi() {
        return danhSachKetNoi.size();
    }

    public boolean coCuaUdp() {
        return guiUdp != null;
    }

    private void vongLapLenhServer() {
        try (BufferedReader doc = new BufferedReader(new InputStreamReader(System.in))) {
            String dong;
            while (dangChay && (dong = doc.readLine()) != null) {
                String lenh = dong.trim().toLowerCase();
                if (lenh.isEmpty()) {
                    continue;
                }
                switch (lenh) {
                    case "stats":
                    case "thongke":
                        inBaoCaoNgay("Yêu cầu từ console server");
                        break;
                    case "status":
                        NhatKy.ghi("KHO " + kho.soLuong() + "/" + kho.sucChua()
                                + " " + kho.danhSach());
                        break;
                    case "stop":
                    case "quit":
                    case "thoat":
                        NhatKy.ghi("Console server yêu cầu dừng");
                        dungServer();
                        return;
                    default:
                        NhatKy.ghi("Lệnh server không hợp lệ: " + dong
                                + " (dùng: stats | status | stop)");
                        break;
                }
            }
        } catch (IOException e) {
            // stdin đóng thì bỏ qua, server vẫn chạy
        }
    }

    /** Dừng server và in thống kê. */
    public void dungServer() {
        dangChay = false;
        dongTaiNguyen();
        inBaoCao("Server dừng theo yêu cầu");
    }

    private void dongTaiNguyen() {
        try {
            if (!serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // bỏ qua
        }
        // Đóng mọi kết nối client để tuyến đang đọc lệnh được giải phóng
        for (Socket s : danhSachKetNoi) {
            try {
                s.close();
            } catch (IOException ignored) {
                // bỏ qua
            }
        }
        danhSachKetNoi.clear();
        pool.shutdownNow();
        henGio.shutdownNow();
        if (guiUdp != null && !guiUdp.isClosed()) {
            guiUdp.close();
        }
    }

    /** In báo cáo thống kê đúng một lần (dùng cho lúc dừng server). */
    public void inBaoCao(String lyDo) {
        if (daInBaoCao.compareAndSet(false, true)) {
            inBaoCaoNgay(lyDo);
        }
    }

    /** In báo cáo thống kê ngay, dùng cho lệnh "stats" trên console hoặc nút trên giao diện. */
    public void inBaoCaoNgay(String lyDo) {
        String baoCao = thongKe.baoCao(kho);
        NhatKy.ghi("In thống kê: " + lyDo);
        NhatKy.dong("");
        NhatKy.dong(baoCao);
    }
}
