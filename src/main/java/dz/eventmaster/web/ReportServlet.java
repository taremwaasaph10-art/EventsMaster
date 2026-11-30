package dz.eventmaster.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import dz.eventmaster.dao.StatsDAO;
import dz.eventmaster.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Reports and statistics: totals, monthly figures, figures per event and per category.
 *
 *   GET /reports              the report page
 *   GET /reports/events.csv   the per-event table as a CSV file (opens in Excel)
 */
@WebServlet("/reports/*")
public class ReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final StatsDAO statsDAO = new StatsDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User current = Web.currentUser(req);
        Integer organizerId = current.isAdmin() ? null : current.getId();
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> {
                    req.setAttribute("totals", statsDAO.totals(organizerId));
                    req.setAttribute("monthly", statsDAO.monthly(organizerId, 12));
                    req.setAttribute("events", statsDAO.byEvent(organizerId));
                    req.setAttribute("categories", statsDAO.byCategory(organizerId));
                    req.getRequestDispatcher("/WEB-INF/views/reports.jsp").forward(req, resp);
                }
                case "/events.csv" -> exportEvents(resp, statsDAO.byEvent(organizerId));
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void exportEvents(HttpServletResponse resp, List<Map<String, Object>> events) throws IOException {
        resp.setContentType("text/csv");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Content-Disposition",
            "attachment; filename=\"eventmasterdz-events-" + LocalDate.now() + ".csv\"");
        PrintWriter out = resp.getWriter();
        out.write('﻿'); // lets Excel recognise UTF-8 (accents, Arabic)
        out.println("Event,Category,Date,Status,Capacity,Reservations,Seats reserved,Fill %,Tickets sold,Tickets used,Revenue (DZD)");
        for (Map<String, Object> e : events) {
            out.println(String.join(",",
                cell(e.get("title")), cell(e.get("category")), cell(e.get("date")), cell(e.get("status")),
                cell(e.get("capacity")), cell(e.get("reservations")), cell(e.get("seats")),
                cell(e.get("fillPercent")), cell(e.get("tickets")), cell(e.get("used")), cell(e.get("revenue"))));
        }
    }

    /** Quotes a CSV cell and neutralises values a spreadsheet would run as a formula. */
    private static String cell(Object value) {
        String text = String.valueOf(value);
        if (value instanceof String && !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
