package bo.impl;

import bo.ItemBO;
import dao.DAOFactory;
import dao.ItemDAO;
import database.Database;
import database.IdGenerator;
import dto.ItemDTO;
import entity.ItemEntity;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ItemBOImpl implements ItemBO {

    private static final Logger logger = Logger.getLogger(ItemBOImpl.class.getName());

    private final ItemDAO itemDAO =
            DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.ITEM);

    @Override
    public boolean saveItem(ItemDTO dto) {
        logger.info("BO: Saving item: " + dto.getDescription());
        try (Connection connection = Database.getConnection()) {
            String generatedCode = IdGenerator.nextItemCode(connection);
            dto.setCode(generatedCode);
            ItemEntity entity = new ItemEntity(
                    generatedCode, dto.getDescription(), dto.getUnitPrice(), dto.getQtyOnHAnd());
            boolean result = itemDAO.save(entity);
            if (result) logger.info("BO: Item saved successfully with code: " + generatedCode);
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "BO: Failed to save item", e);
            throw new RuntimeException("Failed to save item", e);
        }
    }

    @Override
    public boolean updateItem(ItemDTO dto) {
        logger.info("BO: Updating item: " + dto.getCode());
        ItemEntity entity = new ItemEntity(
                dto.getCode(), dto.getDescription(), dto.getUnitPrice(), dto.getQtyOnHAnd());
        boolean result = itemDAO.update(entity);
        if (result) logger.info("BO: Item updated successfully: " + dto.getCode());
        else logger.warning("BO: Item update failed: " + dto.getCode());
        return result;
    }

    @Override
    public boolean deleteItem(String code) {
        logger.info("BO: Deleting item: " + code);
        boolean result = itemDAO.delete(code);
        if (result) logger.info("BO: Item deleted successfully: " + code);
        else logger.warning("BO: Item delete failed: " + code);
        return result;
    }

    @Override
    public ItemDTO findItem(String code) {
        ItemEntity entity = itemDAO.findById(code);
        if (entity == null) return null;
        return new ItemDTO(entity.getCode(), entity.getDescription(), entity.getUnitPrice(), entity.getQtyOnHAnd());
    }

    @Override
    public List<ItemDTO> findAllItems() {
        logger.info("BO: Fetching all items");
        List<ItemDTO> dtos = new ArrayList<>();
        for (ItemEntity entity : itemDAO.findAll()) {
            dtos.add(new ItemDTO(entity.getCode(), entity.getDescription(), entity.getUnitPrice(), entity.getQtyOnHAnd()));
        }
        return dtos;
    }
}
