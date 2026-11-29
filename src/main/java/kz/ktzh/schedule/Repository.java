package kz.ktzh.schedule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Өз generic класымыз: кез келген Identifiable объектілерінің қоймасы. */
public class Repository<T extends Identifiable<ID>, ID> {
    private final Map<ID, T> items = new LinkedHashMap<>();

    public void add(T item) {
        items.put(item.getId(), item);
    }

    public Optional<T> findById(ID id) {
        return Optional.ofNullable(items.get(id));
    }

    public List<T> findAll() {
        return new ArrayList<>(items.values());
    }

    public List<T> find(Predicate<T> predicate) {
        return items.values().stream().filter(predicate).toList();
    }

    public boolean remove(ID id) {
        return items.remove(id) != null;
    }

    public int size() {
        return items.size();
    }
}
