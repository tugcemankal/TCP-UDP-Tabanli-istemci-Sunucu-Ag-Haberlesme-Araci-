import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.zip.CRC32;
import javax.swing.*;

public class UDPServer {
    static final String POLINOM = "1011";

    public static void main(String[] args) {
        String portStr = JOptionPane.showInputDialog("UDP Sunucu Portu (Örn: 6000):", "6000");
        if (portStr == null) return;
        int port = Integer.parseInt(portStr);

        JFrame frame = new JFrame("UDP Sunucu (Hızlı ve Güvencesiz)");
        JTextArea chatArea = new JTextArea(20, 50);
        chatArea.setEditable(false);
        frame.add(new JScrollPane(chatArea), BorderLayout.CENTER);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        File kayitKlasoru = new File("UDP_Alinanlar");
        if (!kayitKlasoru.exists()) kayitKlasoru.mkdir();

        new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket(port)) {
                chatArea.append("⚡ UDP Sunucu havayı dinliyor (Port: " + port + ")...\n");
                byte[] buffer = new byte[1024]; 
                
                FileOutputStream fos = null;
                CRC32 dosyaCrc = new CRC32(); // Gelen dosyanın CRC'sini tutacak

                while (true) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet); 

                    String yazi = new String(packet.getData(), 0, packet.getLength());

                    // 1. DURUM: DOSYA AKIŞI BAŞLIYOR
                    if (yazi.startsWith("DOSYA:")) {
                        dosyaCrc.reset(); // Yeni dosya için CRC'yi sıfırla
                        String dosyaAdi = yazi.substring(6);
                        fos = new FileOutputStream(new File(kayitKlasoru, dosyaAdi));
                        chatArea.append("📥 Dosya akışı başladı: " + dosyaAdi + "\n");
                    
                    // 2. DURUM: DOSYA AKIŞI BİTTİ VE CRC KONTROLÜ
                    } else if (yazi.startsWith("BITTI:")) {
                        if (fos != null) {
                            fos.close();
                            fos = null;
                            
                            // Client'ın gönderdiği CRC'yi al
                            long gelenCrc = Long.parseLong(yazi.substring(6).trim());
                            long hesaplananCrc = dosyaCrc.getValue();
                            
                            if (gelenCrc == hesaplananCrc) {
                                chatArea.append("✅ Akış bitti. Dosya SAĞLAM (CRC Doğrulandı).\n");
                            } else {
                                chatArea.append("❌ Akış bitti. DOSYA BOZUK! (CRC Hatası Tespit Edildi).\n");
                            }
                        }
                        
                    // 3. DURUM: ANLIK MESAJ GELDİ (ÖZEL CRC KONTROLÜ)
                    } else if (yazi.startsWith("MSJ|")) {
                        String[] parcalar = yazi.split("\\|");
                        if (parcalar.length == 3) {
                            String mesaj = parcalar[1];
                            String gelenCrc = parcalar[2];
                            
                            String binary = stringToBinary(mesaj);
                            String hesaplanan = crcHesapla(binary, POLINOM);
                            
                            if (gelenCrc.equals(hesaplanan)) {
                                chatArea.append("📩 Mesaj SAĞLAM: " + mesaj + "\n");
                            } else {
                                chatArea.append("⚠️ Mesaj BOZUK (Parazit var)!\n");
                            }
                        }
                        
                    // 4. DURUM: DOSYANIN İÇERİĞİ (BYTE'LARI) GELİYOR
                    } else if (fos != null) {
                        // Gelen parçayı hem dosyaya yaz hem de CRC'ye dahil et
                        fos.write(packet.getData(), 0, packet.getLength());
                        dosyaCrc.update(packet.getData(), 0, packet.getLength());
                    }
                }
            } catch (Exception e) {
                chatArea.append("❌ Hata: " + e.getMessage() + "\n");
            }
        }).start();
    }

    // Yardimci Metotlar (Mesajlar icin)
    public static String stringToBinary(String text) {
        StringBuilder binary = new StringBuilder();
        for (char c : text.toCharArray()) {
            binary.append(String.format("%8s", Integer.toBinaryString(c)).replaceAll(" ", "0"));
        }
        return binary.toString();
    }

    public static String crcHesapla(String veri, String polinom) {
        String eklenmisVeri = veri + "0".repeat(polinom.length() - 1);
        char[] veriDizisi = eklenmisVeri.toCharArray();
        char[] polinomDizisi = polinom.toCharArray();
        for (int i = 0; i <= veriDizisi.length - polinomDizisi.length; i++) {
            if (veriDizisi[i] == '1') {
                for (int j = 0; j < polinomDizisi.length; j++) {
                    veriDizisi[i + j] = (veriDizisi[i + j] == polinomDizisi[j]) ? '0' : '1';
                }
            }
        }
        return new String(veriDizisi).substring(veri.length());
    }
}