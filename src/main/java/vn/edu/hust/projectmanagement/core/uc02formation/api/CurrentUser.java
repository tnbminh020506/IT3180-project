package vn.edu.hust.projectmanagement.core.uc02formation.api;

import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class CurrentUser {

    private CurrentUser() {
    }

    static String id(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập");
        }
        return principal.getName();
    }
}
