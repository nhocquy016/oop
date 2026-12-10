package data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class Balance {
    private final Map<String, List<Row>> tables = new HashMap<>();

    public Balance() {
        for (String name : List.of("players","run","waves","enemies","boss_phases","weapons","melee_weapons",
                "upgrades","pickups")) {
            Path path = Path.of("src", "data", name + ".csv");
            try {
                List<String> lines = Files.readAllLines(path);
                String[] columns = lines.get(0).split(",", -1);
                List<Row> rows = new ArrayList<>();
                for (String line : lines.subList(1, lines.size())) {
                    if (!line.isBlank()) rows.add(new Row(columns, line.split(",", -1)));
                }
                tables.put(name, List.copyOf(rows));
            } catch (IOException ex) {
                throw new IllegalStateException("Cannot read " + path, ex);
            }
        }
    }

    public List<Row> rows(String table) { return tables.get(table); }

    public Row byId(String table, String id) {
        return rows(table).stream().filter(row -> row.get("id").equals(id)).findFirst().orElseThrow();
    }

    public static final class Row {
        private final Map<String,String> fields = new HashMap<>();
        private Row(String[] columns, String[] values) {
            if (columns.length != values.length) throw new IllegalArgumentException("Invalid CSV row");
            for (int i = 0; i < columns.length; i++) fields.put(columns[i], values[i]);
        }
        public String get(String key) { return Objects.requireNonNull(fields.get(key), key); }
        public int integer(String key) { return Integer.parseInt(get(key)); }
        public double number(String key) { return Double.parseDouble(get(key)); }
    }
}
