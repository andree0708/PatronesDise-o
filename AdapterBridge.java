import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

interface Storage {
    boolean connect();
    List<String> getAvailableFiles();
    String getDeviceInfo();
    void disconnect();
}

class Usb {
    private boolean connected;
    private final String deviceId;
    private final long capacityBytes;
    private long usedBytes;
    private static final String[] LEGACY_USB_FILES = {
        "musica_01.mp3", "musica_02.mp3", "pelicula_aventura.mp4",
        "documento.pdf", "foto_vacaciones.jpg", "podcast_tech.mp3"
    };

    public Usb() {
        this.deviceId = "USB-" + Integer.toHexString(System.identityHashCode(this)).toUpperCase();
        this.capacityBytes = 16L * 1024 * 1024 * 1024;
        this.usedBytes = 8L * 1024 * 1024 * 1024;
        this.connected = false;
    }

    public void connectUsb() {
        if (connected) return;
        usedBytes = usedBytes + (long) (Math.random() * 1024 * 1024);
        if (usedBytes > capacityBytes) usedBytes = capacityBytes - 1024;
        connected = true;
    }

    public List<String> readUsbFiles() {
        List<String> raw = new ArrayList<>();
        if (!connected) return raw;
        for (String f : LEGACY_USB_FILES) raw.add("/usb/vol1/" + f);
        return raw;
    }

    public boolean isConnected() { return connected; }
    public String getDeviceId() { return deviceId; }
    public long getCapacityBytes() { return capacityBytes; }
    public long getUsedBytes() { return usedBytes; }
    public void disconnectUsb() { connected = false; }
}

class UsbAdapter implements Storage {
    private final Usb usbDevice;
    private static final String[] EXTENSIONES_MEDIA = { ".mp3", ".mp4", ".wav", ".mkv", ".avi" };

    public UsbAdapter(Usb usbDevice) { this.usbDevice = usbDevice; }

    @Override
    public boolean connect() {
        if (usbDevice == null) return false;
        usbDevice.connectUsb();
        boolean ok = usbDevice.isConnected();
        if (ok && (usbDevice.getCapacityBytes() - usbDevice.getUsedBytes()) < 1024 * 1024) return false;
        return ok;
    }

    @Override
    public List<String> getAvailableFiles() {
        List<String> raw = usbDevice.readUsbFiles();
        List<String> result = new ArrayList<>();
        for (String path : raw) {
            String nombre = path.substring(path.lastIndexOf('/') + 1);
            String ext = nombre.contains(".") ? nombre.substring(nombre.lastIndexOf('.')).toLowerCase() : "";
            for (String permitida : EXTENSIONES_MEDIA) {
                if (ext.equals(permitida)) { result.add(nombre); break; }
            }
        }
        result.sort(String::compareToIgnoreCase);
        return result;
    }

    @Override
    public String getDeviceInfo() {
        if (!usbDevice.isConnected()) return "Dispositivo USB no conectado.";
        long cap = usbDevice.getCapacityBytes();
        long used = usbDevice.getUsedBytes();
        double freeGB = (cap - used) / (1024.0 * 1024.0 * 1024.0);
        double usedPct = (used * 100.0) / cap;
        return String.format("USB [%s] | Libre: %.2f GB | Usado: %.1f%%", usbDevice.getDeviceId(), freeGB, usedPct);
    }

    @Override
    public void disconnect() { usbDevice.disconnectUsb(); }
}

class SdCard {
    private boolean mounted;
    private final String serialNumber;
    private final long totalSectors;
    private long usedSectors;
    private static final String[] SD_CONTENT = {
        "concierto_live.mp3", "documental_naturaleza.mp4", "audiolibro.mp3",
        "video_familiar.mkv", "playlist_rock.mp3"
    };

    public SdCard() {
        this.serialNumber = "SD-" + (int) (Math.random() * 99999);
        this.totalSectors = 32L * 1024 * 1024;
        this.usedSectors = 12L * 1024 * 1024;
        this.mounted = false;
    }

    public void mountSd() { if (!mounted) mounted = true; }

    public List<String> listSdEntries() {
        List<String> entries = new ArrayList<>();
        if (!mounted) return entries;
        for (String s : SD_CONTENT) entries.add("\\SD\\Media\\" + s);
        return entries;
    }

    public boolean isMounted() { return mounted; }
    public String getSerialNumber() { return serialNumber; }
    public long getTotalSectors() { return totalSectors; }
    public long getUsedSectors() { return usedSectors; }
    public long getFreeBytes() { return (totalSectors - usedSectors) * 512L; }
    public void unmountSd() { mounted = false; }
}

class SdCardAdapter implements Storage {
    private final SdCard sdCard;
    private static final String[] EXTENSIONES_MEDIA = { ".mp3", ".mp4", ".wav", ".mkv", ".avi" };

    public SdCardAdapter(SdCard sdCard) { this.sdCard = sdCard; }

    @Override
    public boolean connect() {
        if (sdCard == null) return false;
        sdCard.mountSd();
        return sdCard.isMounted() && sdCard.getFreeBytes() >= 1024 * 1024;
    }

    @Override
    public List<String> getAvailableFiles() {
        List<String> raw = sdCard.listSdEntries();
        List<String> result = new ArrayList<>();
        for (String path : raw) {
            String name = path.replace("\\", "/");
            String fileName = name.substring(name.lastIndexOf('/') + 1);
            String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.')).toLowerCase() : "";
            for (String extPerm : EXTENSIONES_MEDIA) {
                if (ext.equals(extPerm)) { result.add(fileName); break; }
            }
        }
        result.sort(String::compareToIgnoreCase);
        return result;
    }

    @Override
    public String getDeviceInfo() {
        if (!sdCard.isMounted()) return "Tarjeta SD no montada.";
        long free = sdCard.getFreeBytes();
        long totalBytes = sdCard.getTotalSectors() * 512L;
        double freeGB = free / (1024.0 * 1024.0 * 1024.0);
        double usedPct = ((totalBytes - free) * 100.0) / totalBytes;
        return String.format("SD [%s] | Libre: %.2f GB | Usado: %.1f%%", sdCard.getSerialNumber(), freeGB, usedPct);
    }

    @Override
    public void disconnect() { sdCard.unmountSd(); }
}

interface OutputDevice {
    void display(String contentType, String metadata);
    void setVolume(int level);
    String getDeviceName();
}

interface Entertainment {
    void play();
    String getContentInfo();
}

class Music implements Entertainment {
    private final OutputDevice outputDevice;
    private final String trackName;
    private final String format;
    private final int durationSeconds;

    public Music(OutputDevice outputDevice, String trackName, String format, int durationSeconds) {
        this.outputDevice = outputDevice;
        this.trackName = trackName != null && !trackName.isEmpty() ? trackName : "Sin título";
        this.format = format != null && !format.isEmpty() ? format : "mp3";
        this.durationSeconds = durationSeconds > 0 ? durationSeconds : 180;
    }

    @Override
    public void play() {
        String[] soportados = { "mp3", "wav", "flac", "aac" };
        String fmt = format.toLowerCase();
        for (String s : soportados) {
            if (fmt.equals(s)) {
                String metadata = String.format("%s | %s | %d s", trackName, format, durationSeconds);
                outputDevice.display("music", metadata);
                return;
            }
        }
    }

    @Override
    public String getContentInfo() { return "Música: " + trackName + " (" + format + ", " + durationSeconds + " s)"; }
}

class Movie implements Entertainment {
    private final OutputDevice outputDevice;
    private final String title;
    private final String resolution;
    private final int durationMinutes;

    public Movie(OutputDevice outputDevice, String title, String resolution, int durationMinutes) {
        this.outputDevice = outputDevice;
        this.title = title != null && !title.isEmpty() ? title : "Sin título";
        this.resolution = resolution != null && !resolution.isEmpty() ? resolution : "1080p";
        this.durationMinutes = durationMinutes > 0 ? durationMinutes : 90;
    }

    @Override
    public void play() {
        String[] resoluciones = { "720p", "1080p", "4k", "480p" };
        String res = resolution.toLowerCase();
        for (String r : resoluciones) {
            if (res.equals(r)) {
                String metadata = String.format("%s | %s | %d min", title, resolution, durationMinutes);
                outputDevice.display("movie", metadata);
                return;
            }
        }
    }

    @Override
    public String getContentInfo() { return "Película: " + title + " (" + resolution + ", " + durationMinutes + " min)"; }
}

class Television implements OutputDevice {
    private int volume = 70;

    @Override
    public void display(String contentType, String metadata) {
        String modo = "movie".equalsIgnoreCase(contentType) ? "Video" : "Audio";
        System.out.println("[Televisión] " + modo + " | " + metadata + " | Vol: " + volume + "%");
    }

    @Override
    public void setVolume(int level) { volume = Math.max(0, Math.min(100, level)); }

    @Override
    public String getDeviceName() { return "Televisión"; }
}

class Speaker implements OutputDevice {
    private int volume = 50;

    @Override
    public void display(String contentType, String metadata) {
        System.out.println("[Altavoces] " + metadata + " | Vol: " + volume + "%");
    }

    @Override
    public void setVolume(int level) { volume = Math.max(0, Math.min(100, level)); }

    @Override
    public String getDeviceName() { return "Altavoces"; }
}

class Headphones implements OutputDevice {
    private int volume = 60;

    @Override
    public void display(String contentType, String metadata) {
        System.out.println("[Auriculares] " + metadata + " | Vol: " + volume + "%");
    }

    @Override
    public void setVolume(int level) { volume = Math.max(0, Math.min(100, level)); }

    @Override
    public String getDeviceName() { return "Auriculares"; }
}

@SuppressWarnings("serial")
class CentroEntretenimientoFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Color FONDO = new Color(253, 245, 250);
    private static final Color PANEL = new Color(255, 250, 252);
    private static final Color BOTON = new Color(219, 180, 210);
    private static final Color TEXTO_TITULO = new Color(120, 80, 110);
    private static final Font FUENTE_TITULO = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FUENTE_LABEL = new Font("Segoe UI", Font.PLAIN, 11);

    private final JComboBox<String> storageCombo;
    private final JButton connectBtn, disconnectBtn;
    private final DefaultListModel<String> filesModel;
    private final JList<String> filesList;
    private final JComboBox<String> contentTypeCombo, outputDeviceCombo;
    private final JSlider volumeSlider;
    private final JTextArea logArea;
    private final JLabel storageStatusLabel;
    private transient Storage currentStorage;

    public CentroEntretenimientoFrame() {
        setTitle("Centro de entretenimiento — Adapter y Bridge");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(620, 500);
        setLocationRelativeTo(null);
        getContentPane().setBackground(FONDO);

        storageCombo = new JComboBox<>(new String[] { "USB", "Tarjeta SD" });
        connectBtn = new JButton("Conectar");
        disconnectBtn = new JButton("Desconectar");
        filesModel = new DefaultListModel<>();
        filesList = new JList<>(filesModel);
        contentTypeCombo = new JComboBox<>(new String[] { "Música", "Película" });
        outputDeviceCombo = new JComboBox<>(new String[] { "Televisión", "Altavoces", "Auriculares" });
        volumeSlider = new JSlider(0, 100, 60);
        logArea = new JTextArea(8, 40);
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        storageStatusLabel = new JLabel("Sin dispositivo");

        aplicarEstiloBoton(connectBtn);
        aplicarEstiloBoton(disconnectBtn);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        main.setBackground(FONDO);

        JPanel pAdapter = panelConTitulo("Almacenamiento (Adapter)", PANEL);
        JPanel pAdapterTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        pAdapterTop.setBackground(PANEL);
        pAdapterTop.add(etiqueta("Dispositivo:"));
        pAdapterTop.add(storageCombo);
        pAdapterTop.add(connectBtn);
        pAdapterTop.add(disconnectBtn);
        pAdapterTop.add(storageStatusLabel);
        pAdapter.add(pAdapterTop, BorderLayout.NORTH);
        JPanel pLista = new JPanel(new BorderLayout(4, 4));
        pLista.setBackground(PANEL);
        pLista.add(etiqueta("Archivos:"), BorderLayout.NORTH);
        pLista.add(new JScrollPane(filesList), BorderLayout.CENTER);
        pAdapter.add(pLista, BorderLayout.CENTER);
        main.add(pAdapter, BorderLayout.NORTH);

        JPanel pBridge = panelConTitulo("Reproducción (Bridge)", PANEL);
        JPanel pBridgeOpts = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        pBridgeOpts.setBackground(PANEL);
        pBridgeOpts.add(etiqueta("Contenido:"));
        pBridgeOpts.add(contentTypeCombo);
        pBridgeOpts.add(etiqueta("Salida:"));
        pBridgeOpts.add(outputDeviceCombo);
        pBridgeOpts.add(etiqueta("Volumen:"));
        volumeSlider.setPreferredSize(new Dimension(90, 26));
        pBridgeOpts.add(volumeSlider);
        JButton playBtn = new JButton("Reproducir");
        aplicarEstiloBoton(playBtn);
        pBridgeOpts.add(playBtn);
        pBridge.add(pBridgeOpts, BorderLayout.NORTH);
        main.add(pBridge, BorderLayout.CENTER);

        JPanel pLog = panelConTitulo("Log", PANEL);
        pLog.add(new JScrollPane(logArea), BorderLayout.CENTER);
        main.add(pLog, BorderLayout.SOUTH);

        connectBtn.addActionListener(new ActionListener() { @Override public void actionPerformed(ActionEvent e) { connectStorage(); } });
        disconnectBtn.addActionListener(new ActionListener() { @Override public void actionPerformed(ActionEvent e) { disconnectStorage(); } });
        playBtn.addActionListener(new ActionListener() { @Override public void actionPerformed(ActionEvent e) { playContent(); } });
        add(main);
    }

    private JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(FUENTE_LABEL);
        l.setForeground(TEXTO_TITULO);
        return l;
    }

    private JPanel panelConTitulo(String titulo, Color bg) {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(230, 210, 225), 1), titulo, 0, 0, FUENTE_TITULO, TEXTO_TITULO));
        return p;
    }

    private void aplicarEstiloBoton(JButton b) {
        b.setBackground(BOTON);
        b.setForeground(Color.WHITE);
        b.setFont(FUENTE_LABEL);
        b.setFocusPainted(false);
    }

    private void log(String message) {
        logArea.append(message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void connectStorage() {
        int idx = storageCombo.getSelectedIndex();
        if (idx < 0) return;
        String sel = storageCombo.getItemAt(idx);
        if (sel.startsWith("USB")) {
            currentStorage = new UsbAdapter(new Usb());
        } else {
            currentStorage = new SdCardAdapter(new SdCard());
        }
        boolean ok = currentStorage.connect();
        if (ok) {
            storageStatusLabel.setText("Conectado: " + currentStorage.getDeviceInfo());
            List<String> files = currentStorage.getAvailableFiles();
            filesModel.clear();
            for (String f : files) filesModel.addElement(f);
            log("Adapter: dispositivo conectado. " + currentStorage.getDeviceInfo());
            log("Archivos listados: " + files.size());
        } else {
            storageStatusLabel.setText("Error al conectar.");
            currentStorage = null;
            log("Adapter: fallo al conectar.");
        }
    }

    private void disconnectStorage() {
        if (currentStorage != null) {
            currentStorage.disconnect();
            log("Adapter: dispositivo desconectado.");
            storageStatusLabel.setText("Desconectado.");
            filesModel.clear();
            currentStorage = null;
        }
    }

    private void playContent() {
        int ctIdx = contentTypeCombo.getSelectedIndex();
        int outIdx = outputDeviceCombo.getSelectedIndex();
        if (ctIdx < 0 || outIdx < 0) return;
        String contentType = contentTypeCombo.getItemAt(ctIdx);
        String outputName = outputDeviceCombo.getItemAt(outIdx);
        OutputDevice out = null;
        if ("Televisión".equals(outputName)) out = new Television();
        else if ("Altavoces".equals(outputName)) out = new Speaker();
        else if ("Auriculares".equals(outputName)) out = new Headphones();
        if (out == null) return;
        out.setVolume(volumeSlider.getValue());
        Entertainment entertainment = "Música".equals(contentType)
            ? new Music(out, "Track desde almacenamiento", "mp3", 240)
            : new Movie(out, "Película desde almacenamiento", "1080p", 120);
        log("Bridge: " + entertainment.getContentInfo() + " → " + out.getDeviceName());
        entertainment.play();
        log("Bridge: reproducción ejecutada.");
    }
}

public class AdapterBridge {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                CentroEntretenimientoFrame frame = new CentroEntretenimientoFrame();
                frame.setVisible(true);
            }
        });
    }
}
