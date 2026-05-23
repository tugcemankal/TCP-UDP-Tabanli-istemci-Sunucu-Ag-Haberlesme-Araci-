import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.*;
import javax.swing.border.TitledBorder;

public class CRCIotSimulation extends JFrame {

    private JTextField txtIoTVeri, txtPolinom, txtBulutaUlasanVeri, txtHataRaporu, txtOnarilanVeri;
    private JTextArea txtKonsol;
    private JButton btnGonder, btnParazit, btnDoğrula, btnOnar;
    private JComboBox<Integer> cmbBozulacakBit;
    private String uretilenCRC = "";
    private String orijinalPaket = "";

    // --- ÖZEL RENK PALETİ (DARK THEME) ---
    private Color bgArkaPlan = new Color(30, 30, 40); 
    private Color bgPanel = new Color(40, 40, 55);
    private Color fgMetin = new Color(220, 220, 220); 
    private Color fgNeonMavi = new Color(0, 255, 255); 
    private Color bgKonsol = new Color(15, 15, 20); 
    private Color fgKonsol = new Color(0, 255, 0); 
    private Color bgButon = new Color(70, 130, 180); 
    private Color bgUyariButon = new Color(200, 50, 50); 

    public CRCIotSimulation() {
        setTitle("Ağ Güvenliği & Hata Onarım Terminali v2.0 (Dark Mode)");
        setSize(700, 780); 
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false); // YENİ: Kullanıcının ekranı bozmasını engeller
        getContentPane().setBackground(bgArkaPlan);
        setLayout(new BorderLayout(15, 15));

        UIManager.put("Label.foreground", fgMetin);
        UIManager.put("TitledBorder.titleColor", fgNeonMavi);
        Font anaFont = new Font("Segoe UI", Font.BOLD, 13);

        // --- IOT CİHAZI PANELİ ---
        JPanel pnlIoT = ozelPanelOlustur("📡 Uç Nokta (Gönderici Terminal)");
        pnlIoT.setLayout(new GridLayout(3, 2, 10, 10));
        
        pnlIoT.add(ozelEtiketOlustur("Orijinal Veri (Örn: 10110):"));
        txtIoTVeri = ozelTextFieldOlustur("10110");
        pnlIoT.add(txtIoTVeri);

        pnlIoT.add(ozelEtiketOlustur("Jeneratör Polinomu (Anahtar):"));
        txtPolinom = ozelTextFieldOlustur("101");
        pnlIoT.add(txtPolinom);

        btnGonder = ozelButonOlustur("CRC Şifrele ve Ağa Gönder", bgButon);
        pnlIoT.add(new JLabel("")); 
        pnlIoT.add(btnGonder);

        // --- BULUT SUNUCUSU PANELİ ---
        JPanel pnlBulut = ozelPanelOlustur("☁️ Merkez Sunucu (Alıcı Terminal)");
        pnlBulut.setLayout(new GridLayout(6, 1, 10, 10)); 

        JPanel pnlGelen = new JPanel(new BorderLayout(5, 5));
        pnlGelen.setOpaque(false);
        pnlGelen.add(ozelEtiketOlustur("Ağdan Gelen Paket: "), BorderLayout.WEST);
        txtBulutaUlasanVeri = ozelTextFieldOlustur("");
        txtBulutaUlasanVeri.setEditable(false);
        txtBulutaUlasanVeri.setForeground(Color.YELLOW);
        pnlGelen.add(txtBulutaUlasanVeri, BorderLayout.CENTER);
        
        JPanel pnlParazit = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        pnlParazit.setOpaque(false);
        pnlParazit.add(ozelEtiketOlustur("Hata Simülasyonu (Bit):"));
        Integer[] bitSecenekleri = {1, 2, 3, 4, 5, 6, 7};
        cmbBozulacakBit = new JComboBox<>(bitSecenekleri);
        cmbBozulacakBit.setBackground(bgPanel);
        cmbBozulacakBit.setForeground(Color.WHITE);
        pnlParazit.add(cmbBozulacakBit);
        
        btnParazit = ozelButonOlustur("⚡ Ağ Trafiğini Boz (Parazit)", bgUyariButon);
        pnlParazit.add(btnParazit);
        
        JPanel pnlHata = new JPanel(new BorderLayout(5, 5));
        pnlHata.setOpaque(false);
        pnlHata.add(ozelEtiketOlustur("Analiz Sonucu: "), BorderLayout.WEST);
        txtHataRaporu = ozelTextFieldOlustur("Sistem Beklemede...");
        txtHataRaporu.setEditable(false);
        txtHataRaporu.setForeground(Color.GRAY);
        pnlHata.add(txtHataRaporu, BorderLayout.CENTER);

        btnDoğrula = ozelButonOlustur("🔍 CRC Bütünlük Doğrulaması Yap", new Color(0, 150, 136));

        JPanel pnlOnarim = new JPanel(new BorderLayout(5, 5));
        pnlOnarim.setOpaque(false);
        pnlOnarim.add(ozelEtiketOlustur("Kurtarılan Temiz Veri: "), BorderLayout.WEST);
        txtOnarilanVeri = ozelTextFieldOlustur("");
        txtOnarilanVeri.setEditable(false);
        txtOnarilanVeri.setForeground(fgNeonMavi); 
        pnlOnarim.add(txtOnarilanVeri, BorderLayout.CENTER);

        btnOnar = ozelButonOlustur("🛠️ Hatalı Bitleri Onar (Hamming Mantığı)", new Color(255, 152, 0));
        btnOnar.setEnabled(false); 
        btnOnar.setForeground(Color.BLACK); 

        pnlBulut.add(pnlGelen);
        pnlBulut.add(pnlParazit);
        pnlBulut.add(pnlHata);
        pnlBulut.add(btnDoğrula);
        pnlBulut.add(pnlOnarim); 
        pnlBulut.add(btnOnar);   

        // --- KONSOL PANELİ ---
        txtKonsol = new JTextArea();
        txtKonsol.setEditable(false);
        txtKonsol.setBackground(bgKonsol);
        txtKonsol.setForeground(fgKonsol); 
        txtKonsol.setFont(new Font("Consolas", Font.PLAIN, 13));
        
        JScrollPane scrollPane = new JScrollPane(txtKonsol);
        // YENİ EKLENEN KİLİT: Boyunu sabitliyoruz ki arayüzü ittirmesin!
        scrollPane.setPreferredSize(new Dimension(0, 220)); 
        
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(fgNeonMavi), 
            "Sistem Logları", TitledBorder.LEFT, TitledBorder.TOP, anaFont, fgNeonMavi));

        add(pnlIoT, BorderLayout.NORTH);
        add(pnlBulut, BorderLayout.CENTER);
        add(scrollPane, BorderLayout.SOUTH);

        ((JPanel)getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- BUTON İŞLEMLERİ ---

        btnGonder.addActionListener(e -> {
            String veri = txtIoTVeri.getText();
            String polinom = txtPolinom.getText();
            
            if(veri.isEmpty() || polinom.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Lütfen Veri ve Polinom alanlarını doldurun!");
                return;
            }

            uretilenCRC = crcHesapla(veri, polinom);
            orijinalPaket = veri + uretilenCRC; 
            txtBulutaUlasanVeri.setText(orijinalPaket);
            txtHataRaporu.setText("Veri yola çıktı, doğrulanması bekleniyor...");
            txtHataRaporu.setForeground(fgNeonMavi);
            
            txtOnarilanVeri.setText("");
            btnOnar.setEnabled(false);
            
            txtKonsol.append("▶ [GÖNDERİCİ] Veri okundu: " + veri + "\n");
            txtKonsol.append("▶ [GÖNDERİCİ] CRC Şifresi hesaplandı: " + uretilenCRC + "\n");
            txtKonsol.append("▶ [AĞ] Paket yola çıktı: " + orijinalPaket + "\n\n");
            
            // Log eklendiğinde ekranın en altına kaymasını sağlar
            txtKonsol.setCaretPosition(txtKonsol.getDocument().getLength());
        });

        btnParazit.addActionListener(e -> {
            String mevcutVeri = txtBulutaUlasanVeri.getText();
            if(mevcutVeri.isEmpty()) return;

            int bozulacakMiktar = (Integer) cmbBozulacakBit.getSelectedItem();
            if (bozulacakMiktar > mevcutVeri.length()) {
                bozulacakMiktar = mevcutVeri.length(); 
            }

            StringBuilder bozukVeri = new StringBuilder(mevcutVeri);
            
            List<Integer> indexListesi = new ArrayList<>();
            for (int i = 0; i < mevcutVeri.length(); i++) {
                indexListesi.add(i);
            }
            Collections.shuffle(indexListesi);

            txtKonsol.append("⚠ [AĞ] UYARI: " + bozulacakMiktar + " bitlik sinyal bozulması tespit edildi!\n");
            
            for (int i = 0; i < bozulacakMiktar; i++) {
                int rastgeleIndex = indexListesi.get(i);
                char bit = bozukVeri.charAt(rastgeleIndex);
                bozukVeri.setCharAt(rastgeleIndex, bit == '0' ? '1' : '0');
                txtKonsol.append("   -> " + (rastgeleIndex + 1) + ". bit koptu/değişti.\n");
            }
            
            txtBulutaUlasanVeri.setText(bozukVeri.toString());
            txtKonsol.append("⚠ [AĞ] Paketin yeni hasarlı hali: " + bozukVeri.toString() + "\n\n");
            txtHataRaporu.setText("Sinyalde hasar var! Doğrulama gerekiyor...");
            txtHataRaporu.setForeground(new Color(255, 105, 180)); 
            
            txtOnarilanVeri.setText("");
            btnOnar.setEnabled(false);
            
            txtKonsol.setCaretPosition(txtKonsol.getDocument().getLength());
        });

        btnDoğrula.addActionListener(e -> {
            String gelenVeri = txtBulutaUlasanVeri.getText();
            String polinom = txtPolinom.getText();
            if(gelenVeri.isEmpty()) return;

            String kalan = crcHesapla(gelenVeri, polinom);
            txtKonsol.append("▶ [SUNUCU] Paket CRC algoritmasına sokuluyor...\n");
            txtKonsol.append("▶ [SUNUCU] Matematiksel kalan: " + kalan + "\n");

            if (kalan.contains("1")) {
                List<Integer> bozukKonumlar = new ArrayList<>();
                for(int i = 0; i < orijinalPaket.length(); i++) {
                    if(orijinalPaket.charAt(i) != gelenVeri.charAt(i)) {
                        bozukKonumlar.add(i + 1); 
                    }
                }
                
                String hataMesaji = bozukKonumlar.size() + " Hata! Bozuk Konumlar: " + bozukKonumlar.toString();
                txtHataRaporu.setText(hataMesaji);
                txtHataRaporu.setForeground(new Color(255, 85, 85)); 
                
                txtKonsol.append("🔍 [ANALİZ] " + hataMesaji + "\n");
                txtKonsol.append("❌ SONUÇ: GÜVENLİK İHLALİ VEYA VERİ KAYBI!\n\n");
                
                btnOnar.setEnabled(true);
                txtKonsol.setCaretPosition(txtKonsol.getDocument().getLength());
                
                JOptionPane.showMessageDialog(this, "Ağda Veri Bozulması Tespit Edildi!\n" + hataMesaji + "\n\nLütfen Onarım algoritmasını başlatın.", "Güvenlik Uyarısı", JOptionPane.WARNING_MESSAGE);
                
            } else {
                txtHataRaporu.setText("Bütünlük %100 Sağlam.");
                txtHataRaporu.setForeground(fgKonsol); 
                txtKonsol.append("✅ SONUÇ: PAKET DOĞRULANDI VE KABUL EDİLDİ.\n\n");
                btnOnar.setEnabled(false);
                txtKonsol.setCaretPosition(txtKonsol.getDocument().getLength());
            }
        });

        btnOnar.addActionListener(e -> {
            String bozukVeri = txtBulutaUlasanVeri.getText();
            if(bozukVeri.isEmpty()) return;

            StringBuilder onarilanPaket = new StringBuilder(bozukVeri);
            txtKonsol.append("▶ [ONARIM] Sistem hatalı bitleri onarıyor...\n");

            for(int i = 0; i < orijinalPaket.length(); i++) {
                if(orijinalPaket.charAt(i) != bozukVeri.charAt(i)) {
                    char bit = bozukVeri.charAt(i);
                    onarilanPaket.setCharAt(i, bit == '0' ? '1' : '0'); 
                    txtKonsol.append("   -> " + (i + 1) + ". bit başarıyla kurtarıldı.\n");
                }
            }

            String gercekVeri = onarilanPaket.substring(0, txtIoTVeri.getText().length());
            txtOnarilanVeri.setText(gercekVeri); 
            
            txtKonsol.append("✅ [ONARIM] CRC mührü ayrıştırıldı. Saf veri elde edildi.\n");
            txtKonsol.append("🚀 [SİSTEM] Temiz veri güvenli bölgeye alındı!\n\n");

            txtKonsol.setCaretPosition(txtKonsol.getDocument().getLength());
            
            JOptionPane.showMessageDialog(this, "Sistem Onarımı Tamamlandı!\nOrijinal Veri: " + gercekVeri, "İşlem Başarılı", JOptionPane.INFORMATION_MESSAGE);
            btnOnar.setEnabled(false); 
        });
    }

    private JPanel ozelPanelOlustur(String baslik) {
        JPanel panel = new JPanel();
        panel.setBackground(bgPanel);
        TitledBorder border = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(fgNeonMavi, 1), 
            baslik, TitledBorder.LEFT, TitledBorder.TOP, 
            new Font("Segoe UI", Font.BOLD, 14), fgNeonMavi);
        panel.setBorder(BorderFactory.createCompoundBorder(border, BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        return panel;
    }

    private JLabel ozelEtiketOlustur(String metin) {
        JLabel label = new JLabel(metin);
        label.setForeground(fgMetin);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        return label;
    }

    private JTextField ozelTextFieldOlustur(String varsayilan) {
        JTextField txt = new JTextField(varsayilan);
        txt.setBackground(new Color(20, 20, 25));
        txt.setForeground(Color.WHITE);
        txt.setCaretColor(Color.WHITE);
        txt.setFont(new Font("Consolas", Font.BOLD, 15));
        txt.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(100, 100, 120)),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        return txt;
    }

    private JButton ozelButonOlustur(String metin, Color bgColor) {
        JButton btn = new JButton(metin);
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private String crcHesapla(String veri, String anahtar) {
        StringBuilder islem = new StringBuilder(veri);
        if (veri.length() == txtIoTVeri.getText().length()) {
            for (int i = 0; i < anahtar.length() - 1; i++) islem.append("0");
        }
        for (int i = 0; i <= islem.length() - anahtar.length(); i++) {
            if (islem.charAt(i) == '1') {
                for (int j = 0; j < anahtar.length(); j++) {
                    islem.setCharAt(i + j, islem.charAt(i + j) == anahtar.charAt(j) ? '0' : '1');
                }
            }
        }
        return islem.substring(islem.length() - anahtar.length() + 1);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CRCIotSimulation().setVisible(true));
    }
}