package dao.impl;

import dao.OrderDetailDAO;
import database.Database;
import entity.OrderDetailEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class OrderDetailDAOImpl implements OrderDetailDAO {

    private static final Logger logger = Logger.getLogger(OrderDetailDAOImpl.class.getName());

    @Override
    public boolean save(OrderDetailEntity entity) {
        try (Connection connection = Database.getConnection()) {
            return save(entity, connection);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error saving order detail: " + entity.getOrderId(), e);
            throw new RuntimeException("Failed to save order detail", e);
        }
    }

    @Override
    public boolean save(OrderDetailEntity entity, Connection connection) {
        logger.info("DAO: Saving order detail to DB for order: " + entity.getOrderId() + ", item: " + entity.getItemCode());
        String sql = "INSERT INTO order_details (order_id, item_code, qty, unit_price) VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getOrderId());
            ps.setString(2, entity.getItemCode());
            ps.setInt(3, entity.getQty());
            ps.setDouble(4, entity.getUnitPrice());
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Order detail record created: " + entity.getOrderId() + " - " + entity.getItemCode());
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error saving order detail", e);
            throw new RuntimeException("Failed to save order detail", e);
        }
    }

    @Override
    public boolean update(OrderDetailEntity entity) {
        String sql = "UPDATE order_details SET qty = ?, unit_price = ? WHERE order_id = ? AND item_code = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, entity.getQty());
            ps.setDouble(2, entity.getUnitPrice());
            ps.setString(3, entity.getOrderId());
            ps.setString(4, entity.getItemCode());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update order detail", e);
        }
    }

    @Override
    public boolean delete(String orderId) {
        String sql = "DELETE FROM order_details WHERE order_id = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete order details", e);
        }
    }

    @Override
    public OrderDetailEntity findById(String orderId) {
        String sql = "SELECT order_id, item_code, qty, unit_price FROM order_details WHERE order_id = ? LIMIT 1";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapOrderDetail(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find order detail", e);
        }
    }

    @Override
    public List<OrderDetailEntity> findAll() {
        String sql = "SELECT order_id, item_code, qty, unit_price FROM order_details ORDER BY order_id, item_code";
        List<OrderDetailEntity> details = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                details.add(mapOrderDetail(rs));
            }
            return details;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all order details", e);
        }
    }

    @Override
    public List<OrderDetailEntity> findByOrderId(String orderId) {
        logger.info("DAO: Fetching order details from DB for order: " + orderId);
        String sql = "SELECT order_id, item_code, qty, unit_price FROM order_details WHERE order_id = ? ORDER BY item_code";
        List<OrderDetailEntity> details = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    details.add(mapOrderDetail(rs));
                }
            }
            return details;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find order details", e);
        }
    }

    private OrderDetailEntity mapOrderDetail(ResultSet rs) throws SQLException {
        return new OrderDetailEntity(
                rs.getString("order_id"),
                rs.getString("item_code"),
                rs.getInt("qty"),
                rs.getDouble("unit_price")
        );
    }
}
