package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;

import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import dz.eventmaster.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/login.jsp";

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = UserForm.param(req, "email").toLowerCase();
        String password = req.getParameter("password");

        User user;
        try {
            user = userDAO.findByEmail(email);
        } catch (SQLException e) {
            throw new ServletException(e);
        }

        String error = null;
        if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
            error = "Incorrect email or password.";
        } else if (!user.isActive()) {
            error = "This account is disabled. Contact an administrator.";
        } else if (user.getRole() == Role.PARTICIPANT) {
            error = "Participant accounts sign in from the mobile app.";
        }

        if (error != null) {
            req.setAttribute("error", error);
            req.setAttribute("email", email);
            req.getRequestDispatcher(VIEW).forward(req, resp);
            return;
        }

        req.changeSessionId(); // prevent session fixation
        req.getSession().setAttribute(AuthFilter.SESSION_USER_ID, user.getId());
        resp.sendRedirect(req.getContextPath() + "/dashboard");
    }
}
