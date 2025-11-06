package com.atoll.newlife.atoll.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Trọng Hướng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SiteModel {
    // Name	Longitude	Latitude	Altitude (m)	Comments	Support Height (m)	Support Type	Alias	Max No. of UL CEs
    // Max No. of DL CEs	Max Iub UL Backhaul Throughput (kbps)	Max Iub DL Backhaul Throughput (kbps)	Equipment
    // Max No. of EV-DO CEs per Carrier 	Max Backhaul Throughput (DL) (kbps)
    // Max Backhaul Throughput (UL) (kbps)
    // ProjectName	Province	District	SiteType	Operator	LTE_BW	Technology
    // Cab_Type 2G	Cab_Type 4G	Cab_type_5G	Ma_QH_Du An	Vender	Area	Radio _Type_4G	Radio _Type_5G	MIMO_Layer_4G
    // MIMO_Layer_5G	Config_5G	GhuChu	Active_DSS	Note	Cab_Type 3G	Band_Type	Nhu Cau VNPT-VPS	Chung_Vendor
    // K/c CSHT VNPT-MBF	Phase	VNPT_MA_CSHT	Phase9	Phase9_PO	ThietBi_DuAn	Group_DA_Phase9

    private String name;
    private Float longTiTuDe;
    private Float laTiTuDe;
    private String alTiTuDe;
    private String comment;
    private String supportHeight;
    private String supportType;
    private String alias;
    private String maxNoOfUlCes;
    private String maxNoOfDlCes;
    private String maxIubUlBackHaulThroughput;
    private String maxIubDlBackHaulThroughput;
    private String equipment;
    private String maxBackHaulDlThroughput;
    private String maxBackHaulUlThroughput;
    private String projectName;
    private String province;
    private String district;
    private String siteType;
    private String operator;
    private String lteBw;
    private String technology;
    private String cabType2G;
    private String cabType4G;
    private String cabType5G;
    private String maQHDuAn;
    private String vender;
    private String area;
    private String radioType4G;
    private String radioType5G;
    private String mimoLayer4G;
    private String mimoLayer5G;
    private String config5G;
    private String ghuChu;
    private String activeDss;
    private String note;
    private String cabType3G;
    private String brandType;
    private String nhuCauVnptVps;
    private String chungVender;
    private String kcCshtVnptMbf;
    private String phase9;
    private String phase9Po;
    private String thietBiDuAn;
    private String groupDaPhase9;
}
