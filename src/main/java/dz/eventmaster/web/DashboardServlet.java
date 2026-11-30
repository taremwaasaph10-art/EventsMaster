package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import dz.eventmaster.dao.ReservationDAO;
import dz.eventmaster.dao.StatsDAO;
import dz.eventmaster.model.ReservationStatus;
import dz.eventmaster.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Dashboard (Module 9): headline totals, monthly activity and the most popular events.
 * Administrators see everything; organizers see figures for their own events.
 */
@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final StatsDAO statsDAO = new StatsDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User current = Web.currentUser(req);
        Integer organizerId = current.isAdmin() ? null : current.getId();
        try {
            req.setAttribute("totals", statsDAO.totals(organizerId));
            req.setAttribute("pendingCount", reservationDAO.countByStatus(organizerId).get(ReservationStatus.PENDING));
            req.setAttribute("popular", statsDAO.mostPopular(organizerId, 5));

            List<Map<String, Object>> monthly = statsDAO.monthly(organizerId, 12);
            long reservationsMax = Charts.scale(monthly, "reservations");
            long revenueMax = Charts.scale(monthly, "revenue");
            req.setAttribute("monthly", monthly);
            req.setAttribute("reservationsMax", reservationsMax);
            req.setAttribute("reservationsHalf", reservationsMax / 2);
            req.setAttribute("revenueMax", revenueMax);
            req.setAttribute("revenueHalf", revenueMax / 2);
        } catch (SQLException e) {
            throw new ServletException(e);
        }
        req.getRequestDispatcher("/WEB-INF/views/dashboard.jsp").forward(req, resp);
    }
}
