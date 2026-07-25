package bo;

import dto.CustomerDTO;
import java.util.List;

public interface CustomerBO extends SuperBO {
    boolean saveCustomer(CustomerDTO dto);
    boolean updateCustomer(CustomerDTO dto);
    boolean deleteCustomer(String id);
    CustomerDTO findCustomer(String id);
    List<CustomerDTO> findAllCustomers();
}

