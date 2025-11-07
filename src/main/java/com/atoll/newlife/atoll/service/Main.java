package com.atoll.newlife.atoll.service;

import com.atoll.newlife.atoll.constant.VariableConstant;
import com.atoll.newlife.atoll.dao.CellDao;
import com.atoll.newlife.atoll.dao.SitesDao;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    public static void main(String[] args) throws SQLException, ParserConfigurationException, IOException, SAXException {
        String sitesPath = "D:\\Atoll\\data_goc\\csv\\sites.csv";
        String cellsPath = "D:\\Atoll\\data_goc\\csv\\cells.csv";
        VariableConstant.MAP_NAME_PATH = "D:\\Atoll\\config\\";
        VariableConstant.SQLITE_PATH = "D:\\Atoll\\database\\atoll.db";
        VariableConstant.XML_STD_FILE_PATH = "D:\\Atoll\\std_file";
        VariableConstant.XML_RESULT_PATH = "D:\\Atoll\\result";
//        importSitesAndCell(sitesPath, cellsPath);
        List<String> siteNames = Arrays.asList(
                "4G-CMA004M-CMU",
                "4G-CMA005M-CMU",
                "4G-CMA010M-CMU",
                "4G-CMA013M-CMU",
                "4G-CMA015M-CMU",
                "4G-CMA017M-CMU",
                "4G-CMA018M-CMU",
                "4G-CMA028M-CMU",
                "4G-CMA033M-CMU",
                "4G-CMA037M-CMU",
                "4G-CMA039M-CMU",
                "4G-CMA044M-CMU",
                "4G-CMA051M-CMU",
                "4G-CMA060M-CMU",
                "4G-CMA078M-CMU"
        );
//        List<String> sitesName = new ArrayList<>();
//        sitesName.add("4G-CMA004M-CMU");
        exportXml(siteNames);
        System.out.println(getAttributeStd());
    }

    private static void exportXml(List<String> siteNames) throws SQLException, ParserConfigurationException, IOException, SAXException {
        long start = System.currentTimeMillis();
        // 1. lấy danh sách các site theo site name
        List<String> rowSites = new ArrayList<>();
        List<String> rowCells = new ArrayList<>();
        int cntCell = 0;
        for(String siteName : siteNames) {
            List<Map<String, Object>> sitesInfo = sitesDao.findByName(siteName);
            for(Map<String, Object> siteInfo : sitesInfo) {
                rowSites.add(buildRowTag(siteInfo));
            }
            // với mỗi site, query list cell theo site name
            List<Map<String, Object>> cellsBySite = cellDao.findBySite(siteName);
//            System.out.println("Số cells: " +cellsBySite.size() + " cho mỗi sites: " + siteName);
            cntCell += cellsBySite.size();
            for(Map<String, Object> cellInfo : cellsBySite) {
                rowCells.add(buildRowTag(cellInfo));
            }
        }
        updateXmlV2("\\sites\\sites.xml", rowSites);
        updateXmlV2("\\cells\\cells.xml", rowCells);
        System.out.println("Tổng số cell: " + cntCell);
        System.out.println("Tổng thời gian thực hiện: " + (System.currentTimeMillis() - start) + " ms");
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
            if(fileName.contains("cells")) fileName = "/cells/xgtransmitters.xml";
            StreamResult streamResult = new StreamResult(new File(VariableConstant.XML_RESULT_PATH + "/" + fileName));
            transformer.transform(domSource, streamResult);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String buildRowTag(Map<String, Object> data) throws ParserConfigurationException, IOException, SAXException {
        StringBuilder sb = new StringBuilder();
        sb.append("<z:row ");
        StringBuilder forceNull = new StringBuilder();
        List<String> attributeNamesStd = getAttributeStd();
        for (String key : attributeNamesStd) {
            Object val = data.get(key);
            if(key.equalsIgnoreCase("id") || key.equalsIgnoreCase("site_id") || key.equalsIgnoreCase("RAT_")
                || key.equalsIgnoreCase("LAYER_") || key.equalsIgnoreCase("CARRIER_")) continue;
            if (val == null || "".equals(val) || val.equals("(none)")) {
                forceNull.append(key).append(" ");
                continue;
            }
            if(key.equalsIgnoreCase("TX_TYPE")) {
                if (val.equals("Intra-network (Server and Interferer)")) val = 0;
                else val = 1;
                sb.append(key).append("='").append(val).append("' ");
            }
            else {
                if(key.equalsIgnoreCase("Longitude") || key.equalsIgnoreCase("Latitude")
                        || key.equalsIgnoreCase("ABS_X") || key.equalsIgnoreCase("ABS_Y")) {
                    val = dmsToDecimal(String.valueOf(val));
                }
                sb.append(key).append("='").append(val).append("' ");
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
                if(line[i].isEmpty() || line[i].isBlank() || line[i].equalsIgnoreCase("null")) continue;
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
            System.out.println(header);
            while((line = reader.readNext()) != null) {
                cnt ++;
                Map<String, Object> row = new LinkedHashMap<>();
                String siteName = line[nameIndex];
//                if(siteIdByName.containsKey(siteName) && !"site".equalsIgnoreCase(key)) continue;
                // duyệt danh sách các cột trong 1 row
//                System.out.println(header);
                for (int i = 0; i < line.length; i++) { // danh sách val
                    // header.get(i): tên cột ==> giờ cần map với tên cột trong file config
                    if(header.get(i) == null || ((header.get(i).isBlank() || header.get(i).isEmpty() || header.get(i).equalsIgnoreCase("null")))) continue;
                    if(!config.containsKey(header.get(i))) {
                        System.out.println(header.get(i) + " không tồn tại trong file config, kiểm tra lại, " + i);
                        continue;
                    }
                    row.put(config.get(header.get(i)), line[i]);
                }
                long siteId = System.nanoTime();
                row.put("id", siteId);
                if(!siteIdByName.containsKey(siteName)) {
                    // lưu lại id của từng site theo tên site
                    siteIdByName.put(siteName, siteId);
                } else if("site".equalsIgnoreCase(key)) {
//                    System.out.println("Site id: " + siteIdByName.get(siteName));
                    long siteIdForCell = siteIdByName.getOrDefault(siteName, -1L);
                    if(siteIdForCell == -1) continue;
                    row.put("site_id", siteIdByName.get(siteName));
                }
                resultsParse.add(row);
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

    public static double dmsToDecimal(String dms) {
        dms = dms.trim();
        boolean negative = dms.endsWith("W") || dms.endsWith("S");
        dms = dms.replaceAll("[^0-9.°'\" ]", "");

        String[] parts = dms.split("[°'\"]+");
        double degrees = Double.parseDouble(parts[0]);
        double minutes = parts.length > 1 ? Double.parseDouble(parts[1]) : 0;
        double seconds = parts.length > 2 ? Double.parseDouble(parts[2]) : 0;

        double decimal = degrees + (minutes / 60.0) + (seconds / 3600.0);
        return negative ? -decimal : decimal;
    }

    private void importDataAtoll() {
        // chạy file vbs thực hiện import xml

    }

    private static List<String> getAttributeStd() throws ParserConfigurationException, IOException, SAXException {
        String element = """
            <z:row SITE_NAME='4G-CMA015M-CMU' TX_ID='4G-CMA015M21-CMU' ACTIVE='True' DX='0' DY='0' FBAND='n3 / E-UTRA 3'
                     HEIGHT='27.5' AZIMUT='340' TILT='0' CALC_RADIUS='15000' PROPAG_MODEL='LTE-A_HCMC_1800_15Hz' TXLOSSES='1.01' RXLOSSES='0.5'
                     NOISE_FIGURE='4' FEEDER_NAME='1/2&#x22; at 1800 MHz' FEEDERLENGTH_DL='6' MISCDLL='0' MISCULL='0' CALC_RESOLUTION='10'
                     REDT='6' MAX_RANGE='3500' USE_ABS_XY='1' ABS_X='105.13871' ABS_Y='9.1854099999999992' TX_TYPE='0' N_TX_ANTENNAS='4'
                     N_RX_ANTENNAS='4' N_TX_PA='1' TAC='6902' LTE_BW='20' LTE_DL_EARFCN='1300' Note='9520' SSBBeamset='1 beam' NR_Special_Slot='6:4:4'
                     rs:forcenull='ANTENNA_NAME COMMENT_ TMA_NAME BTS_NAME FEEDERLENGTH_UL CALC_RADIUS2 PROPAG_MODEL2 CALC_RESOLUTION2 SHAREDMAST SHAREDPATTERN BF_MODEL Pmax Project_Phase Antenna_manufacturer CS_Control_Plane_MSS CS_User_Plane_MGW PS_Control_Plane_MME PS_User_Plane_PGW eNodeB_ID eNodeBName Cell_Remote MimoMode Config_Hardwave RRU_Radio_Unit DistrictCode NR_DL_EARFCN share_anten gNBId Max_Download Max_UpLoad province ssbFrequency Slot_Config Beamformingsetting'/>
        """;
        int start = element.indexOf('<');
        if (start == -1) return Collections.emptyList();
        // tìm bắt đầu sau tên tag
        int tagNameEnd = element.indexOf(' ', start);
        if (tagNameEnd == -1) return Collections.emptyList();
        // tìm phần đóng của start-tag (có thể là ">" hoặc "/>")
        int endTag = element.lastIndexOf('>');
        if (endTag == -1) return Collections.emptyList();
        String inside = element.substring(tagNameEnd + 1, endTag).trim();
        // nếu có "/>" thì sẽ còn dấu "/" cuối cùng — loại bỏ nếu có
        if (inside.endsWith("/")) inside = inside.substring(0, inside.length() - 1).trim();

        List<String> result = new ArrayList<>();

        // regex bắt cặp attribute = '...' hoặc "..."
        Pattern p = Pattern.compile("(\\S+?)\\s*=\\s*('([^']*)'|\"([^\"]*)\")");
        Matcher m = p.matcher(inside);

        while (m.find()) {
            String attrName = m.group(1);
            // nhóm 3 là nội dung trong single-quote, nhóm 4 là double-quote (một trong hai null)
            String rawValue = m.group(3) != null ? m.group(3) : m.group(4);

            if ("rs:forcenull".equals(attrName) || "rs:forcenull".equalsIgnoreCase(attrName)) {
                // tách bằng whitespace và thêm từng token (bỏ token rỗng)
                String[] tokens = rawValue.split("\\s+");
                for (String t : tokens) {
                    if (!t.isBlank()) result.add(t);
                }
            } else {
                // thêm tên attribute (không quan tâm giá trị) — vẫn giữ thứ tự
                result.add(attrName);
            }
        }

        return result;
    }

    private static void updateXmlV2(String fileName, List<String> rows) throws IOException {
        String content = Files.readString(Paths.get(VariableConstant.XML_STD_FILE_PATH + fileName), StandardCharsets.UTF_8);

        int insertPos = content.lastIndexOf("</rs:insert>");
        if (insertPos == -1) {
            throw new IllegalStateException("Không tìm thấy thẻ </rs:insert> trong file XML!");
        }
        StringBuilder toInsert = new StringBuilder();
        for (String row : rows) {
            toInsert.append("\t\t").append(row).append("\n");
        }

        String newContent = content.substring(0, insertPos)
                + toInsert
                + content.substring(insertPos);
        if(fileName.contains("cells")) fileName = "/cells/xgtransmitters.xml";
        Files.writeString(Paths.get(VariableConstant.XML_RESULT_PATH + fileName), newContent, StandardCharsets.UTF_8);
        System.out.println("Thêm thành công " + rows.size() + " dòng <z:row> vào <rs:insert> trong file " + fileName);
    }
}
