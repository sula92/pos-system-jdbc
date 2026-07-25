package controller;

import bo.BOFactory;
import bo.ItemBO;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import config.HttpServerConfig;
import dto.ItemDTO;
import util.JsonUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ItemController implements HttpHandler {

    private static final Logger logger = Logger.getLogger(ItemController.class.getName());
    private static final Pattern CODE_PATTERN = Pattern.compile("^I\\d{3}$");

    private final ItemBO itemBO =
            BOFactory.getBoFactory().getBO(BOFactory.BOTypes.ITEM);

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpServerConfig.handleOptions(exchange)) return;

        String method = exchange.getRequestMethod().toUpperCase();
        logger.info("Incoming request: " + method + " " + exchange.getRequestURI());

        try {
            switch (method) {
                case "GET":    handleGet(exchange);    break;
                case "POST":   handlePost(exchange);   break;
                case "PUT":    handlePut(exchange);    break;
                case "DELETE": handleDelete(exchange); break;
                default:
                    logger.warning("Method Not Allowed: " + method);
                    HttpServerConfig.sendResponse(exchange, 405, JsonUtil.error("Method Not Allowed"));
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Internal server error handling request", e);
            HttpServerConfig.sendResponse(exchange, 500, JsonUtil.error("Internal Server Error: " + e.getMessage()));
        }
    }

    // ── GET /item  or  GET /item?code=I001 ───────────────────────────────
    private void handleGet(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        if (query != null && query.startsWith("code=")) {
            String code = query.substring(5);
            logger.info("Searching for item with code: " + code);
            if (!CODE_PATTERN.matcher(code).matches()) {
                logger.warning("Invalid item code format: " + code);
                HttpServerConfig.sendResponse(exchange, 400,
                        JsonUtil.error("Invalid item code format. Expected format: I followed by 3 digits (e.g. I001)"));
                return;
            }
            ItemDTO dto = itemBO.findItem(code);
            if (dto == null) {
                logger.info("Item not found: " + code);
                HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Item not found"));
            } else {
                HttpServerConfig.sendResponse(exchange, 200, itemToJson(dto));
            }
        } else {
            logger.info("Fetching all items");
            List<ItemDTO> all = itemBO.findAllItems();
            HttpServerConfig.sendResponse(exchange, 200, itemsToJsonArray(all));
        }
    }

    // ── POST /item  (code auto-generated) ────────────────────────────────
    private void handlePost(HttpExchange exchange) throws IOException {
        logger.info("Attempting to save new item");
        String body = readBody(exchange);
        Map<String, Object> map = JsonUtil.fromJson(body);
        ItemDTO dto = mapToDto(map);            // code field is ignored / empty
        boolean ok = itemBO.saveItem(dto);      // sets dto.code to generated value
        if (ok) {
            logger.info("Item saved successfully with code: " + dto.getCode());
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("message", "Item saved successfully");
            resp.put("code", dto.getCode());
            HttpServerConfig.sendResponse(exchange, 201, JsonUtil.toJson(resp));
        } else {
            logger.warning("Failed to save item");
            HttpServerConfig.sendResponse(exchange, 400, JsonUtil.error("Failed to save item"));
        }
    }

    // ── PUT /item  (code in body, must match I\d{3}) ──────────────────────
    private void handlePut(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> map = JsonUtil.fromJson(body);
        String code = JsonUtil.getString(map, "code");
        logger.info("Attempting to update item: " + code);
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            logger.warning("Invalid or missing item code for update: " + code);
            HttpServerConfig.sendResponse(exchange, 400,
                    JsonUtil.error("Invalid or missing item code. Expected format: I followed by 3 digits (e.g. I001)"));
            return;
        }
        ItemDTO dto = mapToDto(map);
        boolean ok = itemBO.updateItem(dto);
        if (ok) {
            logger.info("Item updated successfully: " + code);
            HttpServerConfig.sendResponse(exchange, 200, JsonUtil.success("Item updated successfully"));
        } else {
            logger.warning("Item not found for update: " + code);
            HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Item not found"));
        }
    }

    // ── DELETE /item?code=I001 ────────────────────────────────────────────
    private void handleDelete(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        if (query == null || !query.startsWith("code=")) {
            logger.warning("Delete request missing code parameter");
            HttpServerConfig.sendResponse(exchange, 400, JsonUtil.error("Missing code parameter"));
            return;
        }
        String code = query.substring(5);
        logger.info("Attempting to delete item: " + code);
        if (!CODE_PATTERN.matcher(code).matches()) {
            logger.warning("Invalid item code format for delete: " + code);
            HttpServerConfig.sendResponse(exchange, 400,
                    JsonUtil.error("Invalid item code format. Expected format: I followed by 3 digits (e.g. I001)"));
            return;
        }
        boolean ok = itemBO.deleteItem(code);
        if (ok) {
            logger.info("Item deleted successfully: " + code);
            HttpServerConfig.sendResponse(exchange, 200, JsonUtil.success("Item deleted successfully"));
        } else {
            logger.warning("Item not found for delete: " + code);
            HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Item not found"));
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    private String readBody(HttpExchange exchange) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), "UTF-8"))) {
            return br.lines().collect(Collectors.joining());
        }
    }

    private ItemDTO mapToDto(Map<String, Object> map) {
        return new ItemDTO(
                JsonUtil.getString(map, "code"),      // may be null for POST
                JsonUtil.getString(map, "description"),
                JsonUtil.getDouble(map, "unitPrice"),
                JsonUtil.getInt(map, "qtyOnHAnd")
        );
    }

    private String itemToJson(ItemDTO dto) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code",        dto.getCode());
        map.put("description", dto.getDescription());
        map.put("unitPrice",   dto.getUnitPrice());
        map.put("qtyOnHAnd",   dto.getQtyOnHAnd());
        return JsonUtil.toJson(map);
    }

    private String itemsToJsonArray(List<ItemDTO> list) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (ItemDTO dto : list) {
            if (!first) sb.append(",");
            first = false;
            sb.append(itemToJson(dto));
        }
        sb.append("]");
        return sb.toString();
    }
}
