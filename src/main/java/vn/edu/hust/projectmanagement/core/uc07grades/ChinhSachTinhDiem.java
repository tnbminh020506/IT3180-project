package vn.edu.hust.projectmanagement.core.uc07grades;


public interface ChinhSachTinhDiem {
  boolean hopLe(double weight);

  double tinh(double common, Double peer, double weight);
}
