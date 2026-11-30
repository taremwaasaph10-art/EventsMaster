package dz.eventmaster.web;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

import dz.eventmaster.dao.CategoryDAO;
import dz.eventmaster.model.Category;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Category management (Module 3).
 * Everyone signed in can see the list; only administrators can add, edit or delete.
 *
 *   GET /categories, GET /categories/new, GET /categories/edit?id=
 *   POST /categories/save, POST /categories/delete
 */
@WebServlet("/categories/*")
public class CategoryServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getPathInfo() == null ? "/" : req.getPathInfo();
        try {
            switch (action) {
                case "/" -> {
                    req.setAttribute("categories", categoryDAO.findAll());
                    req.getRequestDispatcher("/WEB-INF/views/categories/list.jsp").forward(req, resp);
                }
                case "/new" -> {
                    if (Web.requireAdmin(req, resp)) {
                        showForm(req, resp, new Category());
                    }
                }
                case "/edit" -> {
                    if (!Web.requireAdmin(req, resp)) {
                        return;
                    }
                    Category category = load(req);
                    if (category == null) {
                        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    } else {
                        showForm(req, resp, category);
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

    private void save(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, ServletException, IOException {
        boolean creating = Web.param(req, "id").isEmpty();
        Category category = creating ? new Category() : load(req);
        if (category == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        category.setName(Web.param(req, "name"));
        String description = Web.param(req, "description");
        category.setDescription(description.isEmpty() ? null : description);

        Map<String, String> errors = new LinkedHashMap<>();
        if (category.getName().isEmpty()) {
            errors.put("name", "Name is required.");
        } else if (category.getName().length() > 60) {
            errors.put("name", "Name must be 60 characters or fewer.");
        } else if (categoryDAO.nameTaken(category.getName(), category.getId())) {
            errors.put("name", "A category with this name already exists.");
        }
        if (description.length() > 255) {
            errors.put("description", "Description must be 255 characters or fewer.");
        }
        if (!errors.isEmpty()) {
            req.setAttribute("errors", errors);
            showForm(req, resp, category);
            return;
        }

        if (creating) {
            categoryDAO.create(category);
            Web.flash(req, "success", "Category “" + category.getName() + "” was added.");
        } else {
            categoryDAO.update(category);
            Web.flash(req, "success", "Category “" + category.getName() + "” was updated.");
        }
        resp.sendRedirect(req.getContextPath() + "/categories");
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Category category = load(req);
        if (category == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            categoryDAO.delete(category.getId());
            Web.flash(req, "success", "Category “" + category.getName() + "” was deleted.");
        } catch (SQLIntegrityConstraintViolationException e) {
            Web.flash(req, "error", "“" + category.getName()
                + "” still has events and cannot be deleted. Move or delete its events first.");
        }
        resp.sendRedirect(req.getContextPath() + "/categories");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, Category category)
            throws ServletException, IOException {
        req.setAttribute("category", category);
        req.getRequestDispatcher("/WEB-INF/views/categories/form.jsp").forward(req, resp);
    }

    private Category load(HttpServletRequest req) throws SQLException {
        Integer id = Web.intParam(req, "id");
        return id == null ? null : categoryDAO.findById(id);
    }
}
