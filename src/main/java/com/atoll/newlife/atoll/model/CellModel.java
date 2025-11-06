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
public class CellModel {
    // Site	Transmitter	Active	DX (m)	DY (m)	Frequency Band	Antenna	Height (m)	Azimuth (°)	Mechanical Downtilt (°)
    // Main Calculation Radius (m)	Main Propagation Model	Transmission losses (dB)	Reception losses (dB)	Noise Figure (dB)

    private String site;
    private String transmitter;
    private Boolean active;
    private Float dx;
    private Float dy;
    private String frequencyBand;
    private Float antennaHeight;
    private Float azimuth;
    private Float mechanicalDowntilt;
    private Float mainCalculationRadius;
    private String mainPropagationModel;
    private Float transmissionLosses;
    private Float receptionLosses;
    private Float noiseFigure;
    // Comments	TMA Equipment	Feeder Equipment	Transmitter Equipment	Transmission Feeder Length (m)	Reception Feeder Length (m)
    // Miscellaneous Transmission Losses (dB)	Miscellaneous Reception Losses (dB)	Extended Calculation Radius (m)
    // Extended Propagation Model	Main Resolution (m)	Extended Resolution (m)	Additional Electrical Downtilt (°)
    // Shared Antenna	Max Range (m)	Shared pattern	Use Absolute Coordinates	Longitude	Latitude	Transmitter Type
    // Beamforming Model	Number of Transmission Antennas	Number of Reception Antennas	Number of Power Amplifiers (DL)
    // TAC	NR_Pmax (W)	Project_Phase	Antenna manufacturer	CS Control Plane (MSS CP)	CS User Plane (MGW)
    // PS Control Plane (MME/SGSN)	PS User Plane (PGW/GGSN)	LTE_BW	eNodeB ID	eNodeBName	Cell Remote	MimoMode
    // Config_Hardwave	RRU/Radio unit	DistrictCode	LTE_DL_EARFCN	5G_NR_DL_EARFCN	share anten	Note	gNBId
    // Max_Download (Mbps)	Max_Upload (Mbps)	province	NR_ssbFrequency	NR_SSBBeamset	NR_Slot_Config	NR_beamforming setting
    // NR_Special_Slot	Radio Access Technology	Layer	Carrier
    private String comment;
    private String tmaEquipment;
    private String feederEquipment;
    private String transmitterEquipment;
    private Float transmitterFeederLength;
    private Float receptionFeederLength;
    private Float miscellaneousTransmissionLosses;
    private Float miscellaneousReceptionLosses;
    private Float extendCalculationRadius;
}
