import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.zip.CRC32;
import javax.swing.*;

public class TCPServer {
    static final String POLINOM = "1011";

    public static void main(String[] args) {
        String portStr = JOptionPane.showInputDialog("TCP Sunucu Portu:", "5000");
        if (portStr == null) return;
        int port = Integer.parseInt(portStr);

        JFrame frame = new JFrame("TCP Sunucu & Medya Merkezi");
        JTextArea chatArea = new JTextArea(20, 55);
        chatArea.setEditable(false);
        frame.add(new JScrollPane(chatArea), BorderLayout.CENTER);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        File kayitKlasoru = new File("TCP_AlinanDosyalar");
        if (!kayitKlasoru.exists()) kayitKlasoru.mkdir();

        new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                chatArea.append("▶ Sunucu aktif. Port " + port + " dinleniyor...\n");

                while (true) {
                    try (Socket clientSocket = serverSocket.accept();
                         DataInputStream dis = new DataInputStream(clientSocket.getInputStream())) {
                        
                        String baslik = dis.readUTF();

                        if (baslik.startsWith("MESAJ|")) {
                            // --- MESAJ KONTROLÜ (ÖZEL CRC) ---
                            String[] parcalar = baslik.split("\\|");
                            String binaryMesaj = parcalar[1];
                            String gelenCrc = parcalar[2];

                            String hesaplananCrc = crcHesapla(binaryMesaj, POLINOM);
                            String orjinalMesaj = binaryToString(binaryMesaj);

                            if (gelenCrc.equals(hesaplananCrc)) {
                                chatArea.append("\n✅ [CRC BAŞARILI] Mesaj Sağlam.\n💬 Yeni Mesaj: " + orjinalMesaj + "\n");
                            } else {
                                chatArea.append("\n❌ [CRC HATASI] Mesaj Yolda Bozulmuş!\n💬 Bozuk Gelen: " + orjinalMesaj + "\n");
                            }

                        } else {
                            // --- DOSYA / MEDYA KONTROLÜ (CRC32) ---
                            String[] parcalar = baslik.split("\\|");
                            String dosyaAdi = parcalar[0];
                            long gelenCrc = Long.parseLong(parcalar[1]);
                            
                            long dosyaBoyutu = dis.readLong();
                            chatArea.append("\n📥 Medya Geliyor: " + dosyaAdi + " (" + (dosyaBoyutu / 1024) + " KB)\n");

                            File kaydedilecekDosya = new File(kayitKlasoru, dosyaAdi);
                            CRC32 dosyaCrc = new CRC32();
                            
                            try (FileOutputStream fos = new FileOutputStream(kaydedilecekDosya)) {
                                byte[] buffer = new byte[4096];
                                int okunanByte;
                                long toplamOkunan = 0;
                                
                                // Gelen verinin CRC'sini anlık olarak hesapla
                                while (toplamOkunan < dosyaBoyutu && (okunanByte = dis.read(buffer)) != -1) {
                                    fos.write(buffer, 0, okunanByte);
                                    dosyaCrc.update(buffer, 0, okunanByte); 
                                    toplamOkunan += okunanByte;
                                }
                            }
                            
                            long hesaplananCrc = dosyaCrc.getValue();
                            
                            if (gelenCrc == hesaplananCrc) {
                                chatArea.append("✅ [CRC DOĞRULANDI] Medya dosyası eksiksiz ve hatasız kaydedildi.\n");
                            } else {
                                chatArea.append("❌ [CRC HATASI TESPİT EDİLDİ] Dosyanın içeriği yolda bozulmuş (Parazit)!\n");
                            }
                        }
                    } catch (Exception e) {
                        chatArea.append("⚠️ Bağlantı hatası: " + e.getMessage() + "\n");
                    }
                }
            } catch (IOException e) {
                chatArea.append("❌ Kritik Hata: " + e.getMessage() + "\n");
            }
        }).start();
    }

    // --- YARDIMCI METOTLAR ---
    public static String binaryToString(String binary) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < binary.length(); i += 8) {
            String byteStr = binary.substring(i, Math.min(i + 8, binary.length()));
            text.append((char) Integer.parseInt(byteStr, 2));
        }
        return text.toString();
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