package bo;

import dto.OrderDTO;
import java.util.List;

public interface OrderBO extends SuperBO {
    boolean placeOrder(OrderDTO dto);
    OrderDTO findOrder(String id);
    List<OrderDTO> findAllOrders();
}

