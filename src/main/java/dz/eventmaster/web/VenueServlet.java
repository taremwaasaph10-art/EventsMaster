package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import dz.eventmaster.dao.EventDAO;
import dz.eventmaster.dao.VenueDAO;
import dz.eventmaster.model.Venue;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Venue management (Module 7).
 * Everyone signed in can see venues, their events and check availability;
 * only administrators can add, edit or delete.
 *
 *   GET /venues, GET /venues/view?id=[&from=&to=], GET /venues/new, GET /venues/edit?id=
 *   POST /venues/save, POST /venues/delete
 */
@WebServlet("/venues/*")
public class VenueServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final VenueDAO venueDAO = new VenueDAO();
    private final EventDAO eventDAO = new EventDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> {
                    req.setAttribute("venues", venueDAO.findAll());
                    req.getRequestDispatcher("/WEB-INF/views/venues/list.jsp").forward(req, resp);
                }
                case "/view" -> view(req, resp);
                case "/new" -> {
                    if (Web.requireAdmin(req, resp)) {
                        showForm(req, resp, new Venue());
                    }
                }
                case "/edit" -> {
                    if (!Web.requireAdmin(req, resp)) {
                        return;
                    }
                    Venue venue = load(req);
                    if (venue == null) {
                        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    } else {
                        showForm(req, resp, venue);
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
        if (!Web.requireAdmin(req, resp)) {
            return;
        }
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/save" -> save(req, resp);
                case "/delete" -> delete(req, resp);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    /** Venue details, its events, and the optional availability check for a period. */
    private void view(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        Venue venue = load(req);
        if (venue == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        req.setAttribute("venue", venue);

        EventDAO.Filter filter = new EventDAO.Filter();
        filter.venueId = venue.getId();
        req.setAttribute("events", eventDAO.findAll(filter));

        String from = Web.param(req, "from");
        String to = Web.param(req, "to");
        req.setAttribute("from", from);
        req.setAttribute("to", to);
        if (!from.isEmpty() || !to.isEmpty()) {
            try {
                LocalDateTime start = LocalDateTime.parse(from);
                LocalDateTime end = LocalDateTime.parse(to);
                if (!end.isAfter(start)) {
                    req.setAttribute("checkError", "The end must be after the start.");
                } else {
                    req.setAttribute("checked", true);
                    req.setAttribute("conflicts", eventDAO.findVenueConflicts(venue.getId(), start, end, 0));
                }
            } catch (DateTimeParseException e) {
                req.setAttribute("checkError", "Enter both a start and an end date and time.");
            }
        }
        req.getRequestDispatcher("/WEB-INF/views/venues/view.jsp").forward(req, resp);
    }

    private void save(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        boolean creating = Web.param(req, "id").isEmpty();
        Venue venue = creating ? new Venue() : load(req);
        if (venue == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        venue.setName(Web.param(req, "name"));
        venue.setAddress(Web.param(req, "address"));
        venue.setCity(Web.param(req, "city"));
        Integer capacity = Web.intParam(req, "capacity");
        venue.setCapacity(capacity == null ? 0 : capacity);

        Map<String, String> errors = new LinkedHashMap<>();
        if (venue.getName().isEmpty()) {
            errors.put("name", "Name is required.");
        } else if (venue.getName().length() > 120) {
            errors.put("name", "Name must be 120 characters or fewer.");
        }
        if (venue.getAddress().isEmpty()) {
            errors.put("address", "Address is required.");
        } else if (venue.getAddress().length() > 255) {
            errors.put("address", "Address must be 255 characters or fewer.");
        }
        if (venue.getCity().isEmpty()) {
            errors.put("city", "City is required.");
        } else if (venue.getCity().length() > 80) {
            errors.put("city", "City must be 80 characters or fewer.");
        }
        if (capacity == null || capacity < 1 || capacity > 1_000_000) {
            errors.put("capacity", "Enter a capacity between 1 and 1,000,000.");
        } else if (!creating) {
            int largest = venueDAO.largestEventSize(venue.getId());
            if (capacity < largest) {
                errors.put("capacity", "An event here already allows " + largest
                    + " participants. Capacity cannot be lower than that.");
            }
        }
        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            showForm(req, resp, venue);
            return;
        }

        if (creating) {
            venueDAO.create(venue);
            Web.flash(req, "success", "Venue “" + venue.getName() + "” was added.");
        } else {
            venueDAO.update(venue);
            Web.flash(req, "success", "Venue “" + venue.getName() + "” was updated.");
        }
        resp.sendRedirect(req.getContextPath() + "/venues");
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Venue venue = load(req);
        if (venue == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            venueDAO.delete(venue.getId());
            Web.flash(req, "success", "Venue “" + venue.getName() + "” was deleted.");
        } catch (SQLIntegrityConstraintViolationException e) {
            Web.flash(req, "error", "“" + venue.getName()
                + "” still has events and cannot be deleted. Move or delete its events first.");
        }
        resp.sendRedirect(req.getContextPath() + "/venues");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, Venue venue)
            throws ServletException, IOException {
        req.setAttribute("venue", venue);
        req.getRequestDispatcher("/WEB-INF/views/venues/form.jsp").forward(req, resp);
    }

    private Venue load(HttpServletRequest req) throws SQLException {
        Integer id = Web.intParam(req, "id");
        return id == null ? null : venueDAO.findById(id);
    }
}
