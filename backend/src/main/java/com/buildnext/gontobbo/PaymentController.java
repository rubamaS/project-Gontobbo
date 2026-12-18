package com.buildnext.gontobbo;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PaymentController {

    private static String text(Map<String, Object> body, String key) {
        Object v = body.get(key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    // Demo only: no real money moves. It always says the payment worked.
    @PostMapping("/api/pay")
    public Map<String, Object> pay(@RequestBody Map<String, Object> body) {
        String item = text(body, "item");
        String method = text(body, "method");
        if (item.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "item is required");
        }
        if (!(body.get("amount") instanceof Number n) || n.doubleValue() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be a number above 0");
        }
        if (item.length() > 100) {
            item = item.substring(0, 100);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "paid");
        result.put("demo", true);
        result.put("transactionId", "DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        result.put("item", item);
        result.put("amount", n.doubleValue());
        result.put("method", method.isBlank() ? "card" : method);
        result.put("paidAt", Instant.now().toString());
        return result;
    }
}
