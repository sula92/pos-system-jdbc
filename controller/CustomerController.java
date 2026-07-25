package controller;

import bo.BOFactory;
import bo.CustomerBO;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import config.HttpServerConfig;
import dto.CustomerDTO;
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

public class CustomerController implements HttpHandler {

    private static final Logger logger = Logger.getLogger(CustomerController.class.getName());
    // Regular expression to check if Customer ID is valid (e.g. C001)
    private static final Pattern ID_PATTERN = Pattern.compile("^C\\d{3}$");

    private final CustomerBO customerBO =
            BOFactory.getBoFactory().getBO(BOFactory.BOTypes.CUSTOMER);

    /**
     * This method handles all incoming web requests for the /customer endpoint.
     */
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        // Handle CORS (if needed)
        if (HttpServerConfig.handleOptions(exchange)) return;

        // Find out what action the user wants (GET, POST, etc.)
        String method = exchange.getRequestMethod().toUpperCase();
        logger.info("Incoming request: " + method + " " + exchange.getRequestURI());

        try {
            switch (method) {
                case "GET":    handleGet(exchange);    break; // Read data
                case "POST":   handlePost(exchange);   break; // Create new data
                case "PUT":    handlePut(exchange);    break; // Update existing data
                case "DELETE": handleDelete(exchange); break; // Remove data
                default:
                    logger.warning("Method Not Allowed: " + method);
                    HttpServerConfig.sendResponse(exchange, 405, JsonUtil.error("Method Not Allowed"));
            }
        } catch (Exception e) {
            // Log the error and send a 500 error response to the client
            logger.log(Level.SEVERE, "Internal server error handling request", e);
            HttpServerConfig.sendResponse(exchange, 500, JsonUtil.error("Internal Server Error: " + e.getMessage()));
        }
    }

    // Handles fetching one or all customers
    private void handleGet(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        // If a specific ID is provided in the URL (?id=C001)
        if (query != null && query.startsWith("id=")) {
            String id = query.substring(3);
            logger.info("Searching for customer with ID: " + id);
            // Check if the ID matches the format "Cxxx"
            if (!ID_PATTERN.matcher(id).matches()) {
                logger.warning("Invalid customer ID format: " + id);
                HttpServerConfig.sendResponse(exchange, 400,
                        JsonUtil.error("Invalid customer ID format. Expected format: C followed by 3 digits (e.g. C001)"));
                return;
            }
            CustomerDTO dto = customerBO.findCustomer(id);
            if (dto == null) {
                logger.info("Customer not found: " + id);
                HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Customer not found"));
            } else {
                HttpServerConfig.sendResponse(exchange, 200, customerToJson(dto));
            }
        } else {
            // No ID provided, so return all customers
            logger.info("Fetching all customers");
            List<CustomerDTO> all = customerBO.findAllCustomers();
            HttpServerConfig.sendResponse(exchange, 200, customersToJsonArray(all));
        }
    }

    // ── POST /customer  (ID auto-generated) ───────────────────────────────
    private void handlePost(HttpExchange exchange) throws IOException {
        logger.info("Attempting to save new customer");
        String body = readBody(exchange);
        Map<String, Object> map = JsonUtil.fromJson(body);
        CustomerDTO dto = mapToDto(map);                // id field is ignored / empty
        boolean ok = customerBO.saveCustomer(dto);      // sets dto.id to generated value
        if (ok) {
            logger.info("Customer saved successfully with ID: " + dto.getId());
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("message", "Customer saved successfully");
            resp.put("id", dto.getId());
            HttpServerConfig.sendResponse(exchange, 201, JsonUtil.toJson(resp));
        } else {
            logger.warning("Failed to save customer");
            HttpServerConfig.sendResponse(exchange, 400, JsonUtil.error("Failed to save customer"));
        }
    }

    // ── PUT /customer  (ID in body, must match C\d{3}) ────────────────────
    private void handlePut(HttpExchange exchange) throws IOException {
        String body = readBody(exchange);
        Map<String, Object> map = JsonUtil.fromJson(body);
        String id = JsonUtil.getString(map, "id");
        logger.info("Attempting to update customer: " + id);
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            logger.warning("Invalid or missing customer ID for update: " + id);
            HttpServerConfig.sendResponse(exchange, 400,
                    JsonUtil.error("Invalid or missing customer ID. Expected format: C followed by 3 digits (e.g. C001)"));
            return;
        }
        CustomerDTO dto = mapToDto(map);
        boolean ok = customerBO.updateCustomer(dto);
        if (ok) {
            logger.info("Customer updated successfully: " + id);
            HttpServerConfig.sendResponse(exchange, 200, JsonUtil.success("Customer updated successfully"));
        } else {
            logger.warning("Customer not found for update: " + id);
            HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Customer not found"));
        }
    }

    // ── DELETE /customer?id=C001 ───────────────────────────────────────────
    private void handleDelete(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        if (query == null || !query.startsWith("id=")) {
            logger.warning("Delete request missing id parameter");
            HttpServerConfig.sendResponse(exchange, 400, JsonUtil.error("Missing id parameter"));
            return;
        }
        String id = query.substring(3);
        logger.info("Attempting to delete customer: " + id);
        if (!ID_PATTERN.matcher(id).matches()) {
            logger.warning("Invalid customer ID format for delete: " + id);
            HttpServerConfig.sendResponse(exchange, 400,
                    JsonUtil.error("Invalid customer ID format. Expected format: C followed by 3 digits (e.g. C001)"));
            return;
        }
        boolean ok = customerBO.deleteCustomer(id);
        if (ok) {
            logger.info("Customer deleted successfully: " + id);
            HttpServerConfig.sendResponse(exchange, 200, JsonUtil.success("Customer deleted successfully"));
        } else {
            logger.warning("Customer not found for delete: " + id);
            HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Customer not found"));
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    private String readBody(HttpExchange exchange) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), "UTF-8"))) {
            return br.lines().collect(Collectors.joining());
        }
    }

    private CustomerDTO mapToDto(Map<String, Object> map) {
        return new CustomerDTO(
                JsonUtil.getString(map, "id"),       // may be null for POST
                JsonUtil.getString(map, "name"),
                JsonUtil.getString(map, "address"),
                JsonUtil.getString(map, "email")
        );
    }

    private String customerToJson(CustomerDTO dto) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id",      dto.getId());
        map.put("name",    dto.getName());
        map.put("address", dto.getAddress());
        map.put("email",   dto.getEmail());
        return JsonUtil.toJson(map);
    }

    private String customersToJsonArray(List<CustomerDTO> list) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (CustomerDTO dto : list) {
            if (!first) sb.append(",");
            first = false;
            sb.append(customerToJson(dto));
        }
        sb.append("]");
        return sb.toString();
    }
}
