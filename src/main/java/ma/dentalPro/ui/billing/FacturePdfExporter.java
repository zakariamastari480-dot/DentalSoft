package ma.dentalPro.ui.billing;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FacturePdfExporter {

    private FacturePdfExporter() {}

    public static void exportFactureToPdf(Connection cn, long idFacture, File targetFile) throws Exception {
        String sqlHeader = """
                SELECT f.id_facture, f.numero_facture, f.date_emission,
                       f.montant_brut, f.part_mutuelle, f.montant_net, f.reste_a_payer, f.statut,
                       c.id_consultation, c.motif,
                       d.numero_dossier,
                       p.nom AS patient_nom, p.prenom AS patient_prenom, p.telephone AS patient_tel,
                       u.nom AS med_nom, u.prenom AS med_prenom,
                       cab.nom AS cabinet_nom, cab.adresse AS cabinet_adresse, cab.telephone AS cabinet_tel
                FROM factures f
                JOIN consultations c ON f.id_consultation = c.id_consultation
                JOIN dossiers_medicaux d ON c.id_dossier = d.id_dossier
                JOIN patients p ON d.id_patient = p.id_patient
                LEFT JOIN utilisateurs u ON c.id_medecin = u.id_utilisateur
                LEFT JOIN cabinets cab ON cab.id_cabinet = 1
                WHERE f.id_facture = ?
                """;

        String numeroFacture;
        String dateEmission;
        BigDecimal brut;
        BigDecimal mutuelle;
        BigDecimal net;
        BigDecimal reste;
        String statut;
        long idConsultation;
        String motif;
        String numeroDossier;
        String patientNom;
        String patientTel;
        String medecinNom;
        String cabinetNom;
        String cabinetAdresse;
        String cabinetTel;

        try (PreparedStatement ps = cn.prepareStatement(sqlHeader)) {
            ps.setLong(1, idFacture);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Facture introuvable : #" + idFacture);
                }
                numeroFacture = rs.getString("numero_facture");
                dateEmission = String.valueOf(rs.getDate("date_emission"));
                brut = rs.getBigDecimal("montant_brut");
                mutuelle = rs.getBigDecimal("part_mutuelle");
                net = rs.getBigDecimal("montant_net");
                reste = rs.getBigDecimal("reste_a_payer");
                statut = rs.getString("statut");
                idConsultation = rs.getLong("id_consultation");
                motif = nvl(rs.getString("motif"), "Consultation et soins dentaires");
                numeroDossier = nvl(rs.getString("numero_dossier"), "-");
                patientNom = (nvl(rs.getString("patient_prenom"), "") + " " + nvl(rs.getString("patient_nom"), "")).trim();
                patientTel = nvl(rs.getString("patient_tel"), "-");
                medecinNom = ("Dr. " + nvl(rs.getString("med_prenom"), "") + " " + nvl(rs.getString("med_nom"), "")).trim();
                cabinetNom = nvl(rs.getString("cabinet_nom"), "Cabinet Dentaire DentalPro");
                cabinetAdresse = nvl(rs.getString("cabinet_adresse"), "");
                cabinetTel = nvl(rs.getString("cabinet_tel"), "");
            }
        }

        List<String[]> paiements = new ArrayList<>();
        String sqlPaiements = """
                SELECT date_paiement, mode_paiement, montant
                FROM paiements
                WHERE id_facture = ?
                ORDER BY id_paiement ASC
                """;
        try (PreparedStatement ps = cn.prepareStatement(sqlPaiements)) {
            ps.setLong(1, idFacture);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    paiements.add(new String[]{
                            String.valueOf(rs.getDate("date_paiement")),
                            nvl(rs.getString("mode_paiement"), "-"),
                            formatMoney(rs.getBigDecimal("montant")) + " DH"
                    });
                }
            }
        }

        Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            PdfWriter.getInstance(doc, fos);
            doc.open();

            try {
                Color primary = new Color(15, 23, 42);
                Color accent = new Color(13, 148, 136);
                Color lightBg = new Color(241, 245, 249);
                Color border = new Color(203, 213, 225);

                Font fBrand = new Font(Font.HELVETICA, 18, Font.BOLD, primary);
                Font fSub = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
                Font fTitle = new Font(Font.HELVETICA, 15, Font.BOLD, accent);
                Font fSection = new Font(Font.HELVETICA, 11, Font.BOLD, primary);
                Font fLabel = new Font(Font.HELVETICA, 10, Font.BOLD, Color.DARK_GRAY);
                Font fValue = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.BLACK);
                Font fTotal = new Font(Font.HELVETICA, 12, Font.BOLD, primary);

                PdfPTable topTable = new PdfPTable(2);
                topTable.setWidthPercentage(100);
                topTable.setWidths(new float[]{60f, 40f});

                PdfPCell cabCell = new PdfPCell();
                cabCell.setBorder(Rectangle.NO_BORDER);
                cabCell.addElement(new Paragraph(cabinetNom, fBrand));
                if (!cabinetAdresse.isEmpty()) cabCell.addElement(new Paragraph(cabinetAdresse, fSub));
                if (!cabinetTel.isEmpty()) cabCell.addElement(new Paragraph("Tél : " + cabinetTel, fSub));

                PdfPCell facCell = new PdfPCell();
                facCell.setBorder(Rectangle.NO_BORDER);
                Paragraph pNum = new Paragraph("FACTURE N° " + numeroFacture, fTitle);
                pNum.setAlignment(Element.ALIGN_RIGHT);
                Paragraph pDate = new Paragraph("Date d'émission : " + dateEmission, fValue);
                pDate.setAlignment(Element.ALIGN_RIGHT);
                Paragraph pStat = new Paragraph("Statut : " + statut, fLabel);
                pStat.setAlignment(Element.ALIGN_RIGHT);
                facCell.addElement(pNum);
                facCell.addElement(pDate);
                facCell.addElement(pStat);

                topTable.addCell(cabCell);
                topTable.addCell(facCell);
                doc.add(topTable);
                doc.add(new Paragraph(" "));

                PdfPTable infoTable = new PdfPTable(2);
                infoTable.setWidthPercentage(100);
                infoTable.setWidths(new float[]{50f, 50f});

                infoTable.addCell(createInfoBox("PATIENT",
                        "Nom complet : " + patientNom + "\nDossier N° : " + numeroDossier + "\nTéléphone : " + patientTel,
                        fSection, fValue, lightBg, border));
                infoTable.addCell(createInfoBox("CONSULTATION",
                        "Consultation N° : " + idConsultation + "\nPraticien : " + medecinNom + "\nActe / Motif : " + motif,
                        fSection, fValue, lightBg, border));

                doc.add(infoTable);
                doc.add(new Paragraph(" "));

                PdfPTable amountTable = new PdfPTable(2);
                amountTable.setWidthPercentage(100);
                amountTable.setWidths(new float[]{70f, 30f});

                addHeaderRow(amountTable, new String[]{"Désignation", "Montant"}, lightBg, border, fLabel);
                addAmountRow(amountTable, motif, formatMoney(brut) + " DH", fValue, border, false);
                addAmountRow(amountTable, "Part prise en charge (Mutuelle)", "- " + formatMoney(mutuelle) + " DH", fValue, border, false);
                addAmountRow(amountTable, "Montant Net à Payer", formatMoney(net) + " DH", fTotal, border, true);
                addAmountRow(amountTable, "Reste à Payer", formatMoney(reste) + " DH", fTotal, border, true);

                doc.add(amountTable);
                doc.add(new Paragraph(" "));

                Paragraph pHist = new Paragraph("Règlements enregistrés", fSection);
                pHist.setSpacingAfter(6f);
                doc.add(pHist);

                PdfPTable payTable = new PdfPTable(3);
                payTable.setWidthPercentage(100);
                payTable.setWidths(new float[]{35f, 35f, 30f});
                addHeaderRow(payTable, new String[]{"Date", "Mode de paiement", "Montant versé"}, lightBg, border, fLabel);

                if (paiements.isEmpty()) {
                    PdfPCell empty = new PdfPCell(new Phrase("Aucun règlement enregistré pour le moment.", fSub));
                    empty.setColspan(3);
                    empty.setPadding(8f);
                    empty.setBorderColor(border);
                    payTable.addCell(empty);
                } else {
                    for (String[] row : paiements) {
                        for (int i = 0; i < 3; i++) {
                            PdfPCell cell = new PdfPCell(new Phrase(row[i], fValue));
                            cell.setPadding(7f);
                            cell.setBorderColor(border);
                            if (i == 2) cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                            payTable.addCell(cell);
                        }
                    }
                }
                doc.add(payTable);

                Paragraph footer = new Paragraph("\nDocument généré automatiquement par DentalPro.", fSub);
                footer.setAlignment(Element.ALIGN_CENTER);
                doc.add(footer);
            } finally {
                if (doc.isOpen()) {
                    doc.close();
                }
            }
        }
    }

    private static PdfPCell createInfoBox(String title, String content, Font fTitle, Font fBody, Color bg, Color border) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setBorderColor(border);
        cell.setPadding(10f);
        Paragraph pTitle = new Paragraph(title, fTitle);
        pTitle.setSpacingAfter(4f);
        cell.addElement(pTitle);
        cell.addElement(new Paragraph(content, fBody));
        return cell;
    }

    private static void addHeaderRow(PdfPTable table, String[] headers, Color bg, Color border, Font font) {
        for (int i = 0; i < headers.length; i++) {
            PdfPCell cell = new PdfPCell(new Phrase(headers[i], font));
            cell.setBackgroundColor(bg);
            cell.setBorderColor(border);
            cell.setPadding(8f);
            if (i == headers.length - 1) cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            table.addCell(cell);
        }
    }

    private static void addAmountRow(PdfPTable table, String label, String value, Font font, Color border, boolean boldRow) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, font));
        c1.setPadding(8f);
        c1.setBorderColor(border);
        if (boldRow) c1.setBackgroundColor(new Color(248, 250, 252));

        PdfPCell c2 = new PdfPCell(new Phrase(value, font));
        c2.setPadding(8f);
        c2.setBorderColor(border);
        c2.setHorizontalAlignment(Element.ALIGN_RIGHT);
        if (boldRow) c2.setBackgroundColor(new Color(248, 250, 252));

        table.addCell(c1);
        table.addCell(c2);
    }

    private static String formatMoney(BigDecimal val) {
        return String.format(Locale.US, "%.2f", val == null ? BigDecimal.ZERO : val);
    }

    private static String nvl(String s, String def) {
        return (s == null || s.isBlank()) ? def : s;
    }
}