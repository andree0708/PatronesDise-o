// Proyecto: Gestión de citas médicas con Abstract Factory (solo consola)

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// 1. Interfaces de servicios (productos)

interface LaboratoryService {
    void processLabTest(String patientName);
}

interface BillingService {
    void generateBill(String patientName);
}

interface NotificationService {
    void sendNotification(String patientName);
}

// 2. Interfaz de la fábrica abstracta

interface MedicalServiceFactory {
    LaboratoryService createLaboratoryService();
    BillingService createBillingService();
    NotificationService createNotificationService();
}

// 3. Implementaciones concretas de servicios para CLÍNICA PÚBLICA

class PublicLabSystem implements LaboratoryService {
    private final String systemName = "PublicLabSystem";
    private final String labLocation = "Laboratorio central de salud pública";

    @Override
    public void processLabTest(String patientName) {
        String orderId = "PUB-LAB-" + Math.abs(patientName.hashCode());
        System.out.println("[" + systemName + "] Registrando orden " + orderId
                + " en " + labLocation + " para el paciente: " + patientName);
    }
}

class GovernmentBillingSystem implements BillingService {
    private static final double BASE_FEE = 0.0;
    private static final double SUBSIDY_PERCENT = 100.0;

    @Override
    public void generateBill(String patientName) {
        System.out.println("[Gobierno] Calculando copago para: " + patientName);
        System.out.println("[Gobierno] Monto base: " + BASE_FEE + " (subsidio " + SUBSIDY_PERCENT + "%, paciente no paga).");
    }
}

class GovernmentSMSNotification implements NotificationService {
    private final String senderId = "SALUD-GOB";

    @Override
    public void sendNotification(String patientName) {
        System.out.println("[SMS Gobierno] Remitente: " + senderId);
        System.out.println("[SMS Gobierno] Enviando SMS de confirmación de cita al paciente: " + patientName);
    }
}

// 4. Implementaciones concretas de servicios para CLÍNICA PRIVADA

class PrivateLabAPI implements LaboratoryService {
    private final String apiEndpoint = "https://api.private-lab.com/orders";

    @Override
    public void processLabTest(String patientName) {
        String orderId = "PRIV-LAB-" + Math.abs(patientName.hashCode());
        System.out.println("[PrivateLabAPI] POST " + apiEndpoint);
        System.out.println("[PrivateLabAPI] Creando orden " + orderId + " para el paciente: " + patientName);
    }
}

class PrivatePaymentGateway implements BillingService {
    private static final double BASE_FEE = 50.0;
    private static final double TAX_PERCENT = 16.0;

    @Override
    public void generateBill(String patientName) {
        double tax = BASE_FEE * (TAX_PERCENT / 100.0);
        double total = BASE_FEE + tax;
        System.out.println("[Pago privado] Generando cargo para: " + patientName);
        System.out.println("[Pago privado] Subtotal: $" + BASE_FEE + "  IVA(" + TAX_PERCENT + "%): $" + tax + "  Total: $" + total);
    }
}

class WhatsAppNotification implements NotificationService {
    private final String businessNumber = "+57 300 000 0000";

    @Override
    public void sendNotification(String patientName) {
        System.out.println("[WhatsApp] Cuenta empresarial: " + businessNumber);
        System.out.println("[WhatsApp] Enviando mensaje de confirmación de cita a: " + patientName);
    }
}

// 5. Fábricas concretas

class PublicClinicFactory implements MedicalServiceFactory {
    @Override
    public LaboratoryService createLaboratoryService() {
        return new PublicLabSystem();
    }

    @Override
    public BillingService createBillingService() {
        return new GovernmentBillingSystem();
    }

    @Override
    public NotificationService createNotificationService() {
        return new GovernmentSMSNotification();
    }
}

class PrivateClinicFactory implements MedicalServiceFactory {
    @Override
    public LaboratoryService createLaboratoryService() {
        return new PrivateLabAPI();
    }

    @Override
    public BillingService createBillingService() {
        return new PrivatePaymentGateway();
    }

    @Override
    public NotificationService createNotificationService() {
        return new WhatsAppNotification();
    }
}

// 6. Servicio de citas médicas que depende solo de la fábrica abstracta

class AppointmentService {
    private static int sequence = 0;

    private final LaboratoryService laboratoryService;
    private final BillingService billingService;
    private final NotificationService notificationService;
    private final String clinicDescription;

    public AppointmentService(MedicalServiceFactory factory, String clinicDescription) {
        this.laboratoryService = factory.createLaboratoryService();
        this.billingService = factory.createBillingService();
        this.notificationService = factory.createNotificationService();
        this.clinicDescription = clinicDescription;
    }

    public void scheduleAppointment(String patientName) {
        int appointmentId = ++sequence;
        LocalDateTime now = LocalDateTime.now();
        String formattedDate = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

        System.out.println("===== Cita #" + appointmentId + " | " + clinicDescription + " | " + formattedDate + " =====");

        laboratoryService.processLabTest(patientName);
        billingService.generateBill(patientName);
        notificationService.sendNotification(patientName);

        System.out.println("===== Fin del flujo de cita para: " + patientName + " =====");
        System.out.println();
    }
}

// 7. Clase principal para probar ambas clínicas

public class AbstractFactory {
    public static void main(String[] args) {
        // Cambiar este valor entre "PUBLIC" y "PRIVATE" para probar las dos familias de servicios
        String clinicType = "PUBLIC";

        MedicalServiceFactory factory;
        String clinicDescription;

        if ("PUBLIC".equalsIgnoreCase(clinicType)) {
            factory = new PublicClinicFactory();
            clinicDescription = "Clínica pública";
            System.out.println("=== Clínica pública seleccionada ===");
        } else if ("PRIVATE".equalsIgnoreCase(clinicType)) {
            factory = new PrivateClinicFactory();
            clinicDescription = "Clínica privada";
            System.out.println("=== Clínica privada seleccionada ===");
        } else {
            System.out.println("Tipo de clínica no válido. Use \"PUBLIC\" o \"PRIVATE\".");
            return;
        }

        AppointmentService appointmentService = new AppointmentService(factory, clinicDescription);
        appointmentService.scheduleAppointment("Paciente Demo");
    }
}

