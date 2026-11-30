package dz.eventmaster.web;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dz.eventmaster.dao.ParticipantDAO;
import dz.eventmaster.dao.PaymentDAO;
import dz.eventmaster.dao.ReservationDAO;
import dz.eventmaster.dao.TicketDAO;
import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.Payment;
import dz.eventmaster.model.PaymentStatus;
import dz.eventmaster.model.Reservation;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.Ticket;
import dz.eventmaster.model.TicketStatus;
import dz.eventmaster.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Participant management (Module 8): list, search, and each participant's
 * reservations, tickets and participation history.
 *
 * Administrators see every participant. Organizers see the people who booked
 * their events, and only the bookings for those events.
 *
 *   GET /participants[?q=]       list and search
 *   GET /participants/view?id=   one participant
 */
@WebServlet("/participants/*")
public class ParticipantServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ParticipantDAO participantDAO = new ParticipantDAO();
    private final UserDAO userDAO = new UserDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final TicketDAO ticketDAO = new TicketDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User current = Web.currentUser(req);
        Integer organizerId = current.isAdmin() ? null : current.getId();
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> {
                    String q = Web.param(req, "q");
                    req.setAttribute("q", q);
                    req.setAttribute("participants", participantDAO.findAll(q, organizerId));
                    req.getRequestDispatcher("/WEB-INF/views/participants/list.jsp").forward(req, resp);
                }
                case "/view" -> view(req, resp, organizerId);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void view(HttpServletRequest req, HttpServletResponse resp, Integer organizerId)
            throws SQLException, ServletException, IOException {
        Integer id = Web.intParam(req, "id");
        User participant = id == null ? null : userDAO.findById(id);
        if (participant == null || participant.getRole() != Role.PARTICIPANT) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        ReservationDAO.Filter reservationFilter = new ReservationDAO.Filter();
        reservationFilter.userId = participant.getId();
        reservationFilter.organizerId = organizerId;
        List<Reservation> reservations = reservationDAO.findAll(reservationFilter);

        // An organizer may only open participants who booked one of their events.
        if (organizerId != null && reservations.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        TicketDAO.Filter ticketFilter = new TicketDAO.Filter();
        ticketFilter.userId = participant.getId();
        ticketFilter.organizerId = organizerId;
        List<Ticket> tickets = ticketDAO.findAll(ticketFilter);

        PaymentDAO.Filter paymentFilter = new PaymentDAO.Filter();
        paymentFilter.userId = participant.getId();
        paymentFilter.organizerId = organizerId;
        List<Payment> payments = paymentDAO.findAll(paymentFilter);

        BigDecimal spent = BigDecimal.ZERO;
        for (Payment p : payments) {
            if (p.getStatus() == PaymentStatus.PAID) {
                spent = spent.add(p.getAmount());
            }
        }

        // Participation history: confirmed reservations for events that have already started,
        // with how many of their tickets were actually used at the entrance.
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> history = new ArrayList<>();
        int attended = 0;
        for (Reservation r : reservations) {
            if (!r.isConfirmed() || r.getEventStartAt().isAfter(now)) {
                continue;
            }
            int used = 0;
            for (Ticket t : tickets) {
                if (t.getReservationId() == r.getId() && t.getStatus() == TicketStatus.USED) {
                    used++;
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("eventTitle", r.getEventTitle());
            row.put("eventDate", r.getEventStartLabel());
            row.put("seats", r.getSeats());
            row.put("used", used);
            row.put("attended", used > 0);
            history.add(row);
            if (used > 0) {
                attended++;
            }
        }

        req.setAttribute("participant", participant);
        req.setAttribute("reservations", reservations);
        req.setAttribute("tickets", tickets);
        req.setAttribute("payments", payments);
        req.setAttribute("history", history);
        req.setAttribute("spent", spent);
        req.setAttribute("attended", attended);
        req.getRequestDispatcher("/WEB-INF/views/participants/view.jsp").forward(req, resp);
    }
}
