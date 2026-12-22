package vn.edu.hust.projectmanagement.core;

import static vn.edu.hust.projectmanagement.core.Rules.*;

import java.io.IOException;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Profile("!demo")
@RestController
@RequestMapping("/api")
public class FinalReportController {
  private final KetThucDuAn finish;
  private final XemKetQua grades;
  private final CongBoKetQua publish;
  private final SuaDiem adjust;
  private final XuLyPhucKhao appeals;
  private final XuatBaoCao export;

  public FinalReportController(
      KetThucDuAn finish,
      XemKetQua grades,
      CongBoKetQua publish,
      SuaDiem adjust,
      XuLyPhucKhao appeals,
      XuatBaoCao export) {
    this.finish = finish;
    this.grades = grades;
    this.publish = publish;
    this.adjust = adjust;
    this.appeals = appeals;
    this.export = export;
  }

  public record Decision(String result, SuaDiem.Change change) {}

  @PostMapping("/projects/{p}/finish")
  public Object finish(@PathVariable String p,
      @RequestBody(required = false) Map<String, Double> teamwork) {
    return finish.thucHien(p, teamwork);
  }

  @GetMapping("/projects/{p}/final-report")
  public Object find(@PathVariable String p) {
    return Map.of("id", grades.find(p));
  }

  @GetMapping("/final-reports/{id}")
  public Object details(@PathVariable String id) {
    return grades.chiTiet(id);
  }

  @PutMapping("/final-reports/{id}/scores")
  public void adjust(@PathVariable String id, @RequestBody SuaDiem.Change change) {
    adjust.dieuChinh(id, change, null);
  }

  @PostMapping("/final-reports/{id}/publish")
  public void publish(@PathVariable String id, @RequestParam int version,
      @RequestParam(required = false) java.time.Instant until) {
    publish.congBo(id, version, until);
  }

  @GetMapping("/final-reports/{id}/mine")
  public Object mine(@PathVariable String id) {
    return grades.cuaToi(id);
  }

  @PostMapping("/final-reports/{id}/appeals")
  public Object submit(@PathVariable String id, @RequestBody String reason) {
    return appeals.gui(id, reason);
  }

  @PostMapping("/appeals/{id}/resolve")
  public Object resolve(@PathVariable String id, @RequestBody Decision d) {
    return appeals.giaiQuyet(id, d.result, d.change);
  }

  @GetMapping("/final-reports/{id}/export")
  public ResponseEntity<byte[]> export(@PathVariable String id, @RequestParam String format)
      throws IOException {
    return export.xuat(id, format);
  }
}
