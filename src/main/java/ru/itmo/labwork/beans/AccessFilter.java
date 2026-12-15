package ru.itmo.labwork.beans;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;

@WebFilter("/*")
public class AccessFilter implements Filter {
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getServletPath();
        if (path.startsWith("/javax.faces.resource/")) {
            chain.doFilter(req, res);
            return;
        }
        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);
        boolean signedIn = session != null && session.getAttribute("account") != null;
        boolean loginPage = "/login.xhtml".equals(path);
        if (!signedIn && !loginPage) {
            response.sendRedirect(request.getContextPath() + "/login.xhtml");
        } else if (signedIn && loginPage) {
            response.sendRedirect(request.getContextPath() + "/index.xhtml");
        } else {
            chain.doFilter(req, res);
        }
    }
}
