import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;


enum Country { COLOMBIA, MEXICO, ARGENTINA, CHILE }

enum DocumentType {
    FACTURA_ELECTRONICA,
    CONTRATO_LEGAL,
    REPORTE_FINANCIERO,
    CERTIFICADO_DIGITAL,
    DECLARACION_TRIBUTARIA
}

class DocumentInfo {
    final String filePath;
    final String format;   
    final DocumentType type;
    final Country country;
    final String fileName;

    DocumentInfo(String filePath, String format, DocumentType type, Country country) {
        this.filePath = filePath;
        this.fileName = new File(filePath).getName();
        this.format = format == null || format.isEmpty() ? "txt" : format.toLowerCase();
        this.type = type;
        this.country = country;
    }
}

class ProcessingResult {
    final boolean success;
    final String message;
    final String documentId;
    final String fileName;

    ProcessingResult(boolean success, String message, String documentId, String fileName) {
        this.success = success;
        this.message = message;
        this.documentId = documentId;
        this.fileName = fileName;
    }
}


interface DocumentProcessor {
    ProcessingResult process(DocumentInfo document);
}



class FacturaElectronicaProcessor implements DocumentProcessor {
    @Override
    public ProcessingResult process(DocumentInfo doc) {
        String id = "FACT-" + doc.country.name().substring(0, 2) + "-" + System.currentTimeMillis();
        switch (doc.country) {
            case COLOMBIA:
                return new ProcessingResult(true, "Factura validada según DIAN (Colombia). " + doc.fileName, id, doc.fileName);
            case MEXICO:
                return new ProcessingResult(true, "Factura validada según SAT (México). " + doc.fileName, id, doc.fileName);
            case ARGENTINA:
                return new ProcessingResult(true, "Factura validada según AFIP (Argentina). " + doc.fileName, id, doc.fileName);
            case CHILE:
                return new ProcessingResult(true, "Factura validada según SII (Chile). " + doc.fileName, id, doc.fileName);
            default:
                return new ProcessingResult(false, "País no soportado para factura.", id, doc.fileName);
        }
    }
}

class ContratoLegalProcessor implements DocumentProcessor {
    @Override
    public ProcessingResult process(DocumentInfo doc) {
        String id = "CONT-" + doc.country.name().substring(0, 2) + "-" + System.currentTimeMillis();
        switch (doc.country) {
            case COLOMBIA:
                return new ProcessingResult(true, "Contrato revisado según normativa colombiana. " + doc.fileName, id, doc.fileName);
            case MEXICO:
                return new ProcessingResult(true, "Contrato revisado según normativa mexicana. " + doc.fileName, id, doc.fileName);
            case ARGENTINA:
                return new ProcessingResult(true, "Contrato revisado según normativa argentina. " + doc.fileName, id, doc.fileName);
            case CHILE:
                return new ProcessingResult(true, "Contrato revisado según normativa chilena. " + doc.fileName, id, doc.fileName);
            default:
                return new ProcessingResult(false, "País no soportado para contrato.", id, doc.fileName);
        }
    }
}

class ReporteFinancieroProcessor implements DocumentProcessor {
    @Override
    public ProcessingResult process(DocumentInfo doc) {
        String id = "REP-" + doc.country.name().substring(0, 2) + "-" + System.currentTimeMillis();
        switch (doc.country) {
            case COLOMBIA:
                return new ProcessingResult(true, "Reporte financiero validado (Colombia - estándar local). " + doc.fileName, id, doc.fileName);
            case MEXICO:
                return new ProcessingResult(true, "Reporte financiero validado (México - estándar local). " + doc.fileName, id, doc.fileName);
            case ARGENTINA:
                return new ProcessingResult(true, "Reporte financiero validado (Argentina - estándar local). " + doc.fileName, id, doc.fileName);
            case CHILE:
                return new ProcessingResult(true, "Reporte financiero validado (Chile - estándar local). " + doc.fileName, id, doc.fileName);
            default:
                return new ProcessingResult(false, "País no soportado para reporte financiero.", id, doc.fileName);
        }
    }
}

class CertificadoDigitalProcessor implements DocumentProcessor {
    @Override
    public ProcessingResult process(DocumentInfo doc) {
        String id = "CERT-" + doc.country.name().substring(0, 2) + "-" + System.currentTimeMillis();
        switch (doc.country) {
            case COLOMBIA:
                return new ProcessingResult(true, "Certificado digital validado (Colombia - entidad certificadora). " + doc.fileName, id, doc.fileName);
            case MEXICO:
                return new ProcessingResult(true, "Certificado digital validado (México - entidad certificadora). " + doc.fileName, id, doc.fileName);
            case ARGENTINA:
                return new ProcessingResult(true, "Certificado digital validado (Argentina - entidad certificadora). " + doc.fileName, id, doc.fileName);
            case CHILE:
                return new ProcessingResult(true, "Certificado digital validado (Chile - entidad certificadora). " + doc.fileName, id, doc.fileName);
            default:
                return new ProcessingResult(false, "País no soportado para certificado.", id, doc.fileName);
        }
    }
}

class DeclaracionTributariaProcessor implements DocumentProcessor {
    @Override
    public ProcessingResult process(DocumentInfo doc) {
        String id = "DECL-" + doc.country.name().substring(0, 2) + "-" + System.currentTimeMillis();
        switch (doc.country) {
            case COLOMBIA:
                return new ProcessingResult(true, "Declaración tributaria validada (Colombia - DIAN). " + doc.fileName, id, doc.fileName);
            case MEXICO:
                return new ProcessingResult(true, "Declaración tributaria validada (México - SAT). " + doc.fileName, id, doc.fileName);
            case ARGENTINA:
                return new ProcessingResult(true, "Declaración tributaria validada (Argentina - AFIP). " + doc.fileName, id, doc.fileName);
            case CHILE:
                return new ProcessingResult(true, "Declaración tributaria validada (Chile - SII). " + doc.fileName, id, doc.fileName);
            default:
                return new ProcessingResult(false, "País no soportado para declaración.", id, doc.fileName);
        }
    }
}


abstract class DocumentProcessorCreator {
    public abstract DocumentProcessor createProcessor();
}


class FacturaProcessorCreator extends DocumentProcessorCreator {
    @Override
    public DocumentProcessor createProcessor() {
        return new FacturaElectronicaProcessor();
    }
}

class ContratoProcessorCreator extends DocumentProcessorCreator {
    @Override
    public DocumentProcessor createProcessor() {
        return new ContratoLegalProcessor();
    }
}

class ReporteFinancieroProcessorCreator extends DocumentProcessorCreator {
    @Override
    public DocumentProcessor createProcessor() {
        return new ReporteFinancieroProcessor();
    }
}

class CertificadoDigitalProcessorCreator extends DocumentProcessorCreator {
    @Override
    public DocumentProcessor createProcessor() {
        return new CertificadoDigitalProcessor();
    }
}

class DeclaracionTributariaProcessorCreator extends DocumentProcessorCreator {
    @Override
    public DocumentProcessor createProcessor() {
        return new DeclaracionTributariaProcessor();
    }
}


class CreatorFactory {
    static DocumentProcessorCreator getCreator(DocumentType type) {
        switch (type) {
            case FACTURA_ELECTRONICA: return new FacturaProcessorCreator();
            case CONTRATO_LEGAL: return new ContratoProcessorCreator();
            case REPORTE_FINANCIERO: return new ReporteFinancieroProcessorCreator();
            case CERTIFICADO_DIGITAL: return new CertificadoDigitalProcessorCreator();
            case DECLARACION_TRIBUTARIA: return new DeclaracionTributariaProcessorCreator();
            default: return new FacturaProcessorCreator();
        }
    }
}


class FormatHelper {
    private static final Set<String> ALLOWED = new HashSet<>(Arrays.asList("pdf", "doc", "docx", "md", "csv", "txt", "xlsx"));

    static String getFormatFromPath(String path) {
        if (path == null) return "txt";
        int i = path.lastIndexOf('.');
        if (i < 0 || i >= path.length() - 1) return "txt";
        String ext = path.substring(i + 1).toLowerCase();
        return ALLOWED.contains(ext) ? ext : "txt";
    }

    static boolean isAllowedFormat(String path) {
        return ALLOWED.contains(getFormatFromPath(path));
    }
}


class BatchProcessor {
    private final List<String> logLines = new ArrayList<>();
    private final List<String> errorLog = new ArrayList<>();

    List<String> getLogLines() { return new ArrayList<>(logLines); }
    List<String> getErrorLog() { return new ArrayList<>(errorLog); }

    void processBatch(List<DocumentInfo> documents) {
        logLines.clear();
        errorLog.clear();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        logLines.add("=== Inicio de lote: " + timestamp + " | Total documentos: " + documents.size() + " ===");

        int processed = 0;
        int failed = 0;

        for (int i = 0; i < documents.size(); i++) {
            DocumentInfo doc = documents.get(i);
            int num = i + 1;
            try {
                DocumentProcessorCreator creator = CreatorFactory.getCreator(doc.type);
                DocumentProcessor processor = creator.createProcessor();
                ProcessingResult result = processor.process(doc);

                if (result.success) {
                    logLines.add("[" + num + "] OK - " + result.fileName + " | " + result.message);
                    processed++;
                } else {
                    logLines.add("[" + num + "] ERROR - " + result.fileName + " | " + result.message);
                    errorLog.add("Doc " + num + " (" + result.fileName + "): " + result.message);
                    failed++;
                }
            } catch (Exception e) {
                String errMsg = "Error procesando documento " + num + " (" + doc.fileName + "): " + e.getMessage();
                logLines.add("[" + num + "] FALLO - " + doc.fileName + " | " + e.getMessage());
                errorLog.add(errMsg);
                failed++;
                
            }
        }

        logLines.add("=== Fin de lote: procesados OK=" + processed + ", fallidos=" + failed + " ===");
    }
}


class GlobalDocsFrame extends JFrame {
    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> fileList = new JList<>(listModel);
    private final JTextArea logArea = new JTextArea(12, 50);
    private final JComboBox<Country> countryCombo = new JComboBox<>(Country.values());
    private final JComboBox<DocumentType> typeCombo = new JComboBox<>(DocumentType.values());
    private final JLabel statusLabel = new JLabel("Agregue archivos y seleccione país y tipo de documento.");

    GlobalDocsFrame() {
        setTitle("GlobalDocs Solutions - Procesamiento de documentos");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(620, 560);
        setLocationRelativeTo(null);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        main.setBackground(new Color(248, 250, 252));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        top.setBackground(main.getBackground());
        top.add(new JLabel("País:"));
        top.add(countryCombo);
        top.add(new JLabel("Tipo de documento:"));
        typeCombo.setPreferredSize(new Dimension(220, 25));
        top.add(typeCombo);
        top.add(statusLabel);
        main.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(8, 8));
        center.setBackground(main.getBackground());
        center.add(new JLabel("Archivos en el lote:"), BorderLayout.NORTH);
        fileList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        center.add(new JScrollPane(fileList), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        buttons.setBackground(main.getBackground());
        JButton addBtn = new JButton("Agregar archivos");
        JButton removeBtn = new JButton("Quitar selección");
        JButton processBtn = new JButton("Procesar lote");
        addBtn.addActionListener(e -> addFiles());
        removeBtn.addActionListener(e -> removeSelected());
        processBtn.addActionListener(e -> processBatch());
        buttons.add(addBtn);
        buttons.add(removeBtn);
        buttons.add(processBtn);
        center.add(buttons, BorderLayout.SOUTH);
        main.add(center, BorderLayout.CENTER);

        JPanel logPanel = new JPanel(new BorderLayout(6, 6));
        logPanel.setBackground(main.getBackground());
        logPanel.add(new JLabel("Log de procesamiento (éxitos y errores):"), BorderLayout.NORTH);
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        logPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);
        main.add(logPanel, BorderLayout.SOUTH);

        add(main);
    }

    private void addFiles() {
        JFileChooser fc = new JFileChooser();
        fc.setMultiSelectionEnabled(true);
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File[] files = fc.getSelectedFiles();
        for (File f : files) {
            if (f.isFile() && FormatHelper.isAllowedFormat(f.getPath()))
                listModel.addElement(f.getAbsolutePath());
            else if (f.isFile())
                JOptionPane.showMessageDialog(this, "Formato no soportado: " + f.getName() + ". Use: pdf, doc, docx, md, csv, txt, xlsx.");
        }
        statusLabel.setText("Archivos en lote: " + listModel.getSize());
    }

    private void removeSelected() {
        int[] indices = fileList.getSelectedIndices();
        for (int i = indices.length - 1; i >= 0; i--)
            listModel.remove(indices[i]);
    }

    private void processBatch() {
        if (listModel.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Agregue al menos un archivo al lote.");
            return;
        }
        Country country = (Country) countryCombo.getSelectedItem();
        DocumentType type = (DocumentType) typeCombo.getSelectedItem();

        List<DocumentInfo> docs = new ArrayList<>();
        for (int i = 0; i < listModel.getSize(); i++) {
            String path = listModel.get(i);
            docs.add(new DocumentInfo(path, FormatHelper.getFormatFromPath(path), type, country));
        }

        BatchProcessor batch = new BatchProcessor();
        batch.processBatch(docs);

        StringBuilder sb = new StringBuilder();
        for (String line : batch.getLogLines())
            sb.append(line).append("\n");
        if (!batch.getErrorLog().isEmpty()) {
            sb.append("\n--- Errores para revisión ---\n");
            for (String err : batch.getErrorLog())
                sb.append(err).append("\n");
        }
        logArea.setText(sb.toString());
    }
}


public class Factory {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> {
            GlobalDocsFrame frame = new GlobalDocsFrame();
            frame.setVisible(true);
        });
    }
}
