package com.tekclover.wms.api.transaction.repository;


import com.tekclover.wms.api.transaction.model.warehouse.cyclecount.CycleCountHeader;
import lombok.Data;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Repository
@Transactional
public interface CycleCountHeaderRepository extends JpaRepository<CycleCountHeader,String> {
    List<CycleCountHeader> findTopByProcessedStatusIdOrderByOrderReceivedOn(long l);
    List<CycleCountHeader> findTopByProcessedStatusIdAndStockCountTypeOrderByOrderReceivedOn(long l, String stockCountType);

    CycleCountHeader findByCycleCountNo(String cycleCountNo);

    @Modifying
    @Query(value = "update tblcyclecountheader set processed_status_id = :statusId, order_processed_on = :updatedOn where cycle_count_no = :cycleCountNo", nativeQuery = true)
    public int updateProcessedStatusByCycleCountNo(String cycleCountNo, long statusId, Date updatedOn);
}
