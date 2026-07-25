package dao;

import entity.ItemEntity;

import java.sql.Connection;

public interface ItemDAO extends CrudDAO<ItemEntity, String> {
    ItemEntity findById(String code, Connection connection);
    boolean update(ItemEntity entity, Connection connection);
}

