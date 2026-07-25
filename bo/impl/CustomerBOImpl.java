package bo.impl;

import bo.CustomerBO;
import dao.CustomerDAO;
import dao.DAOFactory;
import database.Database;
import database.IdGenerator;
import dto.CustomerDTO;
import entity.CustomerEntity;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CustomerBOImpl implements CustomerBO {

    private static final Logger logger = Logger.getLogger(CustomerBOImpl.class.getName());

    private final CustomerDAO customerDAO =
            DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.CUSTOMER);

    @Override
    public boolean saveCustomer(CustomerDTO dto) {
        logger.info("BO: Saving customer: " + dto.getName());
        try (Connection connection = Database.getConnection()) {
            String generatedId = IdGenerator.nextCustomerId(connection);
            dto.setId(generatedId);
            CustomerEntity entity = new CustomerEntity(
                    generatedId, dto.getName(), dto.getAddress(), dto.getEmail());
            boolean result = customerDAO.save(entity);
            if (result) logger.info("BO: Customer saved successfully with ID: " + generatedId);
            return result;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "BO: Failed to save customer", e);
            throw new RuntimeException("Failed to save customer", e);
        }
    }

    @Override
    public boolean updateCustomer(CustomerDTO dto) {
        logger.info("BO: Updating customer: " + dto.getId());
        CustomerEntity entity = new CustomerEntity(
                dto.getId(), dto.getName(), dto.getAddress(), dto.getEmail());
        boolean result = customerDAO.update(entity);
        if (result) logger.info("BO: Customer updated successfully: " + dto.getId());
        else logger.warning("BO: Customer update failed: " + dto.getId());
        return result;
    }

    @Override
    public boolean deleteCustomer(String id) {
        logger.info("BO: Deleting customer: " + id);
        boolean result = customerDAO.delete(id);
        if (result) logger.info("BO: Customer deleted successfully: " + id);
        else logger.warning("BO: Customer delete failed: " + id);
        return result;
    }

    @Override
    public CustomerDTO findCustomer(String id) {
        CustomerEntity entity = customerDAO.findById(id);
        if (entity == null) return null;
        return new CustomerDTO(entity.getId(), entity.getName(), entity.getAddress(), entity.getEmail());
    }

    @Override
    public List<CustomerDTO> findAllCustomers() {
        logger.info("BO: Fetching all customers");
        List<CustomerDTO> dtos = new ArrayList<>();
        for (CustomerEntity entity : customerDAO.findAll()) {
            dtos.add(new CustomerDTO(entity.getId(), entity.getName(), entity.getAddress(), entity.getEmail()));
        }
        return dtos;
    }
}
