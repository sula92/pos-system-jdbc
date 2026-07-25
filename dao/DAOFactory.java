package dao;

import dao.impl.CustomerDAOImpl;
import dao.impl.ItemDAOImpl;
import dao.impl.OrderDAOImpl;
import dao.impl.OrderDetailDAOImpl;

public class DAOFactory {

    private static DAOFactory daoFactory;

    private DAOFactory() {}

    public static DAOFactory getDaoFactory() {
        return (daoFactory == null) ? daoFactory = new DAOFactory() : daoFactory;
    }

    public enum DAOTypes {
        CUSTOMER, ITEM, ORDER, ORDER_DETAIL
    }

    @SuppressWarnings("unchecked")
    public <T extends CrudDAO> T getDAO(DAOTypes type) {
        switch (type) {
            case CUSTOMER:     return (T) new CustomerDAOImpl();
            case ITEM:         return (T) new ItemDAOImpl();
            case ORDER:        return (T) new OrderDAOImpl();
            case ORDER_DETAIL: return (T) new OrderDetailDAOImpl();
            default:           throw new IllegalArgumentException("Unknown DAO type: " + type);
        }
    }
}

