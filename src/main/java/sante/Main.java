package sante;

import javax.swing.*;
import sante.CrudPanel.Field;

public class Main {
    static Field f(String column, String label, String type) {
        return new Field(column, label, type);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Field patient = f("id_patient", "Patient", "F:SELECT id, CONCAT(nom,' (n° ',id,')') FROM patient ORDER BY nom");
            Field medecin = f("id_medecin", "Médecin", "F:SELECT id, nom FROM medecin ORDER BY nom");
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Patients", new CrudPanel("patient", f("nom", "Nom", "T"), f("sexe", "Sexe", "L:F,M"),
                    f("date_naissance", "Date de naissance", "D"), f("telephone", "Téléphone", "O")));
            tabs.addTab("Médecins", new CrudPanel("medecin", f("nom", "Nom", "T"),
                    f("specialite", "Spécialité", "T"), f("telephone", "Téléphone", "O")));
            tabs.addTab("Rendez-vous", new CrudPanel("rendez_vous", patient, medecin,
                    f("date_heure", "Date et heure", "H"), f("statut", "Statut", "L:Prévu,Honoré,Annulé")));
            tabs.addTab("Consultations", new CrudPanel("consultation", patient, medecin,
                    f("date_consultation", "Date", "D"), f("motif", "Motif", "T"), f("diagnostic", "Diagnostic", "O")));
            tabs.addTab("Prescriptions", new CrudPanel("prescription",
                    f("id_consultation", "Consultation", "F:SELECT c.id, CONCAT('n° ',c.id,' - ',p.nom,' - ',c.date_consultation) "
                            + "FROM consultation c JOIN patient p ON p.id=c.id_patient ORDER BY c.id DESC"),
                    f("medicament", "Médicament", "T"), f("posologie", "Posologie", "T"), f("duree", "Durée", "T")));
            tabs.addChangeListener(e -> ((CrudPanel) tabs.getSelectedComponent()).refresh());

            JFrame frame = new JFrame("Centre de santé - Gestion des consultations");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(tabs);
            frame.setSize(950, 650);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            ((CrudPanel) tabs.getSelectedComponent()).refresh();
        });
    }
}
