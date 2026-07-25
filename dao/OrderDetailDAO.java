package dao;

import entity.OrderDetailEntity;
import java.sql.Connection;
import java.util.List;

public interface OrderDetailDAO extends CrudDAO<OrderDetailEntity, String> {
    List<OrderDetailEntity> findByOrderId(String orderId);
    boolean save(OrderDetailEntity entity, Connection connection);
}

