package pos.service.event;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Observer pattern: services publish "data changed" events, views subscribe.
 *
 * Legacy: every business *Manager held a reference to its Swing
 * AbstractTableModel and called fireTableRowsInserted(...) itself, so the
 * business layer depended on javax.swing. Now services only know this bus.
 */
public final class EventBus {
    @FunctionalInterface
    public interface Listener { void onChange(Topic topic); }

    private final Map<Topic, List<Listener>> listeners = new EnumMap<>(Topic.class);

    public void subscribe(Topic topic, Listener listener) {
        listeners.computeIfAbsent(topic, t -> new ArrayList<>()).add(listener);
    }

    public void publish(Topic topic) {
        listeners.getOrDefault(topic, List.of()).forEach(l -> l.onChange(topic));
    }
}
