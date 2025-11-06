package com.atoll.newlife.atoll.service;

import com.atoll.newlife.atoll.constant.VariableConstant;
import com.atoll.newlife.atoll.dao.CellDao;
import com.atoll.newlife.atoll.dao.SitesDao;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.*;

/**
 * @author Trọng Hướng
 */
public class Main {
    private static CellDao cellDao;
    private static SitesDao sitesDao;
    static {
        try {
            cellDao = CellDao.getInstance();
            sitesDao = SitesDao.getInstance();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Main() throws SQLException {
    }

    public static void main(String[] args) throws SQLException {
        String sitesPath = "D:\\Atoll\\sites.csv";
        String cellsPath = "D:\\Atoll\\cells.csv";
        VariableConstant.MAP_NAME_PATH = "D:\\Atoll\\config\\";
        VariableConstant.SQLITE_PATH = "D:\\Atoll\\database\\atoll.db";
        VariableConstant.XML_STD_FILE_PATH = "D:\\Atoll\\std_file";
        VariableConstant.XML_RESULT_PATH = "D:\\Atoll\\result";
//        importSitesAndCell(sitesPath, cellsPath);
        List<String> sitesName = new ArrayList<>();
        sitesName.add("4G-CMA004M-CMU");
        exportXml(sitesName);
    }

    private static void exportXml(List<String> siteNames) throws SQLException {
        // 1. lấy danh sách các site theo site name
        List<String> rows = new ArrayList<>();
        for(String siteName : siteNames) {
            List<Map<String, Object>> sitesInfo = sitesDao.findByName(siteName);
            for(Map<String, Object> siteInfo : sitesInfo) {
                rows.add(buildRowTag(siteInfo));
            }
        }
        updateXml("\\sites\\sites.xml", rows);
    }

    private static void updateXml(String fileName, List<String> rows) {
        try {
            File xmlFile = new File(VariableConstant.XML_STD_FILE_PATH + fileName);
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            dbFactory.setNamespaceAware(true);
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.parse(xmlFile);

            // tìm node <rs:insert>
            NodeList nList = doc.getElementsByTagName("rs:insert");
            if(nList.getLength() == 0) {
                throw new RuntimeException("Không tìm thấy element <rs:insert> trong file: " + fileName);
            }

            Node insertNode = nList.item(0);

            // xóa toàn bộ các row cũ
            NodeList oldRows = doc.getElementsByTagName("z:row");
            for(int i = 0; i < oldRows.getLength(); i++) {
                Node oldRow = oldRows.item(i);
                oldRow.getParentNode().removeChild(oldRow);
            }

            // thêm mới các row
            for(String row : rows) {
                System.out.println(row);
                String wrappedXml =
                        "<root xmlns:z=\"#RowsetSchema\" " +
                                "      xmlns:rs=\"urn:schemas-microsoft-com:rowset\">" +
                                row +
                                "</root>";
                Document tmpDoc = dBuilder.parse(
                        new InputSource(new StringReader(wrappedXml))
                );
                Node zrow = tmpDoc.getDocumentElement().getFirstChild();
                Node importedRow = doc.importNode(zrow, true);
                insertNode.appendChild(importedRow);
            }

            // xuất file xml mới
            TransformerFactory tf = TransformerFactory.newInstance();
            Transformer transformer = tf.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");

            DOMSource domSource = new DOMSource(doc);
            StreamResult streamResult = new StreamResult(new File(VariableConstant.XML_RESULT_PATH + "/" + fileName));
            transformer.transform(domSource, streamResult);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String buildRowTag(Map<String, Object> data) {
        StringBuilder sb = new StringBuilder();
        sb.append("<z:row ");
        StringBuilder forceNull = new StringBuilder();

        for (Map.Entry<String, Object> e : data.entrySet()) {
            String key = e.getKey();
            Object val = e.getValue();
            if(key.equalsIgnoreCase("id")) continue;
            if (val == null || "".equals(val)) {
                forceNull.append(key).append(" ");
            }
            else {
                String safeVal = escapeXml(val.toString());
                sb.append(key).append("='").append(safeVal).append("' ");
            }
        }
        if(!forceNull.isEmpty()) {
            sb.append("rs:forcenull=' ").append(forceNull.toString().trim()).append(" '");
        }
        sb.append("/>");
        return sb.toString();
    }

    private static void importSitesAndCell(String sitesPath, String cellsPath) {
        try {
            // đọc file để map đúng tên hiển thị trong csv và file config
            // format: tên hiển thị : tên config
            Map<String, String> cellCfg = loadConfig(VariableConstant.MAP_NAME_PATH + "cell_config.csv");
            Map<String, String> siteCfg = loadConfig(VariableConstant.MAP_NAME_PATH + "site_config.csv");
            // Lưu lại vị trí theo tên cột
            Map<String, Long> siteIdByName = new LinkedHashMap<>();
            // ============================= đọc sites =========================================
            List<Map<String, Object>> sites = parseCsv(sitesPath, siteIdByName, siteCfg, "name");
            // thêm site vào db
            System.out.println("================= DANH SÁCH CÁC SITES ==============================");
//            System.out.println(sites);
            sitesDao.insert(sites);
            clear(sites);
            // ============================ đọc cell ============================================
            List<Map<String, Object>> cells = parseCsv(cellsPath,  siteIdByName, cellCfg, "site");
            cellDao.save(cells);
            System.out.println("================= DANH SÁCH CÁC CELLS ===============================");
//            System.out.println(cells);
            clear(cells);
            System.out.println("Import success.");
        }
        catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }

    private static Map<String, String> loadConfig(String path) {
        Map<String, String> map = new LinkedHashMap<>();
        try {
            FileReader fileReader = new FileReader(path);
            CSVReader reader = new CSVReaderBuilder(fileReader)
                                    .withSkipLines(1)
                                    .build();
            String[] line;
            while((line = reader.readNext()) != null) {
                map.put(line[0], line[1]);
            }
            return map;
        }
        catch (IOException e) {
            e.printStackTrace();
        } catch (CsvValidationException e) {
            throw new RuntimeException(e);
        }
        return new LinkedHashMap<>();
    }

    private static List<Map<String, Object>> parseCsv(String path, Map<String, Long> siteIdByName, Map<String, String> config, String key) {
        try (Reader fileReader = new InputStreamReader(new FileInputStream(path), "Cp1252");
             CSVReader reader = new CSVReader(fileReader)) {

            Map<Integer, String> header = new LinkedHashMap<>();
            List<Map<String, Object>> resultsParse = new ArrayList<>();
            String[] line;
            // đọc dòng đầu tiên để xác định đúng thứ tự
            line = reader.readNext();
            if(line == null) {
                System.out.println("Site empty.");
                return new ArrayList<>();
            }

            int nameIndex = -1;
            // đọc header để lấy ra tên của các cột + vị trí
            for(int i = 0; i < line.length; i++) {
                header.put(i, line[i]);
                if(key.equalsIgnoreCase(line[i])) {
                    nameIndex = i;
                }
            }
            if(nameIndex == -1) {
                System.out.println(path + " không tồn tại cột " + key);
                return List.of();
            }
            int cnt = 0;
            while((line = reader.readNext()) != null) {
                cnt ++;
                Map<String, Object> row = new LinkedHashMap<>();
                String siteName = line[nameIndex];
//                if(siteIdByName.containsKey(siteName) && !"site".equalsIgnoreCase(key)) continue;
                // duyệt danh sách các cột trong 1 row
                for (int i = 0; i < line.length; i++) { // danh sách val
                    // header.get(i): tên cột ==> giờ cần map với tên cột trong file config
                    if(!config.containsKey(header.get(i))) {
                        System.out.println(header.get(i) + " không tồn tại trong file config, kiểm tra lại, " + i);
                        continue;
                    }
                    row.put(config.get(header.get(i)), line[i]);
                }
                long siteId = System.nanoTime();
                row.put("id", siteId);
                resultsParse.add(row);
                if(!siteIdByName.containsKey(siteName)) {
                    // lưu lại id của từng site theo tên site
                    siteIdByName.put(siteName, siteId);
                } else if("site".equalsIgnoreCase(key)) {
                    System.out.println("Site id: " + siteIdByName.get(siteName));
                    row.put("site_id", siteIdByName.get(siteName));
                }
            }
            System.out.println(cnt);
            return resultsParse;
        }
        catch(Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void clear(List<Map<String, Object>> buffer) {
        for(Map<String, Object> item : buffer) {
            item.clear();
        }
        buffer.clear();
    }

    private static String escapeXml(String s) {
        return s.replace("&", "&amp;")
                .replace("'", "&apos;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

}
