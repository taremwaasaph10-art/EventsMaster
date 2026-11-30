package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Map;

import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import dz.eventmaster.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Account management for administrators. One servlet serves three screens:
 *
 *   /admin/users         every account, with a role filter and role selector
 *   /admin/organizers    organizer accounts only
 *   /admin/participants  participant accounts only
 *
 * Under each: (list) GET /, GET /new, GET /edit?id=, POST /save, POST /toggle, POST /delete
 */
@WebServlet({"/admin/users/*", "/admin/organizers/*", "/admin/participants/*"})
public class UserServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UserDAO userDAO = new UserDAO();

    /** Describes which of the three screens the request is for. */
    private record Section(String path, String title, String singular, Role fixedRole) {
        static Section of(HttpServletRequest req) {
            return switch (req.getServletPath()) {
                case "/admin/organizers" -> new Section("/admin/organizers", "Organizers", "organizer", Role.ORGANIZER);
                case "/admin/participants" -> new Section("/admin/participants", "Participants", "participant", Role.PARTICIPANT);
                default -> new Section("/admin/users", "Users", "user", null);
            };
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Section section = Section.of(req);
        req.setAttribute("section", section.path());
        req.setAttribute("sectionTitle", section.title());
        req.setAttribute("singular", section.singular());
        req.setAttribute("fixedRole", section.fixedRole());

        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> list(req, resp, section);
                case "/new" -> {
                    User blank = new User();
                    blank.setRole(section.fixedRole() != null ? section.fixedRole() : Role.ORGANIZER);
                    showForm(req, resp, blank);
                }
                case "/edit" -> {
                    User user = load(req, section);
                    if (user == null) {
                        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    } else {
                        showForm(req, resp, user);
                    }
                }
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Section section = Section.of(req);
        req.setAttribute("section", section.path());
        req.setAttribute("sectionTitle", section.title());
        req.setAttribute("singular", section.singular());
        req.setAttribute("fixedRole", section.fixedRole());

        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/save" -> save(req, resp, section);
                case "/toggle" -> toggle(req, resp, section);
                case "/delete" -> delete(req, resp, section);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp, Section section)
            throws SQLException, ServletException, IOException {
        String q = UserForm.param(req, "q");
        Role role = section.fixedRole() != null ? section.fixedRole() : Role.parse(req.getParameter("role"));
        req.setAttribute("q", q);
        req.setAttribute("roleFilter", role);
        req.setAttribute("roles", Role.values());
        req.setAttribute("users", userDAO.findAll(role, q));
        req.getRequestDispatcher("/WEB-INF/views/users/list.jsp").forward(req, resp);
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, User user)
            throws ServletException, IOException {
        req.setAttribute("formUser", user);
        req.setAttribute("roles", Role.values());
        req.getRequestDispatcher("/WEB-INF/views/users/form.jsp").forward(req, resp);
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, Section section)
            throws SQLException, ServletException, IOException {
        User current = (User) req.getAttribute("currentUser");
        boolean creating = UserForm.param(req, "id").isEmpty();

        User user;
        if (creating) {
            user = new User();
        } else {
            user = load(req, section);
            if (user == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }
        boolean self = !creating && user.getId() == current.getId();

        UserForm.bind(req, user);
        Map<String, String> errors = UserForm.validate(user, userDAO);

        // Administrators cannot change their own role or disable themselves here.
        if (!self) {
            if (section.fixedRole() != null) {
                user.setRole(section.fixedRole());
            } else {
                Role role = Role.parse(req.getParameter("role"));
                if (role == null) {
                    errors.put("role", "Choose a role.");
                } else {
                    user.setRole(role);
                }
            }
            user.setActive(!"DISABLED".equals(req.getParameter("status")));
        }

        String password = req.getParameter("password");
        boolean passwordGiven = password != null && !password.isEmpty();
        if (creating || passwordGiven) {
            String passwordError = UserForm.passwordError(password);
            if (passwordError != null) {
                errors.put("password", passwordError);
            }
        }

        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            showForm(req, resp, user);
            return;
        }

        if (creating) {
            user.setPassword(password);
            userDAO.create(user);
            flash(req, "success", user.getFullName() + " was added.");
        } else {
            userDAO.update(user);
            if (passwordGiven) {
                userDAO.updatePassword(user.getId(), password);
            }
            flash(req, "success", user.getFullName() + " was updated.");
        }
        resp.sendRedirect(req.getContextPath() + section.path());
    }

    private void toggle(HttpServletRequest req, HttpServletResponse resp, Section section)
            throws SQLException, IOException {
        User current = (User) req.getAttribute("currentUser");
        User user = load(req, section);
        if (user == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (user.getId() == current.getId()) {
            flash(req, "error", "You cannot disable your own account.");
        } else {
            userDAO.setActive(user.getId(), !user.isActive());
            flash(req, "success", user.getFullName() + (user.isActive() ? " was disabled." : " was enabled."));
        }
        resp.sendRedirect(req.getContextPath() + section.path());
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp, Section section)
            throws SQLException, IOException {
        User current = (User) req.getAttribute("currentUser");
        User user = load(req, section);
        if (user == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (user.getId() == current.getId()) {
            flash(req, "error", "You cannot delete your own account.");
        } else {
            try {
                userDAO.delete(user.getId());
                flash(req, "success", user.getFullName() + " was deleted.");
            } catch (SQLIntegrityConstraintViolationException e) {
                flash(req, "error", user.getFullName()
                    + " has events or reservations and cannot be deleted. Disable the account instead.");
            }
        }
        resp.sendRedirect(req.getContextPath() + section.path());
    }

    /** Loads the user named by the "id" parameter, or null if missing or outside this section. */
    private User load(HttpServletRequest req, Section section) throws SQLException {
        int id;
        try {
            id = Integer.parseInt(UserForm.param(req, "id"));
        } catch (NumberFormatException e) {
            return null;
        }
        User user = userDAO.findById(id);
        if (user != null && section.fixedRole() != null && user.getRole() != section.fixedRole()) {
            return null;
        }
        return user;
    }

    static void flash(HttpServletRequest req, String type, String message) {
        req.getSession().setAttribute("flashType", type);
        req.getSession().setAttribute("flashMessage", message);
    }
}
