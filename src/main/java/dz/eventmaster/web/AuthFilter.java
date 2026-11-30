package dz.eventmaster.web;

import java.io.IOException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.HexFormat;

import dz.eventmaster.dao.NotificationDAO;
import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Protects every page of the web application.
 *
 * - /login, /health, /assets/* and /uploads/* (event images) are public.
 * - /api/* is the mobile API; it is not handled here (see ApiServlet).
 * - Everything else needs a signed-in administrator or organizer.
 * - /admin/* is reserved for administrators.
 * - Every POST must carry the session's CSRF token in the "_csrf" field.
 *
 * The signed-in user is reloaded on each request and exposed to servlets and
 * JSPs as the request attribute "currentUser", so disabling an account takes
 * effect immediately.
 */
@WebFilter("/*")
public class AuthFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    public static final String SESSION_USER_ID = "userId";
    public static final String SESSION_CSRF = "csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserDAO userDAO = new UserDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {

        // Read form fields as UTF-8 (names with accents, Arabic text, ...)
        req.setCharacterEncoding("UTF-8");

        String path = req.getRequestURI().substring(req.getContextPath().length());
        int semicolon = path.indexOf(';');
        if (semicolon >= 0) {
            path = path.substring(0, semicolon);
        }

        // The mobile API (/api/*) does its own token-based authentication.
        if (path.startsWith("/assets/") || path.startsWith("/uploads/") || path.startsWith("/api/")
                || path.equals("/health")) {
            chain.doFilter(req, resp);
            return;
        }
        resp.setCharacterEncoding("UTF-8");

        HttpSession session = req.getSession(true);
        String csrf = (String) session.getAttribute(SESSION_CSRF);
        if (csrf == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            csrf = HexFormat.of().formatHex(bytes);
            session.setAttribute(SESSION_CSRF, csrf);
        }
        String sentCsrf = null;
        if ("POST".equals(req.getMethod())) {
            try {
                sentCsrf = req.getParameter("_csrf");
            } catch (IllegalStateException e) {
                // Thrown when an uploaded file is larger than the servlet allows.
                resp.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "The uploaded file is too large.");
                return;
            }
        }
        if ("POST".equals(req.getMethod()) && !csrf.equals(sentCsrf)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Your session expired. Reload the page and try again.");
            return;
        }

        String login = req.getContextPath() + "/login";
        String dashboard = req.getContextPath() + "/dashboard";

        User user = null;
        Integer userId = (Integer) session.getAttribute(SESSION_USER_ID);
        if (userId != null) {
            try {
                user = userDAO.findById(userId);
            } catch (SQLException e) {
                throw new ServletException(e);
            }
            if (user == null || !user.isActive() || user.getRole() == Role.PARTICIPANT) {
                session.invalidate();
                resp.sendRedirect(login);
                return;
            }
        }

        if (path.equals("/login")) {
            if (user != null) {
                resp.sendRedirect(dashboard);
            } else {
                chain.doFilter(req, resp);
            }
            return;
        }
        if (user == null) {
            resp.sendRedirect(login);
            return;
        }
        if (path.equals("/") || path.equals("/index.jsp")) {
            resp.sendRedirect(dashboard);
            return;
        }
        if (path.startsWith("/admin/") && !user.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "This page is reserved for administrators.");
            return;
        }

        req.setAttribute("currentUser", user);
        try {
            req.setAttribute("unreadNotifications", notificationDAO.countUnread(user.getId()));
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        // Signed-in pages must not be shown from the browser cache after logout.
        resp.setHeader("Cache-Control", "no-store");
        chain.doFilter(req, resp);
    }
}
