package dz.eventmaster.web;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;

import dz.eventmaster.util.DBConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * GET /health : checks that the web app can reach the database and
 * reports the number of rows in each table. Used to verify the setup.
 */
@WebServlet("/health")
public class HealthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String[] TABLES = {
        "users", "categories", "venues", "events",
        "reservations", "tickets", "payments", "notifications"
    };

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection(); Statement st = con.createStatement()) {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String table : TABLES) {
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
                    rs.next();
                    counts.put(table, rs.getInt(1));
                }
            }
            body.put("database", "UP");
            body.put("tables", counts);
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            body.put("database", "DOWN");
            body.put("error", e.getMessage());
        }
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(new Gson().toJson(body));
    }
}
