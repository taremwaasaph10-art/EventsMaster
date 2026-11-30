package dz.eventmaster.web;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import dz.eventmaster.dao.UserDAO;
import dz.eventmaster.model.User;
import dz.eventmaster.util.PasswordUtil;
import jakarta.servlet.http.HttpServletRequest;

/** Reads and validates the personal-information fields shared by the user and profile forms. */
final class UserForm {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9 ]{8,20}$");

    private UserForm() {
    }

    static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    /** Copies full name, email and phone from the request into the user. */
    static void bind(HttpServletRequest req, User u) {
        u.setFullName(param(req, "fullName"));
        u.setEmail(param(req, "email").toLowerCase());
        String phone = param(req, "phone");
        u.setPhone(phone.isEmpty() ? null : phone);
    }

    /** Returns field name -> error message; empty when everything is valid. */
    static Map<String, String> validate(User u, UserDAO dao) throws SQLException {
        Map<String, String> errors = new LinkedHashMap<>();
        if (u.getFullName().isEmpty()) {
            errors.put("fullName", "Full name is required.");
        } else if (u.getFullName().length() > 100) {
            errors.put("fullName", "Full name must be 100 characters or fewer.");
        }
        if (u.getEmail().isEmpty()) {
            errors.put("email", "Email is required.");
        } else if (u.getEmail().length() > 150 || !EMAIL.matcher(u.getEmail()).matches()) {
            errors.put("email", "Enter a valid email address.");
        } else if (dao.emailTaken(u.getEmail(), u.getId())) {
            errors.put("email", "This email is already used by another account.");
        }
        if (u.getPhone() != null && !PHONE.matcher(u.getPhone()).matches()) {
            errors.put("phone", "Enter a valid phone number (digits only, 8 to 20).");
        }
        return errors;
    }

    /** Returns an error message for a new password, or null when it is acceptable. */
    static String passwordError(String password) {
        if (password == null || password.length() < PasswordUtil.MIN_LENGTH) {
            return "Password must be at least " + PasswordUtil.MIN_LENGTH + " characters.";
        }
        if (password.length() > 72) {
            return "Password must be 72 characters or fewer.";
        }
        return null;
    }
}
