package com.lxj.brandcollateral.auth;

import com.lxj.brandcollateral.auth.dto.LoginRequest;
import com.lxj.brandcollateral.auth.dto.LoginResponse;
import com.lxj.brandcollateral.auth.dto.UserInfo;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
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
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    @GetMapping("/me")
    public R<UserInfo> me(@AuthenticationPrincipal LoginUser loginUser) {
        return R.ok(authService.toUserInfo(loginUser));
    }
}
