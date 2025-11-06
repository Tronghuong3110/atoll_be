package com.atoll.newlife.atoll.dao;

import java.rmi.MarshalledObject;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Trọng Hướng
 */
public class SitesDao extends AbstractDao {
    private static SitesDao instance = null;
    private SitesDao() {}

    public static SitesDao getInstance() {
        if(instance == null) {
            instance = new SitesDao();
        }
        return instance;
    }

    public void insert(List<Map<String, Object>> sites) throws SQLException {
        if(sites.isEmpty()) {
            System.out.println("No sites to insert");
            return;
        }
        // lấy danh sách các key
        Set<String> keySet = sites.get(0).keySet();
        List<String> keys = new ArrayList<>(keySet);
        List<Object[]> params = new ArrayList<>();

        StringBuilder sql = new StringBuilder("INSERT INTO sites (");
        sql.append(String.join(",", keys));
        sql.append(") VALUES (");
        sql.append(keys.stream().map(k -> "?").collect(Collectors.joining(", ")));
        sql.append(");");
        for(Map<String, Object> site : sites) {
            Object[] param = new Object[keys.size()];
            for(int i = 0; i < keys.size(); i++) {
                param[i] = site.get(keys.get(i));
            }
            params.add(param);
        }
        save(sql.toString(), params);
    }

    public List<Map<String, Object>> findByName(String name) throws SQLException {
        String sql = "SELECT * FROM sites WHERE name = ?";
        return query(sql, name);
    }
}
