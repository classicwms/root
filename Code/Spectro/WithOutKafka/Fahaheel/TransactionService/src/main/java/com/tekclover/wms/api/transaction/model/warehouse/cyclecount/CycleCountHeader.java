package com.tekclover.wms.api.transaction.model.warehouse.cyclecount;

import lombok.Data;

import javax.persistence.*;
import java.util.Date;
import java.util.Set;

@Entity
@Data
@Table(name = "tblcyclecountheader")
public class CycleCountHeader {

    @Id
    @Column(name = "order_id",nullable = false)
    private String orderId;

    @Column(name = "company_code")
    private String companyCode;
    @Column(name = "cycle_count_no")
    private String cycleCountNo;
    @Column(name = "branch_code")
    private String branchCode;
    @Column(name = "branch_name")
    private String branchName;
    @Column(name = "cycle_count_creation_date")
    private Date cycleCountCreationDate;
    @Column(name = "is_new")
    private String isNew;
    @Column(name = "order_processed_on")
    private Date orderProcessedOn;
    @Column(name = "order_received_on")
    private Date orderReceivedOn;
    @Column(name = "processed_status_id")
    private Long processedStatusId;

    //MiddleWare Fields
    @Column(name = "middleware_id")
    private Long middlewareId;
    @Column(name = "middleware_table")
    private String middlewareTable;
    @Column(name = "is_completed")
    private String isCompleted;
    @Column(name = "is_cancelled")
    private String isCancelled;
    @Column(name = "stock_count_type")
    private String stockCountType;
    @Column(name = "updated_on")
    private Date updatedOn;


    @OneToMany(cascade = CascadeType.ALL,mappedBy = "orderId",fetch = FetchType.EAGER)
    private Set<CycleCountLine> lines;

}
