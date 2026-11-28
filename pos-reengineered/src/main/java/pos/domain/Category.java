package pos.domain;

import java.util.Objects;

/** Product category, identified by a 3-letter code (e.g. CLO, MUG). */
public final class Category {
    private final String id;
    private final String name;

    public Category(String id, String name) {
        this.id = Objects.requireNonNull(id).trim().toUpperCase();
        this.name = name == null ? "" : name.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Category c && c.id.equals(id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() { return id + " - " + name; }
}
