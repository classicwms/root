package com.tekclover.wms.api.enterprise.service.kafka;

import com.tekclover.wms.api.enterprise.model.kafka.DescriptionDTO;
import com.tekclover.wms.api.enterprise.model.kafka.IDescriptionProjection;
import com.tekclover.wms.api.enterprise.transaction.model.warehouse.WarehouseId;
import com.tekclover.wms.api.enterprise.transaction.repository.StagingLineV2Repository;
import com.tekclover.wms.api.enterprise.transaction.repository.WarehouseIdRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Slf4j
public class RedisService {

	@Autowired
	StagingLineV2Repository stagingLineV2Repository;

	@Autowired
	WarehouseIdRepository warehouseIdRepository;

	@Cacheable(value = "statusDescription", key = "#statusId + '_' + #languageId")
	public String getStatusDescription(Long statusId, String languageId) {
		log.info("Fetching status description for statusId: {} and languageId: {} from database", statusId, languageId);
		return stagingLineV2Repository.getStatusDescription(statusId, languageId);
	}

	@Cacheable(
			value = "descriptionCache",
			key = "#companyId + '-' + #languageId + '-' + #plantId + '-' + #warehouseId")
	public DescriptionDTO getDescription(String companyId, String languageId, String plantId, String warehouseId) {

		log.info(" CACHE MISS - Fetching from DB: {}-{}-{}-{}",
				companyId, languageId, plantId, warehouseId);

		IDescriptionProjection p = stagingLineV2Repository.getDescriptionInRedis(companyId, languageId, plantId, warehouseId);
		return new DescriptionDTO(
				p.getCompanyDesc(),
				p.getPlantDesc(),
				p.getWarehouseDesc()
		);
	}

	@Cacheable(value = "warehouseId", key = "#companyCode + '_' + #branchCode")
	public Optional<WarehouseId> getWarehouseId(String companyCode, String branchCode) {
		log.info("Fetching warehouseId for companyCode: {} and branchCode: {} from database", companyCode, branchCode);
		return warehouseIdRepository.findByCompanyCodeIdAndPlantIdAndLanguageIdAndDeletionIndicator(companyCode, branchCode, "EN", 0L);
	}


}