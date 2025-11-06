package com.atoll.newlife.atoll.dao;

import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Trọng Hướng
 */
public class CellDao extends AbstractDao {
    private static CellDao Instance;
    private CellDao() throws SQLException {}

    public static CellDao getInstance() throws SQLException {
        if (Instance == null) {
            Instance = new CellDao();
        }
        return Instance;
    }

    public void save(List<Map<String, Object>> cells) throws SQLException {
        if(cells.isEmpty()) {
            System.out.println("No cells to insert");
            return;
        }
        // lấy danh sách các key
        Set<String> keySet = cells.get(0).keySet();
        List<String> keys = new ArrayList<>(keySet);
        List<Object[]> params = new ArrayList<>();

        StringBuilder sql = new StringBuilder("INSERT INTO cells (");
        sql.append(String.join(",", keys));
        sql.append(") VALUES (");
        sql.append(keys.stream().map(k -> "?").collect(Collectors.joining(", ")));
        sql.append(");");
        for(Map<String, Object> site : cells) {
            Object[] param = new Object[keys.size()];
            for(int i = 0; i < keys.size(); i++) {
                param[i] = site.get(keys.get(i));
            }
            params.add(param);
        }
        save(sql.toString(), params);
    }

    public List<Map<String, Object>> findBySite(String siteName) throws SQLException {
        String sql = "SELECT * FROM cells WHERE SITE_NAME = ?";
        return query(sql, siteName);
    }
}
