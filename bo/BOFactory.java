package bo;

import bo.impl.CustomerBOImpl;
import bo.impl.ItemBOImpl;
import bo.impl.OrderBOImpl;

public class BOFactory {

    private static BOFactory boFactory;

    private BOFactory() {}

    public static BOFactory getBoFactory() {
        return (boFactory == null) ? boFactory = new BOFactory() : boFactory;
    }

    public enum BOTypes {
        CUSTOMER, ITEM, ORDER
    }

    @SuppressWarnings("unchecked")
    public <T extends SuperBO> T getBO(BOTypes type) {
        switch (type) {
            case CUSTOMER: return (T) new CustomerBOImpl();
            case ITEM:     return (T) new ItemBOImpl();
            case ORDER:    return (T) new OrderBOImpl();
            default:       throw new IllegalArgumentException("Unknown BO type: " + type);
        }
    }
}

