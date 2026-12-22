package vn.edu.hust.projectmanagement.core;


public interface ChinhSachTinhDiem {
  boolean hopLe(double weight);

  double tinh(double common, Double peer, double weight);
}
