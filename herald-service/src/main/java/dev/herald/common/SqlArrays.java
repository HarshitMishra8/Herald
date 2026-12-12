package dev.herald.common;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public final class SqlArrays {

    private SqlArrays() {
    }

    public static List<String> strings(ResultSet rs, String column) throws SQLException {
        Array array = rs.getArray(column);
        if (array == null) {
            return List.of();
        }
        return Arrays.asList((String[]) array.getArray());
    }

    public static <E extends Enum<E>> List<E> enums(ResultSet rs, String column, Class<E> type) throws SQLException {
        return strings(rs, column).stream().map(s -> Enum.valueOf(type, s)).toList();
    }

    public static String[] toArray(List<? extends Object> values) {
        return values.stream().map(String::valueOf).toArray(String[]::new);
    }
}
