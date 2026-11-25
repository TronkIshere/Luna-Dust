package lunadust.server.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Every request that reaches an /admin endpoint is audited before it runs, so a new admin endpoint cannot be unaudited
 * and a failed admin action still leaves a record. If the audit write fails, the action does not run.
 */
@Configuration
class AdminAudit implements WebMvcConfigurer, HandlerInterceptor {

    private final AuditLog audit;

    AdminAudit(AuditLog audit) {
        this.audit = audit;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/admin/**");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String subject = SecurityContextHolder.getContext().getAuthentication().getName();  // JWT subject = account ID
        audit.record(Long.parseLong(subject), "admin.request", request.getMethod() + " " + request.getRequestURI());
        return true;
    }
}
