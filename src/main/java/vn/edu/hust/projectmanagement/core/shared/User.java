package vn.edu.hust.projectmanagement.core.shared;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowUser")
@Table(name = "tm_user")
public class User {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "full_name")
  public String fullName;

  @Column(name = "email")
  public String email;
}
