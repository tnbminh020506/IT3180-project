package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class XuatBaoCao {
  private final DocBangDiem reports;
  private final List<BoXuatBaoCao> exporters;

  public XuatBaoCao(DocBangDiem reports, List<BoXuatBaoCao> exporters) {
    this.reports = reports;
    this.exporters = exporters;
  }

  public ResponseEntity<byte[]> xuat(String id, String format) throws IOException {
    var e =
        found(exporters.stream().filter(x -> x.format().equals(format)).findFirst().orElse(null));
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(e.contentType()))
        .header("Content-Disposition", "attachment; filename=grades." + e.format())
        .body(e.tao(reports.chiTiet(id)));
  }
}
