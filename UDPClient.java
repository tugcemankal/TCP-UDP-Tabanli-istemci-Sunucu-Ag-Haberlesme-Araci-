import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.zip.CRC32;
import javax.swing.*;

public class UDPClient {
    private static File secilenDosya = null;
    static final String POLINOM = "1011";

    public static void main(String[] args) {
        String ip = JOptionPane.showInputDialog("IP:", "localhost");
        if (ip == null) return;
        String portStr = JOptionPane.showInputDialog("Port:", "6000");
        if (portStr == null) return;
        int port = Integer.parseInt(portStr);

        JFrame frame = new JFrame("UDP İstemci - Hızlı Veri");
        frame.setSize(450, 350);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel ustPanel = new JPanel();
        JCheckBox chkBoz = new JCheckBox("Kabloya Parazit Ver (Paket Kaybı Simülasyonu)");
        chkBoz.setForeground(Color.RED);
        ustPanel.add(chkBoz);
        frame.add(ustPanel, BorderLayout.NORTH);

        JTabbedPane sekmeler = new JTabbedPane();

        JPanel pnlMesaj = new JPanel(new BorderLayout());
        JTextField txtGirdi = new JTextField();
        JButton btnFirlat = new JButton("✉️ Anlık Mesaj Fırlat (UDP)");
        pnlMesaj.add(new JLabel(" Sensör Verisi / Mesaj:"), BorderLayout.NORTH);
        pnlMesaj.add(txtGirdi, BorderLayout.CENTER);
        pnlMesaj.add(btnFirlat, BorderLayout.SOUTH);

        JPanel pnlDosya = new JPanel(new FlowLayout());
        JButton btnSec = new JButton("📁 Dosya Seç");
        JButton btnGonder = new JButton("🚀 Parçala ve Fırlat");
        JLabel lblDurum = new JLabel("Hazır.");
        btnGonder.setEnabled(false);
        pnlDosya.add(btnSec); pnlDosya.add(lblDurum); pnlDosya.add(btnGonder);

        sekmeler.addTab("📡 Sensör/Mesaj", pnlMesaj);
        sekmeler.addTab("📦 Dosya Parçalama", pnlDosya);
        frame.add(sekmeler, BorderLayout.CENTER);
        frame.setVisible(true);

        try {
            DatagramSocket socket = new DatagramSocket();
            InetAddress addr = InetAddress.getByName(ip);

            btnFirlat.addActionListener(e -> {
                try {
                    String orjinalMesaj = txtGirdi.getText();
                    String binaryMesaj = stringToBinary(orjinalMesaj);
                    String crc = crcHesapla(binaryMesaj, POLINOM);
                    
                    if (chkBoz.isSelected()) {
                        char ilkBit = binaryMesaj.charAt(0);
                        binaryMesaj = (ilkBit == '1' ? '0' : '1') + binaryMesaj.substring(1);
                    }

                    String paket = "MSJ|" + orjinalMesaj + "|" + crc;
                    byte[] d = paket.getBytes();
                    socket.send(new DatagramPacket(d, d.length, addr, port));
                    txtGirdi.setText("");
                } catch (Exception ex) { ex.printStackTrace(); }
            });

            btnSec.addActionListener(e -> {
                JFileChooser c = new JFileChooser();
                if (c.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                    secilenDosya = c.getSelectedFile();
                    lblDurum.setText("Seçilen: " + secilenDosya.getName());
                    btnGonder.setEnabled(true);
                }
            });

            btnGonder.addActionListener(e -> {
                new Thread(() -> {
                    try {
                        String onEk = chkBoz.isSelected() ? "UDP_BOZUK_" : "UDP_SGLM_";
                        String benzersizAd = onEk + System.currentTimeMillis() + "_" + secilenDosya.getName();
                        
                        String bas = "DOSYA:" + benzersizAd;
                        socket.send(new DatagramPacket(bas.getBytes(), bas.length(), addr, port));
                        Thread.sleep(100);
                        
                        FileInputStream fis = new FileInputStream(secilenDosya);
                        CRC32 dosyaCrc = new CRC32(); 
                        byte[] buf = new byte[1024];
                        int o;
                        long gidenVeri = 0;
                        int paketSirasi = 0;
                        
                        while ((o = fis.read(buf)) != -1) {
                            dosyaCrc.update(buf, 0, o); // Orijinal veri üzerinden CRC
                            gidenVeri += o;
                            paketSirasi++;
                            
                            // UDP BİLİNÇLİ PAKET KAYBI (Packet Loss & Datamoshing)
                            // İlk 100 KB koruma altındadır. Sonrasında her 15 paketten 1'ini ağda kaybederiz.
                            if (chkBoz.isSelected() && gidenVeri > 100000) {
                                if (paketSirasi % 15 == 0) {
                                    continue; // Bu paketi ağa Yollama (Atla)! Videoda pikseller kayacak.
                                }
                            }
                            socket.send(new DatagramPacket(buf, o, addr, port));
                        }
                        fis.close();
                        Thread.sleep(100);
                        
                        String bittiMesaji = "BITTI:" + dosyaCrc.getValue();
                        byte[] bit = bittiMesaji.getBytes();
                        socket.send(new DatagramPacket(bit, bit.length, addr, port));
                        
                        lblDurum.setText(chkBoz.isSelected() ? "Bozuk Fırlatıldı!" : "Sağlam Fırlatıldı!");
                        btnGonder.setEnabled(false); secilenDosya = null;
                    } catch (Exception ex) { lblDurum.setText("Hata!"); }
                }).start();
            });
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static String stringToBinary(String text) {
        StringBuilder binary = new StringBuilder();
        for (char c : text.toCharArray()) { binary.append(String.format("%8s", Integer.toBinaryString(c)).replaceAll(" ", "0")); }
        return binary.toString();
    }
    public static String crcHesapla(String veri, String polinom) {
        String eklenmisVeri = veri + "0".repeat(polinom.length() - 1);
        char[] veriDizisi = eklenmisVeri.toCharArray();
        char[] polinomDizisi = polinom.toCharArray();
        for (int i = 0; i <= veriDizisi.length - polinomDizisi.length; i++) {
            if (veriDizisi[i] == '1') {
                for (int j = 0; j < polinomDizisi.length; j++) { veriDizisi[i + j] = (veriDizisi[i + j] == polinomDizisi[j]) ? '0' : '1'; }
            }
        }
        return new String(veriDizisi).substring(veri.length());
    }
}