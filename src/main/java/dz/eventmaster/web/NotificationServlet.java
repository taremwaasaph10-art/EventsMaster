package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dz.eventmaster.dao.EventDAO;
import dz.eventmaster.dao.NotificationDAO;
import dz.eventmaster.model.Event;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Notification management.
 *
 *   GET  /notifications            my notifications
 *   GET  /notifications?view=all   everything sent recently (administrators)
 *   GET  /notifications/new        form to send a notification
 *   POST /notifications/send       sends it to the chosen audience
 *   POST /notifications/read, /read-all, /delete
 *
 * Administrators can write to all participants, all organizers, everyone, or the
 * participants of any event. Organizers can write to the participants of their own events.
 */
@WebServlet("/notifications/*")
public class NotificationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final EventDAO eventDAO = new EventDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User current = Web.currentUser(req);
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> {
                    boolean all = current.isAdmin() && "all".equals(req.getParameter("view"));
                    req.setAttribute("showAll", all);
                    req.setAttribute("notifications",
                        all ? notificationDAO.findRecent(200) : notificationDAO.findForUser(current.getId()));
                    req.getRequestDispatcher("/WEB-INF/views/notifications/list.jsp").forward(req, resp);
                }
                case "/new" -> showForm(req, resp, current);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User current = Web.currentUser(req);
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/send" -> send(req, resp, current);
                case "/read" -> {
                    Integer id = Web.intParam(req, "id");
                    if (id != null) {
                        notificationDAO.markRead(id, current.getId());
                    }
                    resp.sendRedirect(req.getContextPath() + "/notifications");
                }
                case "/read-all" -> {
                    notificationDAO.markAllRead(current.getId());
                    Web.flash(req, "success", "All notifications were marked as read.");
                    resp.sendRedirect(req.getContextPath() + "/notifications");
                }
                case "/delete" -> {
                    Integer id = Web.intParam(req, "id");
                    boolean fromAll = current.isAdmin() && "all".equals(req.getParameter("view"));
                    if (id != null) {
                        if (fromAll) {
                            notificationDAO.deleteAny(id);
                        } else {
                            notificationDAO.delete(id, current.getId());
                        }
                        Web.flash(req, "success", "The notification was deleted.");
                    }
                    resp.sendRedirect(req.getContextPath() + "/notifications" + (fromAll ? "?view=all" : ""));
                }
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, User current)
            throws SQLException, ServletException, IOException {
        req.setAttribute("events", ownEvents(current));
        req.getRequestDispatcher("/WEB-INF/views/notifications/form.jsp").forward(req, resp);
    }

    private void send(HttpServletRequest req, HttpServletResponse resp, User current)
            throws SQLException, ServletException, IOException {
        String audience = Web.param(req, "audience");
        String title = Web.param(req, "title");
        String message = Web.param(req, "message");

        Map<String, String> errors = new LinkedHashMap<>();
        if (title.isEmpty()) {
            errors.put("title", "Title is required.");
        } else if (title.length() > 120) {
            errors.put("title", "Title must be 120 characters or fewer.");
        }
        if (message.isEmpty()) {
            errors.put("message", "Message is required.");
        } else if (message.length() > 500) {
            errors.put("message", "Message must be 500 characters or fewer.");
        }

        List<Integer> recipients = null;
        String audienceLabel = null;
        if (current.isAdmin() && audience.equals("participants")) {
            recipients = notificationDAO.activeUserIds(Role.PARTICIPANT);
            audienceLabel = "all participants";
        } else if (current.isAdmin() && audience.equals("organizers")) {
            recipients = notificationDAO.activeUserIds(Role.ORGANIZER);
            audienceLabel = "all organizers";
        } else if (current.isAdmin() && audience.equals("everyone")) {
            recipients = notificationDAO.activeUserIds(null);
            audienceLabel = "everyone";
        } else if (audience.startsWith("event:")) {
            try {
                int eventId = Integer.parseInt(audience.substring("event:".length()));
                for (Event e : ownEvents(current)) {
                    if (e.getId() == eventId) {
                        recipients = notificationDAO.eventParticipantIds(eventId);
                        audienceLabel = "the participants of “" + e.getTitle() + "”";
                    }
                }
            } catch (NumberFormatException e) {
                // falls through to "Choose who should receive it."
            }
        }
        if (recipients == null) {
            errors.put("audience", "Choose who should receive it.");
        } else if (recipients.isEmpty()) {
            errors.put("audience", "Nobody would receive this: there are no people in that group yet.");
        }

        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            req.setAttribute("audience", audience);
            req.setAttribute("title", title);
            req.setAttribute("message", message);
            showForm(req, resp, current);
            return;
        }

        int sent = notificationDAO.send(recipients, title, message);
        Web.flash(req, "success", "Notification sent to " + audienceLabel + " ("
            + sent + (sent == 1 ? " person" : " people") + ").");
        resp.sendRedirect(req.getContextPath() + "/notifications" + (current.isAdmin() ? "?view=all" : ""));
    }

    /** Events the user may write to: all of them for administrators, their own for organizers. */
    private List<Event> ownEvents(User current) throws SQLException {
        EventDAO.Filter filter = new EventDAO.Filter();
        filter.organizerId = current.isAdmin() ? null : current.getId();
        return eventDAO.findAll(filter);
    }
}
