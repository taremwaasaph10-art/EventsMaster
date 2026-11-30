package dz.eventmaster.web;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dz.eventmaster.dao.CategoryDAO;
import dz.eventmaster.dao.EventDAO;
import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.dao.VenueDAO;
import dz.eventmaster.model.Event;
import dz.eventmaster.model.EventStatus;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import dz.eventmaster.model.Venue;
import dz.eventmaster.util.UploadStore;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

/**
 * Event management (Module 2).
 * Administrators manage every event; organizers see and manage only their own.
 *
 *   GET /events[?q=&category=&venue=&status=], GET /events/new, GET /events/edit?id=
 *   POST /events/save (multipart, with optional image), POST /events/delete
 */
@WebServlet("/events/*")
@MultipartConfig(maxFileSize = 5L * 1024 * 1024, maxRequestSize = 6L * 1024 * 1024)
public class EventServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");

    private final EventDAO eventDAO = new EventDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final VenueDAO venueDAO = new VenueDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> list(req, resp);
                case "/new" -> {
                    Event blank = new Event();
                    Integer venueId = Web.intParam(req, "venue");
                    if (venueId != null) {
                        blank.setVenueId(venueId);
                    }
                    showForm(req, resp, blank);
                }
                case "/edit" -> {
                    Event event = loadOwned(req, resp);
                    if (event != null) {
                        showForm(req, resp, event);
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
                case "/delete" -> delete(req, resp);
                default -> resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException(e);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        EventDAO.Filter filter = new EventDAO.Filter();
        filter.search = Web.param(req, "q");
        filter.categoryId = Web.intParam(req, "category");
        filter.venueId = Web.intParam(req, "venue");
        filter.status = EventStatus.parse(req.getParameter("status"));
        if (!current.isAdmin()) {
            filter.organizerId = current.getId();
        }
        req.setAttribute("filter", filter);
        req.setAttribute("events", eventDAO.findAll(filter));
        req.setAttribute("categories", categoryDAO.findAll());
        req.setAttribute("venues", venueDAO.findAll());
        req.setAttribute("statuses", EventStatus.values());
        req.getRequestDispatcher("/WEB-INF/views/events/list.jsp").forward(req, resp);
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, Event event)
            throws SQLException, ServletException, IOException {
        req.setAttribute("event", event);
        req.setAttribute("categories", categoryDAO.findAll());
        req.setAttribute("venues", venueDAO.findAll());
        req.setAttribute("statuses", EventStatus.values());
        if (Web.currentUser(req).isAdmin()) {
            req.setAttribute("organizers", userDAO.findAll(Role.ORGANIZER, null));
        }
        req.getRequestDispatcher("/WEB-INF/views/events/form.jsp").forward(req, resp);
    }

    private void save(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        User current = Web.currentUser(req);
        boolean creating = Web.param(req, "id").isEmpty();

        Event event;
        if (creating) {
            event = new Event();
        } else {
            event = loadOwned(req, resp);
            if (event == null) {
                return;
            }
        }
        String oldImage = event.getImagePath();
        Map<String, String> errors = new LinkedHashMap<>();

        // ----- Text fields -----
        event.setTitle(Web.param(req, "title"));
        if (event.getTitle().isEmpty()) {
            errors.put("title", "Title is required.");
        } else if (event.getTitle().length() > 150) {
            errors.put("title", "Title must be 150 characters or fewer.");
        }
        String description = Web.param(req, "description");
        event.setDescription(description.isEmpty() ? null : description);
        if (description.length() > 5000) {
            errors.put("description", "Description must be 5,000 characters or fewer.");
        }

        // ----- Category, venue, organizer -----
        Integer categoryId = Web.intParam(req, "categoryId");
        if (categoryId == null || categoryDAO.findById(categoryId) == null) {
            errors.put("categoryId", "Choose a category.");
        } else {
            event.setCategoryId(categoryId);
        }
        Integer venueId = Web.intParam(req, "venueId");
        Venue venue = venueId == null ? null : venueDAO.findById(venueId);
        if (venue == null) {
            errors.put("venueId", "Choose a venue.");
        } else {
            event.setVenueId(venue.getId());
        }
        if (current.isAdmin()) {
            Integer organizerId = Web.intParam(req, "organizerId");
            User organizer = organizerId == null ? null : userDAO.findById(organizerId);
            if (organizer == null || organizer.getRole() != Role.ORGANIZER) {
                errors.put("organizerId", "Choose an organizer.");
            } else {
                event.setOrganizerId(organizer.getId());
            }
        } else if (creating) {
            event.setOrganizerId(current.getId());
        }

        // ----- Date and time -----
        event.setStartAt(parseDateTime(req, "startAt"));
        event.setEndAt(parseDateTime(req, "endAt"));
        if (event.getStartAt() == null) {
            errors.put("startAt", "Enter the start date and time.");
        }
        if (event.getEndAt() == null) {
            errors.put("endAt", "Enter the end date and time.");
        } else if (event.getStartAt() != null && !event.getEndAt().isAfter(event.getStartAt())) {
            errors.put("endAt", "The end must be after the start.");
        }

        // ----- Seats, price, status -----
        Integer max = Web.intParam(req, "maxParticipants");
        event.setMaxParticipants(max == null ? 0 : max);
        if (max == null || max < 1) {
            errors.put("maxParticipants", "Enter the maximum number of participants (at least 1).");
        } else if (venue != null && max > venue.getCapacity()) {
            errors.put("maxParticipants", "“" + venue.getName() + "” holds at most " + venue.getCapacity() + " people.");
        } else if (max < event.getReservedSeats()) {
            errors.put("maxParticipants", event.getReservedSeats() + " seats are already reserved. The maximum cannot be lower.");
        }
        try {
            BigDecimal price = new BigDecimal(Web.param(req, "price").replace(',', '.'));
            if (price.signum() < 0 || price.compareTo(MAX_PRICE) > 0 || price.scale() > 2) {
                errors.put("price", "Enter a price of 0 or more, with at most 2 decimals.");
            } else {
                event.setPrice(price);
            }
        } catch (NumberFormatException e) {
            errors.put("price", "Enter a price (0 for a free event).");
        }
        EventStatus status = EventStatus.parse(req.getParameter("status"));
        if (status == null) {
            errors.put("status", "Choose a status.");
        } else {
            event.setStatus(status);
        }

        // ----- Venue availability -----
        if (venue != null && status != EventStatus.CANCELLED && status != null
                && !errors.containsKey("startAt") && !errors.containsKey("endAt")) {
            List<Event> conflicts = eventDAO.findVenueConflicts(
                venue.getId(), event.getStartAt(), event.getEndAt(), event.getId());
            if (!conflicts.isEmpty()) {
                Event other = conflicts.get(0);
                errors.put("venueId", "“" + venue.getName() + "” is already booked then: “"
                    + other.getTitle() + "” (" + other.getWhenLabel() + ").");
            }
        }

        // ----- Image -----
        Part image = req.getPart("image");
        String imageType = null;
        if (image != null && image.getSize() > 0) {
            if (image.getSize() > UploadStore.MAX_BYTES) {
                errors.put("image", "The image must be 2 MB or smaller.");
            } else {
                try (InputStream in = image.getInputStream()) {
                    imageType = UploadStore.detectType(in.readNBytes(12));
                }
                if (imageType == null) {
                    errors.put("image", "Choose a JPEG, PNG or WebP image.");
                }
            }
        }

        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            showForm(req, resp, event);
            return;
        }

        if (imageType != null) {
            try (InputStream in = image.getInputStream()) {
                event.setImagePath(UploadStore.save(in, imageType));
            }
        } else if (req.getParameter("removeImage") != null) {
            event.setImagePath(null);
        }

        if (creating) {
            eventDAO.create(event);
            Web.flash(req, "success", "Event “" + event.getTitle() + "” was added.");
        } else {
            eventDAO.update(event);
            Web.flash(req, "success", "Event “" + event.getTitle() + "” was updated.");
        }
        if (oldImage != null && !oldImage.equals(event.getImagePath())) {
            UploadStore.delete(oldImage);
        }
        resp.sendRedirect(req.getContextPath() + "/events");
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Event event = loadOwned(req, resp);
        if (event == null) {
            return;
        }
        try {
            eventDAO.delete(event.getId());
            UploadStore.delete(event.getImagePath());
            Web.flash(req, "success", "Event “" + event.getTitle() + "” was deleted.");
        } catch (SQLIntegrityConstraintViolationException e) {
            Web.flash(req, "error", "“" + event.getTitle()
                + "” has reservations and cannot be deleted. Set its status to Cancelled instead.");
        }
        resp.sendRedirect(req.getContextPath() + "/events");
    }

    /**
     * Loads the event named by "id" if the signed-in user may manage it.
     * Otherwise sends 404 and returns null.
     */
    private Event loadOwned(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        User current = Web.currentUser(req);
        Integer id = Web.intParam(req, "id");
        Event event = id == null ? null : eventDAO.findById(id);
        if (event == null || (!current.isAdmin() && event.getOrganizerId() != current.getId())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return null;
        }
        return event;
    }

    private LocalDateTime parseDateTime(HttpServletRequest req, String name) {
        try {
            return LocalDateTime.parse(Web.param(req, name));
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
