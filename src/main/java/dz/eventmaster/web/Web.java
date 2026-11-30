package dz.eventmaster.web;

import java.io.IOException;

import dz.eventmaster.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Small helpers shared by the servlets. */
final class Web {

    private Web() {
    }

    /** Trimmed request parameter, never null. */
    static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    /** Whole-number parameter, or null when it is missing or not a number. */
    static Integer intParam(HttpServletRequest req, String name) {
        try {
            return Integer.valueOf(param(req, name));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static User currentUser(HttpServletRequest req) {
        return (User) req.getAttribute("currentUser");
    }

    /** Sends "403 Access denied" and returns false unless the signed-in user is an administrator. */
    static boolean requireAdmin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (currentUser(req).isAdmin()) {
            return true;
        }
        resp.sendError(HttpServletResponse.SC_FORBIDDEN, "This action is reserved for administrators.");
        return false;
    }

    /** Message shown once at the top of the next page. type is "success" or "error". */
    static void flash(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute("flashType", type);
        req.getSession().setAttribute("flashMessage", message);
    }
}
