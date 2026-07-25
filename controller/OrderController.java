package controller;

import bo.BOFactory;
import bo.OrderBO;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import config.HttpServerConfig;
import dto.OrderDTO;
import dto.OrderDetailDTO;
import util.JsonUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class OrderController implements HttpHandler {

    private static final Logger logger = Logger.getLogger(OrderController.class.getName());
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^O\\d{3}$");

    private final OrderBO orderBO =
            BOFactory.getBoFactory().getBO(BOFactory.BOTypes.ORDER);

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (HttpServerConfig.handleOptions(exchange)) return;

        String method = exchange.getRequestMethod().toUpperCase();
        logger.info("Incoming request: " + method + " " + exchange.getRequestURI());

        try {
            switch (method) {
                case "GET":  handleGet(exchange);  break;
                case "POST": handlePost(exchange); break;
                default:
                    logger.warning("Method Not Allowed: " + method);
                    HttpServerConfig.sendResponse(exchange, 405, JsonUtil.error("Method Not Allowed"));
            }
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Internal server error handling request", e);
            HttpServerConfig.sendResponse(exchange, 500, JsonUtil.error("Internal Server Error: " + e.getMessage()));
        }
    }

    // ── GET /order  or  GET /order?id=O001 ───────────────────────────────
    private void handleGet(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        if (query != null && query.startsWith("id=")) {
            String id = query.substring(3);
            logger.info("Searching for order with ID: " + id);
            if (!ORDER_ID_PATTERN.matcher(id).matches()) {
                logger.warning("Invalid order ID format: " + id);
                HttpServerConfig.sendResponse(exchange, 400,
                        JsonUtil.error("Invalid order ID format. Expected format: O followed by 3 digits (e.g. O001)"));
                return;
            }
            OrderDTO dto = orderBO.findOrder(id);
            if (dto == null) {
                logger.info("Order not found: " + id);
                HttpServerConfig.sendResponse(exchange, 404, JsonUtil.error("Order not found"));
            } else {
                HttpServerConfig.sendResponse(exchange, 200, orderToJson(dto));
            }
        } else {
            logger.info("Fetching all orders");
            List<OrderDTO> all = orderBO.findAllOrders();
            HttpServerConfig.sendResponse(exchange, 200, ordersToJsonArray(all));
        }
    }

    // ── POST /order  (orderId auto-generated) ────────────────────────────
    private void handlePost(HttpExchange exchange) throws IOException {
        logger.info("Attempting to place new order");
        String body = readBody(exchange);
        Map<String, Object> map = JsonUtil.fromJson(body);
        OrderDTO dto = mapToDto(map);           // orderId is ignored / empty
        boolean ok = orderBO.placeOrder(dto);   // sets dto.orderId to generated value
        if (ok) {
            logger.info("Order placed successfully with ID: " + dto.getOrderId());
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("message", "Order placed successfully");
            resp.put("orderId", dto.getOrderId());
            HttpServerConfig.sendResponse(exchange, 201, JsonUtil.toJson(resp));
        } else {
            logger.warning("Failed to place order");
            HttpServerConfig.sendResponse(exchange, 400, JsonUtil.error("Failed to place order"));
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    private String readBody(HttpExchange exchange) throws IOException {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), "UTF-8"))) {
            return br.lines().collect(Collectors.joining());
        }
    }

    private OrderDTO mapToDto(Map<String, Object> map) {
        String dateStr    = JsonUtil.getString(map, "date");
        String customerId = JsonUtil.getString(map, "customerId");

        LocalDate date = (dateStr != null && !dateStr.isEmpty())
                ? LocalDate.parse(dateStr)
                : LocalDate.now();

        List<Map<String, Object>> detailMaps = JsonUtil.getList(map, "orderDetails");
        List<OrderDetailDTO> details = new ArrayList<>();
        for (Map<String, Object> dm : detailMaps) {
            details.add(new OrderDetailDTO(
                    null,   // orderId set by BO after generation
                    JsonUtil.getString(dm, "itemCode"),
                    JsonUtil.getInt(dm, "qty"),
                    JsonUtil.getDouble(dm, "unitPrice")
            ));
        }
        // orderId is null here; will be set inside OrderBOImpl.placeOrder()
        return new OrderDTO(null, date, customerId, details);
    }

    private String orderToJson(OrderDTO dto) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("orderId",    dto.getOrderId());
        map.put("date",       dto.getDate() != null ? dto.getDate().toString() : null);
        map.put("customerId", dto.getCustomerId());

        List<Map<String, Object>> detailList = new ArrayList<>();
        if (dto.getOrderDetails() != null) {
            for (OrderDetailDTO d : dto.getOrderDetails()) {
                Map<String, Object> dm = new LinkedHashMap<>();
                dm.put("orderId",   d.getOrderId());
                dm.put("itemCode",  d.getItemCode());
                dm.put("qty",       d.getQty());
                dm.put("unitPrice", d.getUnitPrice());
                detailList.add(dm);
            }
        }
        map.put("orderDetails", detailList);
        return JsonUtil.toJson(map);
    }

    private String ordersToJsonArray(List<OrderDTO> list) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (OrderDTO dto : list) {
            if (!first) sb.append(",");
            first = false;
            sb.append(orderToJson(dto));
        }
        sb.append("]");
        return sb.toString();
    }
}
