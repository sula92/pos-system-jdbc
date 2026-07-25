package dao;

import entity.OrderEntity;

import java.sql.Connection;

public interface OrderDAO extends CrudDAO<OrderEntity, String> {
    boolean save(OrderEntity entity, Connection connection);
}

