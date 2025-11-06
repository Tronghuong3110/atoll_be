package com.atoll.newlife.atoll.dao;

import com.atoll.newlife.atoll.constant.VariableConstant;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Trọng Hướng
 */
public class AbstractDao {
    private static Connection connection = null;

    private Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String url = "jdbc:sqlite:" + VariableConstant.SQLITE_PATH;
            try  {
                connection = DriverManager.getConnection(url);
            }
            catch (Exception e) {
                throw new SQLException("không thể tạo kết nối tới database.");
            }
        }
        return connection;
    }

    private void setParameters(PreparedStatement preparedStatement, Object... parameters) throws SQLException {
        for(int i = 0; i < parameters.length; i++) {
            Object param_i = parameters[i];
            if (param_i instanceof Integer) {
                preparedStatement.setInt(i + 1, (Integer) param_i);
            }
            else if (param_i instanceof String) {
                preparedStatement.setString(i + 1, (String) param_i);
            }
            else if (param_i instanceof Boolean) {
                preparedStatement.setBoolean(i + 1, (Boolean) param_i);
            }
            else if (param_i instanceof Double) {
                preparedStatement.setDouble(i + 1, (Double) param_i);
            }
            else if (param_i instanceof Float) {
                preparedStatement.setFloat(i + 1, (Float) param_i);
            }
            else if (param_i instanceof Long) {
                preparedStatement.setLong(i + 1, (Long) param_i);
            }
        }
    }

    public void save(String sql, List<Object[]> parameters) throws SQLException {
        PreparedStatement preparedStatement = null;
        try {
            Connection conn = getConnection();
            conn.setAutoCommit(false);
            preparedStatement = conn.prepareStatement(sql);
            for(int i = 0; i < parameters.size(); i++) {
                Object[] params_i = parameters.get(i);
                setParameters(preparedStatement, params_i);
                preparedStatement.addBatch();
                // insert 100 row 1 lần
                if((i+1) % 100 == 0) {
                    int[] res = preparedStatement.executeBatch();
                    preparedStatement.clearBatch();
                    System.out.println("Inserted " + res.length + " rows...");
                }
            }
            int[] res = preparedStatement.executeBatch();
            System.out.println("Inserted " + res.length + " rows final...");
            conn.commit();
        }
        catch (SQLException e) {
            throw e;
        }
        finally {
            try {
                if(preparedStatement != null) {
                    preparedStatement.close();
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public List<Map<String, Object>> query(String sql, Object... parameters) {
        List<Map<String, Object>> results = new ArrayList<>();
        PreparedStatement preparedStatement = null;
        ResultSet resultSet = null;
        try {
            Connection connection = getConnection();
            preparedStatement = connection.prepareStatement(sql);
            setParameters(preparedStatement, parameters);
            resultSet = preparedStatement.executeQuery();
            while (resultSet.next()) {
                results.add(mapRsToHashMap(resultSet));
            }
            return results;
        }
        catch (SQLException e) {
            throw new RuntimeException(e);
        }
        finally {
            try {
                if(preparedStatement != null) {
                    preparedStatement.close();
                }
                if(resultSet != null) {
                    resultSet.close();
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private HashMap<String, Object> mapRsToHashMap(ResultSet resultSet) throws SQLException {
        HashMap<String, Object> map = new HashMap<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        int columnCount = metaData.getColumnCount();
        for(int i = 1; i <= columnCount; i++) {
            String columnName = metaData.getColumnLabel(i);
            Object columnValue = resultSet.getObject(i);
            map.put(columnName, columnValue);
        }
        return map;
    }
}
