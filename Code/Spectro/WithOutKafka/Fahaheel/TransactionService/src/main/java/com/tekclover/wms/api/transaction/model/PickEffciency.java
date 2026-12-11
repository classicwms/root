package com.tekclover.wms.api.transaction.model;


import lombok.Data;

import javax.persistence.Column;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Table;

@Data
@Table(name = "tblpickeffciency")
public class PickEffciency {
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "effciency_id")
    private Long effciencyId;
    @Column(name = "lang_id")
    private String languageId;
    @Column(name = "c_id")
    private String companyCode;
    @Column(name = "plant_id")
    private String plantId;
    @Column(name = "wh_id")
    private String warehouseId;
    @Column(name = "item_code")
    private String itemCode;
    @Column(name = "item_text")
    private String itemDescription;
    @Column(name = "pick_qty")
    private Long pickQty;
    @Column(name = "effciency_time")
    private Long pickEffciencyTime;
    @Column(name = "deletion_indicator")
    private Long deletionIndicator;
}
