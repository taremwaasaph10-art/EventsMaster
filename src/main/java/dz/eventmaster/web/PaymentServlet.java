package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;

import dz.eventmaster.dao.PaymentDAO;
import dz.eventmaster.dao.ReservationDAO;
import dz.eventmaster.model.PaymentMethod;
import dz.eventmaster.model.PaymentStatus;
import dz.eventmaster.model.Reservation;
import dz.eventmaster.model.User;
import dz.eventmaster.service.BookingException;
import dz.eventmaster.service.ReservationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Payment management (Module 6). Payments are simulated: no bank is contacted.
 * Administrators see every payment; organizers only those for their own events.
 *
 *   GET /payments[?q=&status=&method=]   payment history
 *   GET /payments/new?reservation=       form to record a reservation's payment
 *   POST /payments/save                  records it
 */
@WebServlet("/payments/*")
public class PaymentServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final ReservationService reservationService = new ReservationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> list(req, resp);
                case "/new" -> {
                    Reservation reservation = loadReservation(req, resp);
                    if (reservation != null) {
                        showForm(req, resp, reservation);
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
        if (!"/save".equals(req.getPathInfo())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            Reservation reservation = loadReservation(req, resp);
            if (reservation == null) {
                return;
            }
            try {
                reservationService.recordPayment(reservation.getId(), PaymentMethod.parse(req.getParameter("method")));
                Reservation after = reservationDAO.findById(reservation.getId());
                Web.flash(req, "success", "Payment recorded for " + reservation.getReference() + "."
                    + (after.getTicketCount() > 0
                        ? " " + after.getTicketCount() + " ticket" + (after.getTicketCount() == 1 ? " was" : "s were") + " issued."
                        : " Tickets will be issued when the reservation is confirmed."));
                resp.sendRedirect(req.getContextPath() + "/reservations");
            } catch (BookingException e) {
                req.setAttribute("error", e.getMessage());
                showForm(req, resp, reservation);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        Integer organizerId = current.isAdmin() ? null : current.getId();

        PaymentDAO.Filter filter = new PaymentDAO.Filter();
        filter.search = Web.param(req, "q");
        filter.status = PaymentStatus.parse(req.getParameter("status"));
        filter.method = PaymentMethod.parse(req.getParameter("method"));
        filter.organizerId = organizerId;

        req.setAttribute("filter", filter);
        req.setAttribute("payments", paymentDAO.findAll(filter));
        req.setAttribute("totalPaid", paymentDAO.total(PaymentStatus.PAID, organizerId));
        req.setAttribute("totalPending", paymentDAO.total(PaymentStatus.PENDING, organizerId));
        req.setAttribute("totalRefunded", paymentDAO.total(PaymentStatus.REFUNDED, organizerId));
        req.setAttribute("statuses", PaymentStatus.values());
        req.setAttribute("methods", PaymentMethod.values());
        req.getRequestDispatcher("/WEB-INF/views/payments/list.jsp").forward(req, resp);
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, Reservation reservation)
            throws ServletException, IOException {
        req.setAttribute("reservation", reservation);
        req.setAttribute("methods", PaymentMethod.values());
        req.getRequestDispatcher("/WEB-INF/views/payments/form.jsp").forward(req, resp);
    }

    /** Loads the reservation named by "reservation" if the signed-in user may manage it, else sends 404. */
    private Reservation loadReservation(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, IOException {
        User current = Web.currentUser(req);
        Integer id = Web.intParam(req, "reservation");
        Reservation reservation = id == null ? null : reservationDAO.findById(id);
        if (reservation == null || (!current.isAdmin() && reservation.getEventOrganizerId() != current.getId())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        return reservation;
    }
}
