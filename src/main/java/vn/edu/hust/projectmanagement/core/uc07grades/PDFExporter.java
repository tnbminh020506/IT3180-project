package vn.edu.hust.projectmanagement.core.uc07grades;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class PDFExporter implements BoXuatBaoCao {
  public String format() {
    return "pdf";
  }

  public String contentType() {
    return "application/pdf";
  }

  public byte[] tao(XemKetQua.Details data) throws IOException {
    try (var pdf = new org.apache.pdfbox.pdmodel.PDDocument();
        var bytes = new ByteArrayOutputStream()) {
      var font =
          new org.apache.pdfbox.pdmodel.font.PDType1Font(
              org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.COURIER);
      var grades = data.grades();
      for (int start = 0; start < grades.size(); start += 40) {
        var page = new org.apache.pdfbox.pdmodel.PDPage();
        pdf.addPage(page);
        try (var stream = new org.apache.pdfbox.pdmodel.PDPageContentStream(pdf, page)) {
          stream.beginText();
          stream.setFont(font, 11);
          stream.setLeading(16);
          stream.newLineAtOffset(40, 740);
          stream.showText("TeamMatch | Project " + data.report().projectId);
          stream.newLine();
          stream.showText("Member ID                                Team       Final");
          stream.newLine();
          for (var g : grades.subList(start, Math.min(start + 40, grades.size()))) {
            stream.showText(
                String.format(
                    Locale.ROOT,
                    "%-40s %6.2f     %6.2f",
                    g.memberId,
                    data.team().commonScore,
                    g.totalScore));
            stream.newLine();
          }
          stream.endText();
        }
      }
      pdf.save(bytes);
      return bytes.toByteArray();
    }
  }
}
