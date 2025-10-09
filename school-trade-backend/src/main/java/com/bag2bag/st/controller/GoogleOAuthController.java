package com.bag2bag.st.controller;

import com.bag2bag.st.entity.User;
import com.bag2bag.st.enums.ErrorMsg;
import com.bag2bag.st.service.GoogleOAuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import javax.annotation.PostConstruct;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
public class GoogleOAuthController {

    @Resource
    private GoogleOAuthService googleOAuthService;

    @Value("${google.oauth2.redirect-uri}")
    private String googleRedirectUri;

    @Value("${app.frontend-origin:https://www.bag2bag.me}")
    private String frontendOrigin;

    // 登录成功后默认要去的前端路由（按你的需要改）
    @Value("${app.after-login-path:/home}")
    private String defaultAfterLoginPath;

    @PostConstruct
    public void normalizeFrontendOrigin() {
        this.frontendOrigin = normalizeOrigin(frontendOrigin);
        if (this.frontendOrigin.isEmpty()) {
            this.frontendOrigin = "http://localhost:8081";
        }
    }

    @GetMapping("/oauth2/callback")
    public void handleCallback(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "error_description", required = false) String errorDescription,
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException {

        String target = resolveTarget(state); // 解析 state，得到诸如 /home /profile 之类的路径

        if (error != null) {
            redirectWithError(response, target, errorDescription != null ? errorDescription : error);
            return;
        }
        if (code == null || code.trim().isEmpty()) {
            redirectWithError(response, target, ErrorMsg.PARAM_ERROR.getMsg());
            return;
        }

        try {
            User user = googleOAuthService.authenticate(code, googleRedirectUri);

            Cookie cookie = new Cookie("shUserId", String.valueOf(user.getId()));
            cookie.setPath("/");
            cookie.setHttpOnly(false);
            cookie.setSecure(true); // 线上是 HTTPS，建议加上
            response.addCookie(cookie);

            // ✅ 成功后跳到 SPA 的 hash 路由
            response.sendRedirect(frontendOrigin + toSpaHash(target));
        } catch (GoogleOAuthService.GoogleOAuthException ex) {
            if (ex.getErrorMsg() == ErrorMsg.INVALID_EMAIL_DOMAIN) {
                clearLoginCookie(response);
                response.setStatus(HttpServletResponse.SC_FOUND);
                response.setHeader("Location", "https://www.bag2bag.me");
                return;
            }
            redirectWithError(response, target, ex.getErrorMsg().getMsg());
        } catch (Exception ex) {
            redirectWithError(response, target, ErrorMsg.GOOGLE_AUTH_ERROR.getMsg());
        }
    }

    /** 把 state 解析成站内路径，防止 open redirect */
    private String resolveTarget(String state) {
        if (state == null || state.isEmpty()) return defaultAfterLoginPath;

        String decoded;
        try {
            decoded = java.net.URLDecoder.decode(state, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            decoded = state;
        }

        // 如果传来完整 URL，只允许同源，且取其 path/hash
        if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
            try {
                java.net.URL url = new java.net.URL(decoded);
                java.net.URL origin = new java.net.URL(frontendOrigin);
                if (!url.getProtocol().equals(origin.getProtocol()) ||
                        !url.getHost().equals(origin.getHost())) {
                    return defaultAfterLoginPath;
                }
                decoded = (url.getRef() != null && !url.getRef().isEmpty())
                        ? "/" + url.getRef().replaceFirst("^/+", "")
                        : (url.getPath() != null && !url.getPath().isEmpty() ? url.getPath() : "/");
            } catch (Exception ignore) {
                return defaultAfterLoginPath;
            }
        }

        if (!decoded.startsWith("/")) return defaultAfterLoginPath;
        if ("/".equals(decoded) || "/index".equals(decoded)) return defaultAfterLoginPath;
        return decoded;
    }

    /** 把站内路径转换为 SPA 的 hash 路由，比如 "/home" -> "/#/home" */
    private String toSpaHash(String path) {
        String p = (path == null || path.trim().isEmpty()) ? defaultAfterLoginPath : path.trim();
        if ("/".equals(p) || "/index".equals(p)) p = defaultAfterLoginPath;
        if (!p.startsWith("/")) p = "/" + p;
        return "/#" + p.substring(1);
    }

    private void clearLoginCookie(HttpServletResponse response) {
        Cookie c = new Cookie("shUserId", "");
        c.setPath("/");
        c.setHttpOnly(true);
        c.setSecure(true);
        c.setMaxAge(0);
        response.addCookie(c);
    }

    private void redirectWithError(HttpServletResponse response, String target, String errorMessage) throws IOException {
        String msg = (errorMessage != null ? errorMessage : ErrorMsg.GOOGLE_AUTH_ERROR.getMsg());
        String encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8.name());
        String hash = toSpaHash(target);
        String sep = hash.contains("?") ? "&" : "?";
        response.sendRedirect(frontendOrigin + hash + sep + "error=" + encoded);
    }

    private String normalizeOrigin(String origin) {
        if (origin == null) return "";
        String s = origin.trim();
        while (s.endsWith("/") && s.length() > 1) s = s.substring(0, s.length() - 1);
        return s;
    }
}
