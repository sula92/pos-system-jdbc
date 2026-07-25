package bo;

import dto.ItemDTO;
import java.util.List;

public interface ItemBO extends SuperBO {
    boolean saveItem(ItemDTO dto);
    boolean updateItem(ItemDTO dto);
    boolean deleteItem(String code);
    ItemDTO findItem(String code);
    List<ItemDTO> findAllItems();
}

