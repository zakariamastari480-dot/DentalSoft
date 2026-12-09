package ma.dentalPro;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.ui.view.PatientFrame;

public class App {

    public static void main(String[] args) {
        var patientService = ApplicationContext.getInstance().getBean(PatientService.class);
        PatientFrame.afficher(patientService);
    }
}