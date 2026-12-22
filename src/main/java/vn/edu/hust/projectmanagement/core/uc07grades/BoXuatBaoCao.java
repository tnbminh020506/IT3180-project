package vn.edu.hust.projectmanagement.core;

import java.io.IOException;

public interface BoXuatBaoCao {
  String format();

  String contentType();

  byte[] tao(XemKetQua.Details data) throws IOException;
}
