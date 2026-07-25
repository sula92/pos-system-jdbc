package dao.impl;

import dao.CustomerDAO;
import database.Database;
import entity.CustomerEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CustomerDAOImpl implements CustomerDAO {

    private static final Logger logger = Logger.getLogger(CustomerDAOImpl.class.getName());

    /*
     * NOTE: Below is how this method would look using a legacy 'Statement' instead of 'PreparedStatement'.
     * This approach is strongly discouraged because it is vulnerable to SQL Injection!
     *
     * public boolean saveWithStatement(CustomerEntity entity) {
     *     String sql = "INSERT INTO customers (id, name, address, email) VALUES ('"
     *                  + entity.getId() + "', '"
     *                  + entity.getName() + "', '"
     *                  + entity.getAddress() + "', '"
     *                  + entity.getEmail() + "')";
     *     try (Connection connection = Database.getConnection();
     *          Statement stmt = connection.createStatement()) {
     *         return stmt.executeUpdate(sql) > 0;
     *     } catch (SQLException e) {
     *         throw new RuntimeException(e);
     *     }
     * }
     */

    /*
     * NOTE: Below is how this method would look using manual resource management (try-catch-finally)
     * instead of the modern 'try-with-resources'. This was common before Java 7.
     *
     * public boolean saveWithManualClose(CustomerEntity entity) {
     *     Connection connection = null;
     *     PreparedStatement ps = null;
     *     try {
     *         connection = Database.getConnection();
     *         String sql = "INSERT INTO customers (id, name, address, email) VALUES (?, ?, ?, ?)";
     *         ps = connection.prepareStatement(sql);
     *         ps.setString(1, entity.getId());
     *         ps.setString(2, entity.getName());
     *         ps.setString(3, entity.getAddress());
     *         ps.setString(4, entity.getEmail());
     *         return ps.executeUpdate() > 0;
     *     } catch (SQLException e) {
     *         throw new RuntimeException(e);
     *     } finally {
     *         // Manual closing is error-prone and verbose!
     *         try {
     *             if (ps != null) ps.close();
     *         } catch (SQLException e) { e.printStackTrace(); }
     *         try {
     *             if (connection != null) connection.close();
     *         } catch (SQLException e) { e.printStackTrace(); }
     *     }
     * }
     */

    @Override
    public boolean save(CustomerEntity entity) {
        logger.info("DAO: Saving customer to DB: " + entity.getId());
        String sql = "INSERT INTO customers (id, name, address, email) VALUES (?, ?, ?, ?)";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            bindCustomer(ps, entity);
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Customer record created: " + entity.getId());
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error saving customer: " + entity.getId(), e);
            throw new RuntimeException("Failed to save customer", e);
        }
    }

    @Override
    public boolean update(CustomerEntity entity) {
        logger.info("DAO: Updating customer in DB: " + entity.getId());
        String sql = "UPDATE customers SET name = ?, address = ?, email = ? WHERE id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getName());
            ps.setString(2, entity.getAddress());
            ps.setString(3, entity.getEmail());
            ps.setString(4, entity.getId());
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Customer record updated: " + entity.getId());
            else logger.warning("DAO: No customer record found to update: " + entity.getId());
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error updating customer: " + entity.getId(), e);
            throw new RuntimeException("Failed to update customer", e);
        }
    }

    @Override
    public boolean delete(String id) {
        logger.info("DAO: Deleting customer from DB: " + id);
        String sql = "DELETE FROM customers WHERE id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, id);
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Customer record deleted: " + id);
            else logger.warning("DAO: No customer record found to delete: " + id);
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error deleting customer: " + id, e);
            throw new RuntimeException("Failed to delete customer", e);
        }
    }

    @Override
    public CustomerEntity findById(String id) {
        try (Connection connection = Database.getConnection()) {
            return findById(id, connection);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find customer", e);
        }
    }

    @Override
    public CustomerEntity findById(String id, Connection connection) {
        String sql = "SELECT id, name, address, email FROM customers WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapCustomer(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find customer", e);
        }
    }

    @Override
    public List<CustomerEntity> findAll() {
        logger.info("DAO: Fetching all customer records from DB");
        String sql = "SELECT id, name, address, email FROM customers ORDER BY id";
        List<CustomerEntity> customers = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                customers.add(mapCustomer(rs));
            }
            return customers;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all customers", e);
        }
    }

    private void bindCustomer(PreparedStatement ps, CustomerEntity entity) throws SQLException {
        ps.setString(1, entity.getId());
        ps.setString(2, entity.getName());
        ps.setString(3, entity.getAddress());
        ps.setString(4, entity.getEmail());
    }

    private CustomerEntity mapCustomer(ResultSet rs) throws SQLException {
        return new CustomerEntity(
                rs.getString("id"),
                rs.getString("name"),
                rs.getString("address"),
                rs.getString("email")
        );
    }
}
