package vn.edu.hust.projectmanagement.core.uc07grades;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class ExcelExporter implements BoXuatBaoCao {
  public String format() {
    return "xlsx";
  }

  public String contentType() {
    return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
  }

  public byte[] tao(XemKetQua.Details data) throws IOException {
    try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        var bytes = new ByteArrayOutputStream()) {
      var sheet = book.createSheet("Bảng điểm");
      var head = sheet.createRow(0);
      head.createCell(0).setCellValue("Thành viên");
      head.createCell(1).setCellValue("Điểm nhóm");
      head.createCell(2).setCellValue("Tổng kết");
      int i = 1;
      for (var g : data.grades()) {
        var row = sheet.createRow(i++);
        row.createCell(0).setCellValue(g.memberId);
        row.createCell(1).setCellValue(data.team().commonScore);
        row.createCell(2).setCellValue(g.totalScore);
      }
      sheet.setColumnWidth(0, 42 * 256);
      sheet.setColumnWidth(1, 16 * 256);
      sheet.setColumnWidth(2, 16 * 256);
      book.write(bytes);
      return bytes.toByteArray();
    }
  }
}
