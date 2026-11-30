package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.User;
import dz.eventmaster.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Lets the signed-in user edit their own personal information and password. */
@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/profile.jsp";

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("formUser", req.getAttribute("currentUser"));
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User current = (User) req.getAttribute("currentUser");
        try {
            if ("password".equals(req.getParameter("form"))) {
                changePassword(req, resp, current);
            } else {
                updateInfo(req, resp, current);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void updateInfo(HttpServletRequest req, HttpServletResponse resp, User current)
            throws SQLException, ServletException, IOException {
        // Edit a copy so the header keeps showing the saved name if validation fails.
        User edited = new User();
        edited.setId(current.getId());
        edited.setRole(current.getRole());
        edited.setActive(current.isActive());
        UserForm.bind(req, edited);

        Map<String, String> errors = UserForm.validate(edited, userDAO);
        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            req.setAttribute("formUser", edited);
            req.getRequestDispatcher(VIEW).forward(req, resp);
            return;
        }
        userDAO.update(edited);
        UserServlet.flash(req, "success", "Your information was updated.");
        resp.sendRedirect(req.getContextPath() + "/profile");
    }

    private void changePassword(HttpServletRequest req, HttpServletResponse resp, User current)
            throws SQLException, ServletException, IOException {
        String currentPassword = req.getParameter("currentPassword");
        String newPassword = req.getParameter("newPassword");
        String confirm = req.getParameter("confirmPassword");

        Map<String, String> errors = new LinkedHashMap<>();
        if (!PasswordUtil.matches(currentPassword, current.getPassword())) {
            errors.put("currentPassword", "Your current password is incorrect.");
        }
        String passwordError = UserForm.passwordError(newPassword);
        if (passwordError != null) {
            errors.put("newPassword", passwordError);
        } else if (!newPassword.equals(confirm)) {
            errors.put("confirmPassword", "The two passwords do not match.");
        }

        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            req.setAttribute("formUser", current);
            req.getRequestDispatcher(VIEW).forward(req, resp);
            return;
        }
        userDAO.updatePassword(current.getId(), newPassword);
        UserServlet.flash(req, "success", "Your password was changed.");
        resp.sendRedirect(req.getContextPath() + "/profile");
    }
}
