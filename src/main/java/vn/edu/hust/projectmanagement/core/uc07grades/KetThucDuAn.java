package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.IProjectAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;
import vn.edu.hust.projectmanagement.core.uc04work.Task;

@Profile("!demo")
@Service
@Transactional
public class KetThucDuAn {
  private final Db db;
  private final Identity actor;
  private final IProjectAccessReader access;
  private final ThuThapNguonDiem sources;
  private final TongHopDiemDuAn calculator;

  public KetThucDuAn(
      Db db,
      Identity actor,
      IProjectAccessReader access,
      ThuThapNguonDiem sources,
      TongHopDiemDuAn calculator) {
    this.db = db;
    this.actor = actor;
    this.access = access;
    this.sources = sources;
    this.calculator = calculator;
  }

  private void component(String team, String individual, String type, Double value) {
    if (value == null) return;
    var c = new DiemThanhPhan();
    c.teamGradeId = team;
    c.individualGradeId = individual;
    c.type = type;
    c.kiemTraThangDiem(value);
    c.value = value;
    c.sourceStatus = "CAPTURED";
    db.add(c);
  }

  public BaoCaoTongKet thucHien(String p, java.util.Map<String, Double> teamwork) {
    var project = db.lock(Project.class, p);
    allow(access.isInstructor(p, actor.user()));
    project.active();
    var at = now();
    var snapshot = calculator.chotNguon(sources.doc(project, at));
    var report = new BaoCaoTongKet();
    report.ghiKetQua(p, snapshot);
    db.add(report);
    var group = new BangDiemNhom();
    group.teamId = project.teamId;
    group.reportId = report.id;
    group.commonScore = round(10 * snapshot.progress().approvedRatio());
    db.add(group);
    if (teamwork == null) component(group.id, null, "TEAM", group.commonScore);
    else check(teamwork.keySet().equals(snapshot.members()), "Cần nhập điểm cho đúng danh sách nhóm");
    for (var result : snapshot.reviews()) {
      var row = new BangDiemCaNhan();
      row.memberId = result.memberId;
      row.teamGradeId = group.id;
      if (teamwork == null) {
        row.totalScore = calculator.tinhDiem(snapshot, result);
        db.add(row);
      } else {
        var tasks = db.list(Task.class, "id in (select a.taskId from RowTaskAssignment a where a.memberId=?1 and a.finishedAt is null) and planId in (select t.id from RowTaskPlan t where t.projectId=?2)", row.memberId, p);
        var collaboration = teamwork.get(row.memberId);
        check(!tasks.isEmpty() && collaboration != null && result.aggregateScore != null,
            "Thiếu nhiệm vụ cá nhân, điểm làm việc nhóm hoặc đánh giá chéo");
        double progress = round(10.0 * tasks.stream().filter(Task::isCompleted).count() / tasks.size());
        row.totalScore = TinhDiemTheoHocPhan.demo(progress, collaboration, result.aggregateScore);
        db.add(row);
        component(null, row.id, "PROGRESS", progress);
        component(null, row.id, "TEAMWORK", collaboration);
      }
      component(null, row.id, "PEER", result.aggregateScore);
    }
    new DuAn(project).ketThuc(at);
    return report;
  }
}
