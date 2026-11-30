package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;

import dz.eventmaster.dao.EventDAO;
import dz.eventmaster.dao.TicketDAO;
import dz.eventmaster.model.Ticket;
import dz.eventmaster.model.TicketStatus;
import dz.eventmaster.model.User;
import dz.eventmaster.service.BookingException;
import dz.eventmaster.service.TicketService;
import dz.eventmaster.util.QrCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Ticket management (Module 5).
 * Administrators see every ticket; organizers only those for their own events.
 *
 *   GET /tickets[?q=&event=&reservation=&status=]   list
 *   GET /tickets/view?id=                           the electronic ticket (printable)
 *   GET /tickets/qr?id=                             its QR code (SVG image)
 *   GET /tickets/check[?code=]                      check a ticket's validity
 *   POST /tickets/use                               mark a valid ticket as used
 */
@WebServlet("/tickets/*")
public class TicketServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final TicketDAO ticketDAO = new TicketDAO();
    private final TicketService ticketService = new TicketService();
    private final EventDAO eventDAO = new EventDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> list(req, resp);
                case "/view" -> {
                    Ticket ticket = loadOwned(req, resp);
                    if (ticket != null) {
                        req.setAttribute("ticket", ticket);
                        req.getRequestDispatcher("/WEB-INF/views/tickets/view.jsp").forward(req, resp);
                    }
                }
                case "/qr" -> {
                    Ticket ticket = loadOwned(req, resp);
                    if (ticket != null) {
                        resp.setContentType("image/svg+xml");
                        resp.setHeader("Cache-Control", "private, max-age=86400");
                        resp.getWriter().write(QrCode.svg(ticket.getCode()));
                    }
                }
                case "/check" -> check(req, resp);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!"/use".equals(req.getPathInfo())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            Ticket ticket = loadOwned(req, resp);
            if (ticket == null) {
                return;
            }
            try {
                ticketService.use(ticket.getId());
                Web.flash(req, "success", "Ticket " + ticket.getCode() + " was marked as used. "
                    + ticket.getParticipantName() + " can enter.");
            } catch (BookingException e) {
                Web.flash(req, "error", e.getMessage());
            }
            resp.sendRedirect(req.getContextPath() + "/tickets/check?code=" + ticket.getCode());
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        Integer organizerId = current.isAdmin() ? null : current.getId();

        TicketDAO.Filter filter = new TicketDAO.Filter();
        filter.search = Web.param(req, "q");
        filter.eventId = Web.intParam(req, "event");
        filter.reservationId = Web.intParam(req, "reservation");
        filter.status = TicketStatus.parse(req.getParameter("status"));
        filter.organizerId = organizerId;

        EventDAO.Filter eventFilter = new EventDAO.Filter();
        eventFilter.organizerId = organizerId;

        req.setAttribute("filter", filter);
        req.setAttribute("tickets", ticketDAO.findAll(filter));
        req.setAttribute("events", eventDAO.findAll(eventFilter));
        req.setAttribute("statuses", TicketStatus.values());
        req.getRequestDispatcher("/WEB-INF/views/tickets/list.jsp").forward(req, resp);
    }

    /** Looks a ticket up by the code typed or scanned at the entrance. */
    private void check(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        String code = Web.param(req, "code");
        req.setAttribute("code", code);
        if (!code.isEmpty()) {
            Ticket ticket = ticketDAO.findByCode(code);
            // An organizer must not learn anything about another organizer's tickets.
            if (ticket != null && !current.isAdmin() && ticket.getEventOrganizerId() != current.getId()) {
                ticket = null;
            }
            req.setAttribute("checked", true);
            req.setAttribute("ticket", ticket);
        }
        req.getRequestDispatcher("/WEB-INF/views/tickets/check.jsp").forward(req, resp);
    }

    /** Loads the ticket named by "id" if the signed-in user may manage it, else sends 404. */
    private Ticket loadOwned(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        User current = Web.currentUser(req);
        Integer id = Web.intParam(req, "id");
        Ticket ticket = id == null ? null : ticketDAO.findById(id);
        if (ticket == null || (!current.isAdmin() && ticket.getEventOrganizerId() != current.getId())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        return ticket;
    }
}
