package dao;

import entity.CustomerEntity;

import java.sql.Connection;

public interface CustomerDAO extends CrudDAO<CustomerEntity, String> {
    CustomerEntity findById(String id, Connection connection);
}

