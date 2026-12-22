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
public class CongBoKetQua {
  private final Db db;
  private final Identity actor;
  private final IProjectAccessReader access;

  public CongBoKetQua(Db db, Identity actor, IProjectAccessReader access) {
    this.db = db;
    this.actor = actor;
    this.access = access;
  }

  public void congBo(String id, int version, java.time.Instant until) {
    var r = db.lock(BaoCaoTongKet.class, id);
    allow(access.isInstructor(r.projectId, actor.user()));
    check(r.version == version, "Sai phiên bản");
    var at = now();
    check(until == null || until.isAfter(at), "Hạn phúc khảo phải ở tương lai");
    r.appealUntil = until;
    r.congBoTamThoi(at);
  }
}
