import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.List;
import java.util.zip.CRC32;
import javax.swing.*;

public class TCPClient {
    private static File secilenDosya = null;
    static final String POLINOM = "1011";

    public static void main(String[] args) {
        String ip = JOptionPane.showInputDialog("Bağlanılacak IP:", "localhost");
        if (ip == null) return;
        String portStr = JOptionPane.showInputDialog("Port:", "5000");
        if (portStr == null) return;
        int port = Integer.parseInt(portStr);

        JFrame frame = new JFrame("TCP İstemci - Güvenli Transfer");
        frame.setSize(450, 350); 
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JTabbedPane sekmeler = new JTabbedPane();

        JPanel ustPanel = new JPanel();
        JCheckBox chkBoz = new JCheckBox("Kabloya Parazit Ver (Bozuk ve Sırasız Gönder)");
        chkBoz.setForeground(Color.RED);
        ustPanel.add(chkBoz);
        frame.add(ustPanel, BorderLayout.NORTH);

        JPanel mesajPaneli = new JPanel(new BorderLayout(10, 10));
        JTextArea txtMesaj = new JTextArea();
        JButton btnMesajGonder = new JButton("💬 Mesajı TCP ile Gönder");
        mesajPaneli.add(new JLabel(" Gönderilecek Mesaj:"), BorderLayout.NORTH);
        mesajPaneli.add(new JScrollPane(txtMesaj), BorderLayout.CENTER);
        mesajPaneli.add(btnMesajGonder, BorderLayout.SOUTH);

        JPanel dosyaPaneli = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        JLabel lblDosya = new JLabel("Henüz bir dosya seçilmedi.");
        JButton btnDosyaSec = new JButton("📁 Medya (Video/Ses/Görsel) Seç");
        JButton btnGonder = new JButton("🚀 Dosyayı Gönder (TCP)");
        btnGonder.setEnabled(false);

        gbc.gridx = 0; gbc.gridy = 0; gbc.insets = new Insets(5,5,5,5);
        dosyaPaneli.add(lblDosya, gbc);
        gbc.gridy = 1; dosyaPaneli.add(btnDosyaSec, gbc);
        gbc.gridy = 2; dosyaPaneli.add(btnGonder, gbc);

        sekmeler.addTab("💬 Mesaj", mesajPaneli);
        sekmeler.addTab("📁 Medya Transferi", dosyaPaneli);
        frame.add(sekmeler, BorderLayout.CENTER);
        frame.setVisible(true);

        btnMesajGonder.addActionListener(e -> {
            new Thread(() -> {
                try (Socket s = new Socket(ip, port);
                     DataOutputStream dos = new DataOutputStream(s.getOutputStream())) {
                    String orjinalMesaj = txtMesaj.getText();
                    String binaryMesaj = stringToBinary(orjinalMesaj);
                    String crc = crcHesapla(binaryMesaj, POLINOM);

                    if (chkBoz.isSelected()) {
                        char ilkBit = binaryMesaj.charAt(0);
                        binaryMesaj = (ilkBit == '1' ? '0' : '1') + binaryMesaj.substring(1);
                    }
                    dos.writeUTF("MESAJ|" + binaryMesaj + "|" + crc);
                    JOptionPane.showMessageDialog(frame, chkBoz.isSelected() ? "Mesaj BOZUK gönderildi!" : "Mesaj güvenle gönderildi!");
                    txtMesaj.setText("");
                } catch (Exception ex) { JOptionPane.showMessageDialog(frame, "Hata: " + ex.getMessage()); }
            }).start();
        });

        btnDosyaSec.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
                secilenDosya = chooser.getSelectedFile();
                lblDosya.setText("Seçilen: " + secilenDosya.getName());
                btnGonder.setEnabled(true);
            }
        });

        btnGonder.addActionListener(e -> {
            new Thread(() -> {
                try (Socket s = new Socket(ip, port);
                     DataOutputStream dos = new DataOutputStream(s.getOutputStream());
                     FileInputStream fis = new FileInputStream(secilenDosya)) {
                    
                    long orjinalCrc = calculateFileCRC(secilenDosya);
                    String onEk = chkBoz.isSelected() ? "TCP_BOZUK_" : "TCP_SGLM_";
                    String benzersizAd = onEk + System.currentTimeMillis() + "_" + secilenDosya.getName();
                    
                    dos.writeUTF(benzersizAd + "|" + orjinalCrc);
                    
                    long dosyaBoyutu = secilenDosya.length();
                    dos.writeLong(dosyaBoyutu);
                    
                    long baslangicKoruma = dosyaBoyutu / 10; 
                    long bitisKoruma = dosyaBoyutu - (dosyaBoyutu / 10); 
                    
                    byte[] buffer = new byte[4096];
                    int okunan;
                    long gidenVeri = 0;
                    
                    // SIRASIZLIK İÇİN PAKET HAVUZU
                    List<byte[]> paketHavuzu = new ArrayList<>();
                    
                    while ((okunan = fis.read(buffer)) != -1) {
                        gidenVeri += okunan;
                        
                        if (chkBoz.isSelected() && gidenVeri > baslangicKoruma && gidenVeri < bitisKoruma) {
                            // Okunan paketin kopyasını al ve havuza at
                            byte[] kopya = Arrays.copyOf(buffer, okunan);
                            paketHavuzu.add(kopya);
                            
                            // Havuzda 50 paket (Yaklaşık 1-2 saniyelik medya) biriktiğinde
                            if (paketHavuzu.size() >= 50) {
                                Collections.shuffle(paketHavuzu); // PAKETLERİ KARIŞTIR (Gerçek Sırasızlık)
                                for (byte[] p : paketHavuzu) {
                                    dos.write(p, 0, p.length);
                                }
                                paketHavuzu.clear(); // Havuzu boşalt
                            }
                        } else {
                            // Güvenli bölgeye (Header/Footer) girdik.
                            // Eğer havuzda hala gönderilmeyi bekleyen karışık paket varsa, önce onları temizle
                            if (!paketHavuzu.isEmpty()) {
                                Collections.shuffle(paketHavuzu);
                                for (byte[] p : paketHavuzu) {
                                    dos.write(p, 0, p.length);
                                }
                                paketHavuzu.clear();
                            }
                            
                            // Güvenli paketi (kimliği) bozmadan direkt gönder
                            dos.write(buffer, 0, okunan);
                        }
                    }
                    
                    JOptionPane.showMessageDialog(frame, chkBoz.isSelected() ? "Medya BOZUK ve SIRASIZ Gönderildi!" : "Sağlam Gönderildi!");
                    btnGonder.setEnabled(false); secilenDosya = null; lblDosya.setText("Dosya seçilmedi.");
                } catch (Exception ex) { JOptionPane.showMessageDialog(frame, "Hata: " + ex.getMessage()); }
            }).start();
        });
    }

    public static long calculateFileCRC(File file) throws IOException {
        CRC32 crc = new CRC32();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = fis.read(buffer)) != -1) { crc.update(buffer, 0, read); }
        }
        return crc.getValue();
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