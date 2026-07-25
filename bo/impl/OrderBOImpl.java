package bo.impl;

import bo.OrderBO;
import dao.CustomerDAO;
import dao.DAOFactory;
import dao.ItemDAO;
import dao.OrderDAO;
import dao.OrderDetailDAO;
import database.Database;
import database.IdGenerator;
import dto.OrderDTO;
import dto.OrderDetailDTO;
import entity.CustomerEntity;
import entity.ItemEntity;
import entity.OrderDetailEntity;
import entity.OrderEntity;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class OrderBOImpl implements OrderBO {

    private static final Logger logger = Logger.getLogger(OrderBOImpl.class.getName());

    // Dependencies (DAO objects) are initialized via a Factory
    private final OrderDAO orderDAO =
            DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.ORDER);
    private final OrderDetailDAO orderDetailDAO =
            DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.ORDER_DETAIL);
    private final ItemDAO itemDAO =
            DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.ITEM);
    private final CustomerDAO customerDAO =
            DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.CUSTOMER);

    /**
     * This is an ACID transaction.
     * All steps (saving order, updating stock, saving details) must succeed,
     * or everything will be rolled back to keep data consistent.
     */
    @Override
    public boolean placeOrder(OrderDTO dto) {
        logger.info("BO: Attempting to place order for customer: " + (dto != null ? dto.getCustomerId() : "null"));
        try (Connection connection = Database.getConnection()) {
            try {
                // START TRANSACTION: Don't save changes to the DB automatically yet
                connection.setAutoCommit(false);
                logger.info("BO: Transaction started");

                // 1. Basic check to see if the order data is valid
                if (!isValidOrderRequest(dto)) {
                    logger.warning("BO: Invalid order request");
                    connection.rollback();
                    return false;
                }

                // 2. Make sure the customer actually exists
                CustomerEntity customer = customerDAO.findById(dto.getCustomerId(), connection);
                if (customer == null) {
                    logger.warning("BO: Customer not found: " + dto.getCustomerId());
                    connection.rollback();
                    return false;
                }

                // 3. Pre-check: Are all items available and in stock?
                Map<String, ItemEntity> itemCache = new HashMap<>();
                for (OrderDetailDTO detail : dto.getOrderDetails()) {
                    if (!isValidOrderDetail(detail)) {
                        logger.warning("BO: Invalid order detail for item: " + detail.getItemCode());
                        connection.rollback();
                        return false;
                    }

                    ItemEntity item = itemDAO.findById(detail.getItemCode(), connection);
                    if (item == null) {
                        logger.warning("BO: Item not found: " + detail.getItemCode());
                        connection.rollback();
                        return false;
                    }
                    if (item.getQtyOnHAnd() < detail.getQty()) {
                        logger.warning("BO: Insufficient stock for item: " + detail.getItemCode());
                        connection.rollback();
                        return false;
                    }
                    itemCache.put(detail.getItemCode(), item);
                }

                // 4. Generate a new Order ID (e.g. O001, O002) using DB sequence
                String generatedOrderId = IdGenerator.nextOrderId(connection);
                dto.setOrderId(generatedOrderId);
                logger.info("BO: Generated order ID: " + generatedOrderId);

                // 5. Save the main Order record
                OrderEntity orderEntity = new OrderEntity(
                        generatedOrderId,
                        dto.getDate(),
                        dto.getCustomerId()
                );
                if (!orderDAO.save(orderEntity, connection)) {
                    logger.warning("BO: Failed to save order entity");
                    connection.rollback();
                    return false;
                }

                // 6. Process each item in the order
                for (OrderDetailDTO detail : dto.getOrderDetails()) {
                    detail.setOrderId(generatedOrderId);

                    // 6a. Save the Order Detail record
                    OrderDetailEntity detailEntity = new OrderDetailEntity(
                            generatedOrderId,
                            detail.getItemCode(),
                            detail.getQty(),
                            detail.getUnitPrice()
                    );
                    if (!orderDetailDAO.save(detailEntity, connection)) {
                        logger.warning("BO: Failed to save order detail for item: " + detail.getItemCode());
                        connection.rollback();
                        return false;
                    }

                    // 6b. Deduct stock from the Item table
                    ItemEntity item = itemCache.get(detail.getItemCode());
                    item.setQtyOnHAnd(item.getQtyOnHAnd() - detail.getQty());
                    if (!itemDAO.update(item, connection)) {
                        logger.warning("BO: Failed to update item stock for: " + detail.getItemCode());
                        connection.rollback();
                        return false;
                    }
                }

                // FINISH TRANSACTION: If we got here, everything worked. Save for real!
                connection.commit();
                logger.info("BO: Transaction committed successfully for order: " + generatedOrderId);
                return true;
            } catch (Exception e) {
                // FAILURE: Something went wrong, undo all changes made in this session
                logger.log(Level.SEVERE, "BO: Transaction failed, rolling back", e);
                connection.rollback();
                throw e;
            } finally {
                // Restore default behavior
                connection.setAutoCommit(true);
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "BO: Failed to place order", e);
            throw new RuntimeException("Failed to place order", e);
        }
    }

    @Override
    public OrderDTO findOrder(String id) {
        OrderEntity orderEntity = orderDAO.findById(id);
        if (orderEntity == null) return null;

        List<OrderDetailEntity> detailEntities = orderDetailDAO.findByOrderId(id);
        List<OrderDetailDTO> detailDTOs = new ArrayList<>();
        for (OrderDetailEntity d : detailEntities) {
            detailDTOs.add(new OrderDetailDTO(d.getOrderId(), d.getItemCode(), d.getQty(), d.getUnitPrice()));
        }
        return new OrderDTO(orderEntity.getOrderId(), orderEntity.getDate(), orderEntity.getCustomerId(), detailDTOs);
    }

    @Override
    public List<OrderDTO> findAllOrders() {
        List<OrderDTO> dtos = new ArrayList<>();
        for (OrderEntity orderEntity : orderDAO.findAll()) {
            List<OrderDetailEntity> detailEntities = orderDetailDAO.findByOrderId(orderEntity.getOrderId());
            List<OrderDetailDTO> detailDTOs = new ArrayList<>();
            for (OrderDetailEntity d : detailEntities) {
                detailDTOs.add(new OrderDetailDTO(d.getOrderId(), d.getItemCode(), d.getQty(), d.getUnitPrice()));
            }
            dtos.add(new OrderDTO(orderEntity.getOrderId(), orderEntity.getDate(), orderEntity.getCustomerId(), detailDTOs));
        }
        return dtos;
    }

    private boolean isValidOrderRequest(OrderDTO dto) {
        return dto != null
                && dto.getDate() != null
                && dto.getCustomerId() != null
                && !dto.getCustomerId().isEmpty()
                && dto.getOrderDetails() != null
                && !dto.getOrderDetails().isEmpty();
    }

    private boolean isValidOrderDetail(OrderDetailDTO detail) {
        return detail != null
                && detail.getItemCode() != null
                && !detail.getItemCode().isEmpty()
                && detail.getQty() > 0
                && detail.getUnitPrice() >= 0;
    }
}
