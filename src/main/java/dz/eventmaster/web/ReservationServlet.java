package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dz.eventmaster.dao.EventDAO;
import dz.eventmaster.dao.ReservationDAO;
import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.Event;
import dz.eventmaster.model.EventStatus;
import dz.eventmaster.model.Reservation;
import dz.eventmaster.model.ReservationStatus;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import dz.eventmaster.service.BookingException;
import dz.eventmaster.service.ReservationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Reservation management (Module 4).
 * Administrators see every reservation; organizers only those for their own events.
 *
 *   GET /reservations[?q=&event=&status=], GET /reservations/new[?event=], GET /reservations/edit?id=
 *   POST /reservations/save, /confirm, /decline, /cancel
 */
@WebServlet("/reservations/*")
public class ReservationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final ReservationService reservationService = new ReservationService();
    private final EventDAO eventDAO = new EventDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> list(req, resp);
                case "/new" -> showNewForm(req, resp, Web.intParam(req, "event"), null, 1);
                case "/edit" -> {
                    Reservation reservation = loadOwned(req, resp);
                    if (reservation != null) {
                        showEditForm(req, resp, reservation, reservation.getSeats());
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
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/save" -> save(req, resp);
                case "/confirm", "/decline", "/cancel" -> changeStatus(req, resp, action);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        Integer organizerId = current.isAdmin() ? null : current.getId();

        ReservationDAO.Filter filter = new ReservationDAO.Filter();
        filter.search = Web.param(req, "q");
        filter.eventId = Web.intParam(req, "event");
        filter.status = ReservationStatus.parse(req.getParameter("status"));
        filter.organizerId = organizerId;

        EventDAO.Filter eventFilter = new EventDAO.Filter();
        eventFilter.organizerId = organizerId;
        List<Event> events = eventDAO.findAll(eventFilter);

        // Seat summary for the event chosen in the filter (never another organizer's event).
        if (filter.eventId != null) {
            for (Event e : events) {
                if (e.getId() == filter.eventId) {
                    req.setAttribute("selectedEvent", e);
                }
            }
        }

        req.setAttribute("filter", filter);
        req.setAttribute("reservations", reservationDAO.findAll(filter));
        // Keyed by status name so the page can read counts.PENDING, counts.CONFIRMED, ...
        Map<String, Integer> counts = new LinkedHashMap<>();
        reservationDAO.countByStatus(organizerId).forEach((status, n) -> counts.put(status.name(), n));
        req.setAttribute("counts", counts);
        req.setAttribute("events", events);
        req.setAttribute("statuses", ReservationStatus.values());
        req.getRequestDispatcher("/WEB-INF/views/reservations/list.jsp").forward(req, resp);
    }

    /** Form to book seats for a participant (for bookings taken by phone or at the desk). */
    private void showNewForm(HttpServletRequest req, HttpServletResponse resp,
                             Integer eventId, Integer participantId, int seats)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        EventDAO.Filter eventFilter = new EventDAO.Filter();
        eventFilter.status = EventStatus.PUBLISHED;
        eventFilter.organizerId = current.isAdmin() ? null : current.getId();
        LocalDateTime now = LocalDateTime.now();
        List<Event> bookable = eventDAO.findAll(eventFilter).stream()
            .filter(e -> e.getEndAt().isAfter(now))
            .sorted((a, b) -> a.getStartAt().compareTo(b.getStartAt()))
            .toList();
        List<User> participants = userDAO.findAll(Role.PARTICIPANT, null).stream()
            .filter(User::isActive)
            .sorted((a, b) -> a.getFullName().compareToIgnoreCase(b.getFullName()))
            .toList();

        req.setAttribute("events", bookable);
        req.setAttribute("participants", participants);
        req.setAttribute("eventId", eventId);
        req.setAttribute("participantId", participantId);
        req.setAttribute("seats", seats);
        req.getRequestDispatcher("/WEB-INF/views/reservations/form.jsp").forward(req, resp);
    }

    private void showEditForm(HttpServletRequest req, HttpServletResponse resp, Reservation reservation, int seats)
            throws SQLException, ServletException, IOException {
        Event event = eventDAO.findById(reservation.getEventId());
        req.setAttribute("reservation", reservation);
        req.setAttribute("event", event);
        // Seats this reservation may use: what is free plus what it already holds.
        int own = reservation.getStatus().holdsSeats() ? reservation.getSeats() : 0;
        req.setAttribute("maxSeats", event.getAvailableSeats() + own);
        req.setAttribute("seats", seats);
        req.getRequestDispatcher("/WEB-INF/views/reservations/form.jsp").forward(req, resp);
    }

    private void save(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        Integer seats = Web.intParam(req, "seats");

        if (Web.param(req, "id").isEmpty()) {
            // ----- New reservation -----
            Integer eventId = Web.intParam(req, "eventId");
            Integer participantId = Web.intParam(req, "participantId");
            String error = null;
            Event event = eventId == null ? null : eventDAO.findById(eventId);
            if (event == null || (!current.isAdmin() && event.getOrganizerId() != current.getId())) {
                error = "Choose an event.";
            } else if (participantId == null) {
                error = "Choose a participant.";
            } else if (seats == null || seats < 1) {
                error = "Enter the number of seats (at least 1).";
            } else {
                try {
                    int id = reservationService.book(participantId, eventId, seats);
                    Web.flash(req, "success", "Reservation " + String.format("R-%06d", id)
                        + " was created and is waiting for confirmation.");
                    resp.sendRedirect(req.getContextPath() + "/reservations");
                    return;
                } catch (BookingException e) {
                    error = e.getMessage();
                }
            }
            req.setAttribute("error", error);
            showNewForm(req, resp, eventId, participantId, seats == null ? 1 : seats);
            return;
        }

        // ----- Change the seats of an existing reservation -----
        Reservation reservation = loadOwned(req, resp);
        if (reservation == null) {
            return;
        }
        String error;
        if (seats == null || seats < 1) {
            error = "Enter the number of seats (at least 1).";
        } else {
            try {
                reservationService.changeSeats(reservation.getId(), seats);
                Web.flash(req, "success", "Reservation " + reservation.getReference() + " was updated.");
                resp.sendRedirect(req.getContextPath() + "/reservations");
                return;
            } catch (BookingException e) {
                error = e.getMessage();
            }
        }
        req.setAttribute("error", error);
        showEditForm(req, resp, reservation, seats == null ? reservation.getSeats() : seats);
    }

    private void changeStatus(HttpServletRequest req, HttpServletResponse resp, String action)
            throws SQLException, IOException {
        Reservation reservation = loadOwned(req, resp);
        if (reservation == null) {
            return;
        }
        try {
            switch (action) {
                case "/confirm" -> {
                    reservationService.confirm(reservation.getId());
                    Web.flash(req, "success", "Reservation " + reservation.getReference() + " was confirmed.");
                }
                case "/decline" -> {
                    reservationService.decline(reservation.getId());
                    Web.flash(req, "success", "Reservation " + reservation.getReference() + " was declined.");
                }
                default -> {
                    reservationService.cancel(reservation.getId());
                    Web.flash(req, "success", "Reservation " + reservation.getReference() + " was cancelled.");
                }
            }
        } catch (BookingException e) {
            Web.flash(req, "error", e.getMessage());
        }
        // Return to the list the user came from, keeping its filters.
        String back = Web.param(req, "back");
        resp.sendRedirect(req.getContextPath() + "/reservations"
            + (back.startsWith("?") && !back.contains("\n") && !back.contains("\r") ? back : ""));
    }

    /**
     * Loads the reservation named by "id" if the signed-in user may manage it.
     * Otherwise sends 404 and returns null.
     */
    private Reservation loadOwned(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        User current = Web.currentUser(req);
        Integer id = Web.intParam(req, "id");
        Reservation reservation = id == null ? null : reservationDAO.findById(id);
        if (reservation == null || (!current.isAdmin() && reservation.getEventOrganizerId() != current.getId())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        return reservation;
    }
}
