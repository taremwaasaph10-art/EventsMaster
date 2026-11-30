package dz.eventmaster.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import dz.eventmaster.dao.TicketDAO;
import dz.eventmaster.model.Ticket;
import dz.eventmaster.util.DBConnection;

/** Ticket check-in (Module 5), shared by the web application and the mobile API. */
public class TicketService {

    private final TicketDAO ticketDAO = new TicketDAO();

    /**
     * Marks a valid ticket as used. The update only succeeds while the ticket is
     * still VALID, so the same ticket can never be used twice, even if two people
     * scan it at the same moment.
     */
    public void use(int ticketId) throws BookingException, SQLException {
        Ticket ticket = ticketDAO.findById(ticketId);
        if (ticket == null) {
            throw new BookingException("This ticket does not exist.");
        }
        if (!ticket.isUsable()) {
            throw new BookingException(ticket.getValidity().getExplanation());
        }
        String sql = "UPDATE tickets SET status = 'USED', used_at = NOW() WHERE id = ? AND status = 'VALID'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            if (ps.executeUpdate() == 0) {
                throw new BookingException("This ticket was already used to enter.");
            }
        }
    }
}
