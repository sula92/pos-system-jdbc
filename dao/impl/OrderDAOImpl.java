package dao.impl;

import dao.OrderDAO;
import database.Database;
import entity.OrderEntity;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class OrderDAOImpl implements OrderDAO {

    private static final Logger logger = Logger.getLogger(OrderDAOImpl.class.getName());

    @Override
    public boolean save(OrderEntity entity) {
        try (Connection connection = Database.getConnection()) {
            return save(entity, connection);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error saving order: " + entity.getOrderId(), e);
            throw new RuntimeException("Failed to save order", e);
        }
    }

    @Override
    public boolean save(OrderEntity entity, Connection connection) {
        logger.info("DAO: Saving order to DB: " + entity.getOrderId());
        String sql = "INSERT INTO orders (order_id, date, customer_id) VALUES (?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getOrderId());
            ps.setDate(2, Date.valueOf(entity.getDate()));
            ps.setString(3, entity.getCustomerId());
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Order record created: " + entity.getOrderId());
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error saving order: " + entity.getOrderId(), e);
            throw new RuntimeException("Failed to save order", e);
        }
    }

    @Override
    public boolean update(OrderEntity entity) {
        String sql = "UPDATE orders SET date = ?, customer_id = ? WHERE order_id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(entity.getDate()));
            ps.setString(2, entity.getCustomerId());
            ps.setString(3, entity.getOrderId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update order", e);
        }
    }

    @Override
    public boolean delete(String orderId) {
        String sql = "DELETE FROM orders WHERE order_id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete order", e);
        }
    }

    @Override
    public OrderEntity findById(String orderId) {
        String sql = "SELECT order_id, date, customer_id FROM orders WHERE order_id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapOrder(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find order", e);
        }
    }

    @Override
    public List<OrderEntity> findAll() {
        logger.info("DAO: Fetching all order records from DB");
        String sql = "SELECT order_id, date, customer_id FROM orders ORDER BY order_id";
        List<OrderEntity> orders = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                orders.add(mapOrder(rs));
            }
            return orders;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all orders", e);
        }
    }

    private OrderEntity mapOrder(ResultSet rs) throws SQLException {
        return new OrderEntity(
                rs.getString("order_id"),
                rs.getDate("date").toLocalDate(),
                rs.getString("customer_id")
        );
    }
}
