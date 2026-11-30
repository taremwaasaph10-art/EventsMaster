package dz.eventmaster.api;

import java.io.IOException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import dz.eventmaster.dao.CategoryDAO;
import dz.eventmaster.dao.EventDAO;
import dz.eventmaster.dao.NotificationDAO;
import dz.eventmaster.dao.PaymentDAO;
import dz.eventmaster.dao.ReservationDAO;
import dz.eventmaster.dao.TicketDAO;
import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.Category;
import dz.eventmaster.model.Event;
import dz.eventmaster.model.EventStatus;
import dz.eventmaster.model.Notification;
import dz.eventmaster.model.Payment;
import dz.eventmaster.model.PaymentMethod;
import dz.eventmaster.model.Reservation;
import dz.eventmaster.model.ReservationStatus;
import dz.eventmaster.model.Role;
import dz.eventmaster.model.Ticket;
import dz.eventmaster.model.User;
import dz.eventmaster.service.BookingException;
import dz.eventmaster.service.ReservationService;
import dz.eventmaster.service.TicketService;
import dz.eventmaster.util.PasswordUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * REST API for the Android application. Everything is JSON, under /api.
 * The full list of endpoints with examples is in docs/API.md.
 *
 * Authentication: POST /api/auth/login returns a token; the app then sends it on
 * every request in the header   Authorization: Bearer <token>
 *
 * Errors are answered as {"error": "message"} with a matching HTTP status:
 * 400 bad input, 401 not signed in, 403 not allowed, 404 not found,
 * 409 a booking rule was broken (for example no seats left).
 *
 * The API uses the same DAOs and services as the web application, so both
 * applications follow exactly the same rules on the same database.
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final Gson GSON = new GsonBuilder().serializeNulls().create();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9 ]{8,20}$");

    private final UserDAO userDAO = new UserDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final EventDAO eventDAO = new EventDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final TicketDAO ticketDAO = new TicketDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final ReservationService reservationService = new ReservationService();
    private final TicketService ticketService = new TicketService();

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        try {
            Object result = route(req);
            send(resp, HttpServletResponse.SC_OK, result);
        } catch (ApiError e) {
            send(resp, e.getStatus(), Map.of("error", e.getMessage()));
        } catch (BookingException e) {
            send(resp, HttpServletResponse.SC_CONFLICT, Map.of("error", e.getMessage()));
        } catch (JsonParseException | IllegalStateException | ClassCastException | UnsupportedOperationException e) {
            send(resp, HttpServletResponse.SC_BAD_REQUEST, Map.of("error", "The request body is not valid JSON."));
        } catch (SQLException e) {
            log("API database error", e);
            send(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                Map.of("error", "The server could not reach the database. Try again."));
        }
    }

    // =====================================================================
    // Routing
    // =====================================================================

    private Object route(HttpServletRequest req) throws SQLException, BookingException, IOException {
        String method = req.getMethod();
        String info = req.getPathInfo() == null ? "" : req.getPathInfo();
        String[] p = info.replaceAll("^/+|/+$", "").split("/");

        // ----- Public -----
        if (is(method, "POST", p, "auth", "register")) return register(req);
        if (is(method, "POST", p, "auth", "login")) return login(req);
        if (is(method, "GET", p, "categories")) return categories();
        if (is(method, "GET", p, "events")) return events(req);
        if (is(method, "GET", p, "events", "*")) return event(req, id(p[1]));

        // ----- Signed in (any role) -----
        User user = requireUser(req);
        if (is(method, "POST", p, "auth", "logout")) return logout(user);
        if (is(method, "GET", p, "me")) return ApiJson.user(user);
        if (is(method, "PUT", p, "me")) return updateProfile(req, user);
        if (is(method, "PUT", p, "me", "password")) return changePassword(req, user);
        if (is(method, "GET", p, "notifications")) return notifications(user);
        if (is(method, "POST", p, "notifications", "read-all")) return readAllNotifications(user);
        if (is(method, "POST", p, "notifications", "*", "read")) return readNotification(user, id(p[1]));

        // ----- Participant -----
        if (p[0].equals("reservations") || p[0].equals("tickets") || p[0].equals("payments")) {
            requireRole(user, Role.PARTICIPANT);
            if (is(method, "GET", p, "reservations")) return myReservations(user);
            if (is(method, "POST", p, "reservations")) return book(req, user);
            if (is(method, "GET", p, "reservations", "*")) return ApiJson.reservation(myReservation(user, id(p[1])), false);
            if (is(method, "PUT", p, "reservations", "*")) return changeSeats(req, user, id(p[1]));
            if (is(method, "POST", p, "reservations", "*", "cancel")) return cancel(user, id(p[1]));
            if (is(method, "POST", p, "reservations", "*", "pay")) return pay(req, user, id(p[1]));
            if (is(method, "GET", p, "reservations", "*", "tickets")) return myTickets(user, id(p[1]));
            if (is(method, "GET", p, "tickets")) return myTickets(user, null);
            if (is(method, "GET", p, "tickets", "*")) return myTicket(user, id(p[1]));
            if (is(method, "GET", p, "payments")) return myPayments(user);
        }

        // ----- Organizer -----
        if (p[0].equals("organizer")) {
            requireRole(user, Role.ORGANIZER);
            if (is(method, "GET", p, "organizer", "events")) return organizerEvents(req, user);
            if (is(method, "GET", p, "organizer", "events", "*", "reservations")) return eventReservations(user, id(p[2]));
            if (is(method, "POST", p, "organizer", "reservations", "*", "confirm")) return decide(user, id(p[2]), true);
            if (is(method, "POST", p, "organizer", "reservations", "*", "decline")) return decide(user, id(p[2]), false);
            if (is(method, "GET", p, "organizer", "tickets", "check")) return checkTicket(user, req.getParameter("code"));
            if (is(method, "POST", p, "organizer", "tickets", "use")) return useTicket(user, text(body(req), "code"));
        }

        throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "Unknown API address: " + method + " /api" + info);
    }

    /** True when the method matches and every path segment matches the pattern ("*" matches anything). */
    private static boolean is(String method, String wantedMethod, String[] path, String... pattern) {
        if (!method.equals(wantedMethod) || path.length != pattern.length) {
            return false;
        }
        for (int i = 0; i < pattern.length; i++) {
            if (!pattern[i].equals("*") && !pattern[i].equals(path[i])) {
                return false;
            }
        }
        return true;
    }

    // =====================================================================
    // Accounts
    // =====================================================================

    private Object register(HttpServletRequest req) throws SQLException, IOException {
        JsonObject body = body(req);
        User user = new User();
        user.setRole(Role.PARTICIPANT);
        applyProfile(user, body);
        String password = text(body, "password");
        requirePassword(password);
        user.setPassword(password);
        userDAO.create(user);
        return session(user);
    }

    private Object login(HttpServletRequest req) throws SQLException, IOException {
        JsonObject body = body(req);
        User user = userDAO.findByEmail(text(body, "email").toLowerCase());
        if (user == null || !PasswordUtil.matches(text(body, "password"), user.getPassword())) {
            throw new ApiError(HttpServletResponse.SC_UNAUTHORIZED, "Incorrect email or password.");
        }
        if (!user.isActive()) {
            throw new ApiError(HttpServletResponse.SC_FORBIDDEN, "This account is disabled. Contact an administrator.");
        }
        if (user.getRole() == Role.ADMIN) {
            throw new ApiError(HttpServletResponse.SC_FORBIDDEN, "Administrators use the web application.");
        }
        return session(user);
    }

    /** Creates a fresh token for the user (replacing any previous one) and returns it with the profile. */
    private Object session(User user) throws SQLException {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        userDAO.setToken(user.getId(), token);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", ApiJson.user(user));
        return result;
    }

    private Object logout(User user) throws SQLException {
        userDAO.setToken(user.getId(), null);
        return ok("Signed out.");
    }

    private Object updateProfile(HttpServletRequest req, User user) throws SQLException, IOException {
        applyProfile(user, body(req));
        userDAO.update(user);
        return ApiJson.user(user);
    }

    private Object changePassword(HttpServletRequest req, User user) throws SQLException, IOException {
        JsonObject body = body(req);
        if (!PasswordUtil.matches(text(body, "currentPassword"), user.getPassword())) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Your current password is incorrect.");
        }
        String newPassword = text(body, "newPassword");
        requirePassword(newPassword);
        userDAO.updatePassword(user.getId(), newPassword);
        // updatePassword signs every device out, so hand this one a new token.
        return session(user);
    }

    /** Reads and validates fullName, email and phone from the body into the user. */
    private void applyProfile(User user, JsonObject body) throws SQLException {
        String fullName = text(body, "fullName").trim();
        String email = text(body, "email").trim().toLowerCase();
        String phone = text(body, "phone").trim();
        if (fullName.isEmpty() || fullName.length() > 100) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Enter your full name (100 characters at most).");
        }
        if (email.length() > 150 || !EMAIL.matcher(email).matches()) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Enter a valid email address.");
        }
        if (userDAO.emailTaken(email, user.getId())) {
            throw new ApiError(HttpServletResponse.SC_CONFLICT, "This email is already used by another account.");
        }
        if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Enter a valid phone number (digits only, 8 to 20).");
        }
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone.isEmpty() ? null : phone);
    }

    private void requirePassword(String password) {
        if (password.length() < PasswordUtil.MIN_LENGTH || password.length() > 72) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST,
                "Password must be between " + PasswordUtil.MIN_LENGTH + " and 72 characters.");
        }
    }

    // =====================================================================
    // Catalogue (public)
    // =====================================================================

    private Object categories() throws SQLException {
        List<Object> list = new ArrayList<>();
        for (Category c : categoryDAO.findAll()) {
            list.add(ApiJson.category(c));
        }
        return list;
    }

    /** Published events that have not ended, soonest first. Optional ?category=ID and ?q=text. */
    private Object events(HttpServletRequest req) throws SQLException {
        EventDAO.Filter filter = new EventDAO.Filter();
        filter.status = EventStatus.PUBLISHED;
        filter.search = req.getParameter("q");
        String category = req.getParameter("category");
        if (category != null && !category.isBlank()) {
            filter.categoryId = id(category);
        }
        LocalDateTime now = LocalDateTime.now();
        String base = baseUrl(req);
        List<Event> upcoming = new ArrayList<>(eventDAO.findAll(filter));
        upcoming.removeIf(e -> !e.getEndAt().isAfter(now));
        upcoming.sort((a, b) -> a.getStartAt().compareTo(b.getStartAt()));
        List<Object> list = new ArrayList<>();
        for (Event e : upcoming) {
            list.add(ApiJson.event(e, base));
        }
        return list;
    }

    private Object event(HttpServletRequest req, int id) throws SQLException {
        Event event = eventDAO.findById(id);
        // Drafts are never shown to the public.
        if (event == null || event.getStatus() == EventStatus.DRAFT) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "This event does not exist.");
        }
        return ApiJson.event(event, baseUrl(req));
    }

    // =====================================================================
    // Participant: reservations, payments, tickets
    // =====================================================================

    private Object myReservations(User user) throws SQLException {
        ReservationDAO.Filter filter = new ReservationDAO.Filter();
        filter.userId = user.getId();
        List<Object> list = new ArrayList<>();
        for (Reservation r : reservationDAO.findAll(filter)) {
            list.add(ApiJson.reservation(r, false));
        }
        return list;
    }

    private Reservation myReservation(User user, int id) throws SQLException {
        Reservation reservation = reservationDAO.findById(id);
        if (reservation == null || reservation.getUserId() != user.getId()) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "This reservation does not exist.");
        }
        return reservation;
    }

    private Object book(HttpServletRequest req, User user) throws SQLException, BookingException, IOException {
        JsonObject body = body(req);
        int id = reservationService.book(user.getId(), number(body, "eventId"), number(body, "seats"));
        return ApiJson.reservation(reservationDAO.findById(id), false);
    }

    private Object changeSeats(HttpServletRequest req, User user, int id)
            throws SQLException, BookingException, IOException {
        myReservation(user, id);
        reservationService.changeSeats(id, number(body(req), "seats"));
        return ApiJson.reservation(reservationDAO.findById(id), false);
    }

    private Object cancel(User user, int id) throws SQLException, BookingException {
        myReservation(user, id);
        reservationService.cancel(id);
        return ApiJson.reservation(reservationDAO.findById(id), false);
    }

    /** Simulated payment: the amount is always the reservation's total. */
    private Object pay(HttpServletRequest req, User user, int id) throws SQLException, BookingException, IOException {
        myReservation(user, id);
        PaymentMethod method = PaymentMethod.parse(text(body(req), "method"));
        if (method == null) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST,
                "Choose a payment method: CASH, CARD, CCP or BARIDIMOB.");
        }
        reservationService.recordPayment(id, method);
        return ApiJson.reservation(reservationDAO.findById(id), false);
    }

    private Object myTickets(User user, Integer reservationId) throws SQLException {
        if (reservationId != null) {
            myReservation(user, reservationId);
        }
        TicketDAO.Filter filter = new TicketDAO.Filter();
        filter.userId = user.getId();
        filter.reservationId = reservationId;
        List<Object> list = new ArrayList<>();
        for (Ticket t : ticketDAO.findAll(filter)) {
            list.add(ApiJson.ticket(t));
        }
        return list;
    }

    private Object myTicket(User user, int id) throws SQLException {
        Ticket ticket = ticketDAO.findById(id);
        if (ticket == null || !ticket.getParticipantEmail().equalsIgnoreCase(user.getEmail())) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "This ticket does not exist.");
        }
        return ApiJson.ticket(ticket);
    }

    private Object myPayments(User user) throws SQLException {
        PaymentDAO.Filter filter = new PaymentDAO.Filter();
        filter.userId = user.getId();
        List<Object> list = new ArrayList<>();
        for (Payment p : paymentDAO.findAll(filter)) {
            list.add(ApiJson.payment(p));
        }
        return list;
    }

    // =====================================================================
    // Notifications (any role)
    // =====================================================================

    private Object notifications(User user) throws SQLException {
        List<Object> list = new ArrayList<>();
        for (Notification n : notificationDAO.findForUser(user.getId())) {
            list.add(ApiJson.notification(n));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("unread", notificationDAO.countUnread(user.getId()));
        result.put("notifications", list);
        return result;
    }

    private Object readNotification(User user, int id) throws SQLException {
        notificationDAO.markRead(id, user.getId());
        return ok("Marked as read.");
    }

    private Object readAllNotifications(User user) throws SQLException {
        notificationDAO.markAllRead(user.getId());
        return ok("All notifications marked as read.");
    }

    // =====================================================================
    // Organizer
    // =====================================================================

    /** The organizer's own events (every status), most recent first. */
    private Object organizerEvents(HttpServletRequest req, User user) throws SQLException {
        EventDAO.Filter filter = new EventDAO.Filter();
        filter.organizerId = user.getId();
        String base = baseUrl(req);
        List<Object> list = new ArrayList<>();
        for (Event e : eventDAO.findAll(filter)) {
            list.add(ApiJson.event(e, base));
        }
        return list;
    }

    private Object eventReservations(User user, int eventId) throws SQLException {
        Event event = eventDAO.findById(eventId);
        if (event == null || event.getOrganizerId() != user.getId()) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "This event does not exist.");
        }
        ReservationDAO.Filter filter = new ReservationDAO.Filter();
        filter.eventId = eventId;
        List<Object> list = new ArrayList<>();
        for (Reservation r : reservationDAO.findAll(filter)) {
            list.add(ApiJson.reservation(r, true));
        }
        return list;
    }

    private Object decide(User user, int reservationId, boolean confirm) throws SQLException, BookingException {
        Reservation reservation = reservationDAO.findById(reservationId);
        if (reservation == null || reservation.getEventOrganizerId() != user.getId()) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "This reservation does not exist.");
        }
        if (confirm) {
            reservationService.confirm(reservationId);
        } else {
            reservationService.decline(reservationId);
        }
        return ApiJson.reservation(reservationDAO.findById(reservationId), true);
    }

    /** Looks up a scanned ticket. Tickets of other organizers' events are reported as not found. */
    private Ticket organizerTicket(User user, String code) throws SQLException {
        Ticket ticket = ticketDAO.findByCode(code);
        if (ticket == null || ticket.getEventOrganizerId() != user.getId()) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "No ticket has this number.");
        }
        return ticket;
    }

    private Object checkTicket(User user, String code) throws SQLException {
        return ApiJson.ticket(organizerTicket(user, code));
    }

    private Object useTicket(User user, String code) throws SQLException, BookingException {
        Ticket ticket = organizerTicket(user, code);
        ticketService.use(ticket.getId());
        return ApiJson.ticket(ticketDAO.findById(ticket.getId()));
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /** The user owning the "Authorization: Bearer <token>" header, or a 401 error. */
    private User requireUser(HttpServletRequest req) throws SQLException {
        String header = req.getHeader("Authorization");
        String token = header != null && header.regionMatches(true, 0, "Bearer ", 0, 7) ? header.substring(7).trim() : null;
        User user = userDAO.findByToken(token);
        if (user == null) {
            throw new ApiError(HttpServletResponse.SC_UNAUTHORIZED, "Sign in to continue.");
        }
        return user;
    }

    private void requireRole(User user, Role role) {
        if (user.getRole() != role) {
            throw new ApiError(HttpServletResponse.SC_FORBIDDEN,
                "This is only available to " + role.getLabel().toLowerCase() + " accounts.");
        }
    }

    private static JsonObject body(HttpServletRequest req) throws IOException {
        JsonElement element = JsonParser.parseReader(req.getReader());
        if (element == null || !element.isJsonObject()) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "Send a JSON object in the request body.");
        }
        return element.getAsJsonObject();
    }

    /** A text field of the body ("" when missing or null). */
    private static String text(JsonObject body, String name) {
        JsonElement value = body.get(name);
        return value == null || value.isJsonNull() ? "" : value.getAsString();
    }

    /** A whole-number field of the body, or a 400 error naming the field. */
    private static int number(JsonObject body, String name) {
        try {
            JsonElement value = body.get(name);
            if (value == null || value.isJsonNull()) {
                throw new NumberFormatException();
            }
            return Integer.parseInt(value.getAsString().trim());
        } catch (NumberFormatException | UnsupportedOperationException e) {
            throw new ApiError(HttpServletResponse.SC_BAD_REQUEST, "“" + name + "” must be a whole number.");
        }
    }

    private static int id(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new ApiError(HttpServletResponse.SC_NOT_FOUND, "Not found.");
        }
    }

    private static Map<String, Object> ok(String message) {
        return Map.of("message", message);
    }

    /** Address of the application as the phone reached it, e.g. http://10.0.2.2:8080/EventMasterDZ */
    private static String baseUrl(HttpServletRequest req) {
        String url = req.getRequestURL().toString();
        return url.substring(0, url.indexOf(req.getContextPath()) + req.getContextPath().length());
    }

    private static void send(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.getWriter().write(GSON.toJson(body));
    }
}
