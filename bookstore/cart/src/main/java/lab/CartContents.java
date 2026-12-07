package lab;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

final class CartContents {
    private final Map<String, Integer> items = new LinkedHashMap<>();

    boolean add(String id) {
        int quantity = items.getOrDefault(id, 0);
        if (quantity >= 99 || (quantity == 0 && items.size() >= 5)) return false;
        items.put(id, quantity + 1);
        return true;
    }

    void decrease(String id) {
        items.computeIfPresent(id, (key, quantity) -> quantity == 1 ? null : quantity - 1);
    }

    void remove(String id) {
        items.remove(id);
    }

    String snapshot() {
        return items.entrySet().stream()
                .map(item -> item.getKey() + "=" + item.getValue())
                .collect(Collectors.joining("\n"));
    }

    boolean checkout(String ordered) {
        if (ordered.isEmpty() || !ordered.equals(snapshot())) return false;
        items.clear();
        return true;
    }
}
