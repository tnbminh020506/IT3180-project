package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Profile("!demo")
@Repository
public class Db {
  @jakarta.persistence.PersistenceContext public jakarta.persistence.EntityManager em;
  public final JdbcTemplate sql;

  public Db(JdbcTemplate sql) {
    this.sql = sql;
  }

  public <T> T get(Class<T> c, String id) {
    return found(em.find(c, need(id)));
  }

  public <T> T lock(Class<T> c, String id) {
    T x = get(c, id);
    em.refresh(x, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
    return x;
  }

  public <T> T add(T row) {
    em.persist(row);
    return row;
  }

  public void bump(Object row) {
    em.lock(row, jakarta.persistence.LockModeType.PESSIMISTIC_FORCE_INCREMENT);
  }

  public void flush() {
    em.flush();
  }

  public void remove(Object row) {
    em.remove(row);
  }

  public <T> List<T> list(Class<T> c, String where, Object... args) {
    var q = em.createQuery("from Row" + c.getSimpleName() + " x where " + where, c);
    for (int i = 0; i < args.length; i++) q.setParameter(i + 1, args[i]);
    return q.getResultList();
  }

  public <T> T one(Class<T> c, String where, Object... args) {
    return list(c, where, args).stream().findFirst().orElse(null);
  }
}
