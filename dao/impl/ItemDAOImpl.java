package dao.impl;

import dao.ItemDAO;
import database.Database;
import entity.ItemEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ItemDAOImpl implements ItemDAO {

    private static final Logger logger = Logger.getLogger(ItemDAOImpl.class.getName());

    @Override
    public boolean save(ItemEntity entity) {
        logger.info("DAO: Saving item to DB: " + entity.getCode());
        String sql = "INSERT INTO items (code, description, unit_price, qty_on_hand) VALUES (?, ?, ?, ?)";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getCode());
            ps.setString(2, entity.getDescription());
            ps.setDouble(3, entity.getUnitPrice());
            ps.setInt(4, entity.getQtyOnHAnd());
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Item record created: " + entity.getCode());
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error saving item: " + entity.getCode(), e);
            throw new RuntimeException("Failed to save item", e);
        }
    }

    @Override
    public boolean update(ItemEntity entity) {
        try (Connection connection = Database.getConnection()) {
            return update(entity, connection);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error updating item: " + entity.getCode(), e);
            throw new RuntimeException("Failed to update item", e);
        }
    }

    @Override
    public boolean update(ItemEntity entity, Connection connection) {
        logger.info("DAO: Updating item in DB: " + entity.getCode());
        String sql = "UPDATE items SET description = ?, unit_price = ?, qty_on_hand = ? WHERE code = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getDescription());
            ps.setDouble(2, entity.getUnitPrice());
            ps.setInt(3, entity.getQtyOnHAnd());
            ps.setString(4, entity.getCode());
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Item record updated: " + entity.getCode());
            else logger.warning("DAO: No item record found to update: " + entity.getCode());
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error updating item: " + entity.getCode(), e);
            throw new RuntimeException("Failed to update item", e);
        }
    }

    @Override
    public boolean delete(String code) {
        logger.info("DAO: Deleting item from DB: " + code);
        String sql = "DELETE FROM items WHERE code = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, code);
            boolean result = ps.executeUpdate() > 0;
            if (result) logger.info("DAO: Item record deleted: " + code);
            else logger.warning("DAO: No item record found to delete: " + code);
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "DAO: SQL error deleting item: " + code, e);
            throw new RuntimeException("Failed to delete item", e);
        }
    }

    @Override
    public ItemEntity findById(String code) {
        try (Connection connection = Database.getConnection()) {
            return findById(code, connection);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find item", e);
        }
    }

    @Override
    public ItemEntity findById(String code, Connection connection) {
        String sql = "SELECT code, description, unit_price, qty_on_hand FROM items WHERE code = ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapItem(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find item", e);
        }
    }

    @Override
    public List<ItemEntity> findAll() {
        logger.info("DAO: Fetching all item records from DB");
        String sql = "SELECT code, description, unit_price, qty_on_hand FROM items ORDER BY code";
        List<ItemEntity> items = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(mapItem(rs));
            }
            return items;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all items", e);
        }
    }

    private ItemEntity mapItem(ResultSet rs) throws SQLException {
        return new ItemEntity(
                rs.getString("code"),
                rs.getString("description"),
                rs.getDouble("unit_price"),
                rs.getInt("qty_on_hand")
        );
    }
}
