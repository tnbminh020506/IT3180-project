package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.edu.hust.projectmanagement.core.uc01profile.ICompetencyCalculator;

@Entity(name = "RowCourse")
@Table(name = "tm_course")
public class Course {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "name")
  public String name;

  @Column(name = "manager_id")
  public String managerId;

  @Column(name = "instructor_id")
  public String instructorId;

  @com.fasterxml.jackson.annotation.JsonRawValue
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "assessment_criteria")
  public String assessmentCriteria;

  @Column(name = "calculator_type")
  public String calculatorType;

  public String getAssessmentCriteria() {
    return assessmentCriteria;
  }

  protected Course() {}

  @Transient private ICompetencyCalculator calculator;

  public Course(ICompetencyCalculator strategy) {
    calculator = need(strategy);
    calculatorType = calculator.type();
  }

  public void configure(List<ICompetencyCalculator> options) {
    calculator =
        found(
            options.stream().filter(o -> o.type().equals(calculatorType)).findFirst().orElse(null));
  }

  @com.fasterxml.jackson.annotation.JsonIgnore
  public ICompetencyCalculator getCalculator() {
    return need(calculator);
  }

  public tools.jackson.databind.JsonNode criteriaNode() {
    return JSON.readTree(assessmentCriteria);
  }
}
