package com.jobinsight.module.auth;

import com.jobinsight.common.api.R;
import com.jobinsight.module.auth.dto.LoginReq;
import com.jobinsight.module.auth.dto.RefreshReq;
import com.jobinsight.module.auth.dto.TokenResp;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<TokenResp> login(@Valid @RequestBody LoginReq req, HttpServletRequest request) {
        return R.ok(authService.login(req, clientIp(request)));
    }

    @PostMapping("/refresh")
    public R<TokenResp> refresh(@Valid @RequestBody RefreshReq req) {
        return R.ok(authService.refresh(req.refreshToken()));
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
