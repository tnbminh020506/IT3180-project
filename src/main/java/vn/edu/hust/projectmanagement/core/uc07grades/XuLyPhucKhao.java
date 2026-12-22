package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.IProjectAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;

@Profile("!demo")
@Service
@Transactional
public class XuLyPhucKhao {
  private final Db db;
  private final Identity actor;
  private final IProjectAccessReader access;
  private final SuaDiem adjust;

  public XuLyPhucKhao(Db db, Identity actor, IProjectAccessReader access, SuaDiem adjust) {
    this.db = db;
    this.actor = actor;
    this.access = access;
    this.adjust = adjust;
  }

  public YeuCauPhucKhao gui(String id, String text) {
    var report = db.get(BaoCaoTongKet.class, id);
    var m = access.member(report.projectId, actor.user());
    allow(report.publishedAt != null);
    check(report.appealUntil == null || now().isBefore(report.appealUntil), "Đã hết hạn phúc khảo");
    var appeal = new YeuCauPhucKhao();
    appeal.gui(id, m.id, text);
    return db.add(appeal);
  }

  public YeuCauPhucKhao giaiQuyet(String id, String decision, SuaDiem.Change change) {
    var appeal = db.lock(YeuCauPhucKhao.class, id);
    var report = db.get(BaoCaoTongKet.class, appeal.reportId);
    allow(access.isInstructor(report.projectId, actor.user()));
    check("OPEN".equals(appeal.status), "Đã xử lý");
    if (change != null) adjust.dieuChinh(report.id, change, appeal);
    appeal.giaiQuyet(actor.user(), decision, now());
    return appeal;
  }
}
