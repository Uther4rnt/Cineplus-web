package br.cineplus.cineplus.web.config;

import br.cineplus.cineplus.web.controller.LoginController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession sessao = request.getSession(false);
        boolean logado = sessao != null
                && Boolean.TRUE.equals(sessao.getAttribute(LoginController.ADMIN_LOGADO));
        if (!logado) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"mensagem\":\"Faça login como administrador.\"}");
            return false;
        }
        return true;
    }
}