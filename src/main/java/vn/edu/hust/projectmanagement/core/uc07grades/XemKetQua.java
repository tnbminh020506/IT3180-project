package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.IProjectAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;

@Profile("!demo")
@Service
@Transactional
public class XemKetQua implements DocBangDiem {
  private final Db db;
  private final Identity actor;
  private final IProjectAccessReader access;

  public XemKetQua(Db db, Identity actor, IProjectAccessReader access) {
    this.db = db;
    this.actor = actor;
    this.access = access;
  }

  public record Details(
      BaoCaoTongKet report,
      BangDiemNhom team,
      List<BangDiemCaNhan> grades,
      List<DiemThanhPhan> parts,
      List<YeuCauPhucKhao> appeals,
      List<DieuChinhDiem> changes) {}

  public String find(String p) {
    var user = actor.user();
    allow(access.isInstructor(p, user) || access.isMember(p, user));
    return found(db.one(BaoCaoTongKet.class, "projectId=?1", p)).id;
  }

  public Details chiTiet(String id) {
    var report = db.get(BaoCaoTongKet.class, id);
    allow(access.isInstructor(report.projectId, actor.user()));
    var team = found(db.one(BangDiemNhom.class, "reportId=?1", id));
    var grades = db.list(BangDiemCaNhan.class, "teamGradeId=?1 order by memberId", team.id);
    var parts =
        db.list(
            DiemThanhPhan.class,
            "teamGradeId=?1 or individualGradeId in(select i.id from RowBangDiemCaNhan i where"
                + " i.teamGradeId=?1)",
            team.id);
    var changes =
        parts.stream()
            .flatMap(c -> db.list(DieuChinhDiem.class, "componentId=?1 order by at", c.id).stream())
            .toList();
    return new Details(
        report, team, grades, parts, db.list(YeuCauPhucKhao.class, "reportId=?1", id), changes);
  }

  public Object cuaToi(String id) {
    var report = db.get(BaoCaoTongKet.class, id);
    var m = access.member(report.projectId, actor.user());
    var team = found(db.one(BangDiemNhom.class, "reportId=?1", id));
    allow(team.diemDaCongBo(report));
    var grade =
        found(db.one(BangDiemCaNhan.class, "teamGradeId=?1 and memberId=?2", team.id, m.id));
    return Map.of(
        "grade",
        grade,
        "components",
        grade.layDiemThanhPhan(
            db.list(
                DiemThanhPhan.class, "teamGradeId=?1 or individualGradeId=?2", team.id, grade.id)),
        "appeals",
        db.list(YeuCauPhucKhao.class, "reportId=?1 and senderId=?2", id, m.id));
  }
}
