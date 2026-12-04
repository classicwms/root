package com.tekclover.wms.core.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tekclover.wms.core.config.PropertiesConfig;
import com.tekclover.wms.core.exception.BadRequestException;
import com.tekclover.wms.core.model.auth.AuthToken;
import com.tekclover.wms.core.model.dto.Error;
import com.tekclover.wms.core.model.transaction.*;

import com.tekclover.wms.core.model.warehouse.inbound.WarehouseApiResponse;
import com.tekclover.wms.core.model.warehouse.inbound.almailem.*;
import com.tekclover.wms.core.model.warehouse.inbound.walkaroo.ReversalV3;
import com.tekclover.wms.core.model.warehouse.outbound.almailem.*;
import com.tekclover.wms.core.model.warehouse.outbound.walkaroo.DeliveryConfirmationSAP;
import com.tekclover.wms.core.model.warehouse.outbound.walkaroo.DeliveryConfirmationV3;

import com.tekclover.wms.core.util.CommonUtils;
import com.tekclover.wms.core.util.DateUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.xml.bind.ValidationException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.apache.http.client.utils.DateUtils.parseDate;

@Slf4j
@Service
public class FileStorageService {

	@Autowired
	PropertiesConfig propertiesConfig;

	@Autowired
	AuthTokenService authTokenService;

	@Autowired
	ExcelDataProcessService excelDataProcessService;

	@Autowired
	OrderPreparationService orderPreparationService;

	//-----------------------------------------------------------------------------------
	@Autowired
	OutboundTransactionService outboundTransactionService;

	@Autowired
	InboundTransactionService inboundTransactionService;



	//-----------------------------------------------------------------------------------

	private Path fileStorageLocation = null;
	private static final String UOM = "EACH";

	private String getInboundTransactionAuthToken() {
		return authTokenService.getInboundTransactionServiceAuthToken().getAccess_token();
	}
	private String getOutboundTransactionAuthToken() {
		return authTokenService.getOutboundTransactionServiceAuthToken().getAccess_token();
	}

	private RestTemplate getRestTemplate() {
		RestTemplate restTemplate = new RestTemplate();
		return restTemplate;
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> storeFile(MultipartFile file) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return Collections.singletonMap("message", "File uploaded successfully!");
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> processSOOrders(MultipartFile file) throws Exception {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next();            // Get the first key
			List<List<String>> allRowsList = result.get(fileName);            // Get the value for that key
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<ShipmentOrderV2> shipmentOrders = orderPreparationService.prepSOData(allRowsList);
				log.info("shipmentOrders : " + shipmentOrders);
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getOutboundTransactionAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.postShipmentOrderV2(shipmentOrders, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

//	/**
//	 * @param file
//	 * @return
//	 */
//	public Map<String, String> processSalesOrders(MultipartFile file) {
//			try {
//            Map<String, List<List<String>>> result = storeTheFile(file);
//            String fileName = result.keySet().iterator().next(); 			// Get the first key
//            List<List<String>> allRowsList = result.get(fileName); 			// Get the value for that key
//			if(allRowsList != null && !allRowsList.isEmpty()) {
//                List<SalesOrderV2> salesOrders = orderPreparationService.prepSalesOrderData(allRowsList);
//				log.info("salesOrders : " + salesOrders);
//				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
//				String authToken = getOutboundTransactionAuthToken();
//				dbWarehouseApiResponse = outboundTransactionService.postSalesOrderV2(salesOrders, authToken);
//
//				if (dbWarehouseApiResponse != null) {
//                    return uploadSuccessMessage(fileName);
//				}
//			}
//        } catch (Exception ex) {
//			ex.printStackTrace();
//            throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
//		}
//		return null;
//	}

	/**
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param file
	 * @return
	 */
	public Map<String, String> processSalesOrders(String companyCodeId, String plantId, String languageId,
												  String warehouseId, String loginUserId, MultipartFile file) throws Exception {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next(); 			// Get the first key
			List<List<String>> allRowsList = result.get(fileName); 			// Get the value for that key
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<SalesOrderV2> salesOrders = orderPreparationService.prepSalesOrderData(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("salesOrders : " + salesOrders);
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getOutboundTransactionAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.postSalesOrderV2(salesOrders, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param loginUserId
	 * @param file
	 * @return
	 */
	public Map<String, String> processSalesOrdersV3(String companyCodeId, String plantId, String languageId,
													String warehouseId, String loginUserId, MultipartFile file) throws Exception {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next(); 			// Get the first key
			List<List<String>> allRowsList = result.get(fileName); 			// Get the value for that key
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<SalesOrderV2> salesOrders = orderPreparationService.prepSalesOrderDataV3(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("salesOrders : " + salesOrders);
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getOutboundTransactionAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.postSalesOrderV2(salesOrders, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

	/**
	 * -----------------------------Walkaroo changes--------------------------------------------------------------------
	 *
	 * @param file
	 * @return
	 */
	public Map<String, String> processDeliveryConfirmationV3 (String companyCodeId, String plantId, String languageId,
															  String warehouseId, String loginUserId, MultipartFile file) {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next();            // Get the first key
			List<List<String>> allRowsList = result.get(fileName);            // Get the value for that key
			if (allRowsList != null && !allRowsList.isEmpty()) {
				DeliveryConfirmationV3 deliveryLines = orderPreparationService.prepDeliveryConfirmationV3(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("deliveryLines : " + deliveryLines);
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getOutboundTransactionAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.postDeliveryConfirmationV3 (deliveryLines, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

	/**
	 *
	 * @param deliveryConfirmationSAPList
	 * @return
	 */
	public WarehouseApiResponse processDeliveryConfirmationV3(List<DeliveryConfirmationSAP> deliveryConfirmationSAPList) {
		try {
			log.info("Delivery Confimation Input's Value : " + deliveryConfirmationSAPList);
//			DeliveryConfirmationV3 deliveryLines = orderPreparationService.prepDeliveryConfirmationV3(deliveryConfirmationSAPList);
//			log.info("deliveryLines : " + deliveryLines);
			WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
			String authToken = getOutboundTransactionAuthToken();
			dbWarehouseApiResponse = outboundTransactionService.postDeliveryConfirmationV4(deliveryConfirmationSAPList, authToken);
			return dbWarehouseApiResponse;
		} catch (Exception e) {
			throw e;
		}
	}

	/**
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param loginUserId
	 * @param file
	 * @return
	 */
	public Map<String, String> postInboundReversalUploadV3(String companyCodeId, String plantId, String languageId,
														   String warehouseId, String loginUserId, MultipartFile file) {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next();            // Get the first key
			List<List<String>> allRowsList = result.get(fileName);            // Get the value for that key
			if (allRowsList != null && !allRowsList.isEmpty()) {
				ReversalV3 reversal = orderPreparationService.prepareReversalV3(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("InboundReversal : " + reversal);
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getInboundTransactionAuthToken();
				dbWarehouseApiResponse = inboundTransactionService.postInboundReversalUploadV3(reversal, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param loginUserId
	 * @param file
	 * @return
	 */
	public Map<String, String> postOutboundReversalUploadV3(String companyCodeId, String plantId, String languageId,
															String warehouseId, String loginUserId, MultipartFile file) {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next();                // Get the first key
			List<List<String>> allRowsList = result.get(fileName);              // Get the value for that key
			if (allRowsList != null && !allRowsList.isEmpty()) {
				ReversalV3 reversal = orderPreparationService.prepareReversalV3(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("InboundReversal : " + reversal);
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getOutboundTransactionAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.postOutboundReversalUploadV3(reversal, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (Exception ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param location
	 * @param file
	 * @return
	 * @throws Exception
	 * @throws BadRequestException
	 */
	public Map<String, String> storingFile(String location, MultipartFile file) throws Exception {

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);

		String locationPath = null;
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			if (location != null && location.toLowerCase().startsWith("document")) {
				if (location.indexOf('/') > 0) {
					locationPath = propertiesConfig.getDocStorageBasePath() + "/" + location;
				} else {
					// Document template
					locationPath = propertiesConfig.getDocStorageBasePath() + propertiesConfig.getDocStorageDocumentPath();
				}
			}

			log.info("locationPath : " + locationPath);

			if(locationPath != null) {
				this.fileStorageLocation = Paths.get(locationPath).toAbsolutePath().normalize();
				log.info("fileStorageLocation--------> " + fileStorageLocation);

				if (!Files.exists(fileStorageLocation)) {
					try {
						Files.createDirectories(this.fileStorageLocation);
					} catch (Exception ex) {
						ex.printStackTrace();
						throw new BadRequestException("Could not create the directory where the uploaded files will be stored.");
					}
				}

				// Copy file to the target location (Replacing existing file with the same name)
				Path targetLocation = this.fileStorageLocation.resolve(fileName);
				Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			}
			Map<String, String> mapFileProps = new HashMap<>();
			mapFileProps.put("file", fileName);
			mapFileProps.put("location", location);
			mapFileProps.put("status", "UPLOADED");
			return mapFileProps;
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 * @throws BadRequestException
	 */
	private List<List<String>> readExcelData(File file) {
		try {
			Workbook workbook = new XSSFWorkbook(file);
			workbook.setMissingCellPolicy(Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
			org.apache.poi.ss.usermodel.Sheet sheet = workbook.getSheetAt(0);

			List<List<String>> allRowsList = new ArrayList<>();
			DataFormatter fmt = new DataFormatter();
			for (int rn=sheet.getFirstRowNum(); rn<=sheet.getLastRowNum(); rn++) {
				List<String> listUploadData = new ArrayList<>();
				Row row = sheet.getRow(rn);
				log.info("Row:  "+ row.getRowNum());
				if (row == null) {
					// There is no data in this row, handle as needed
				} else if (row.getRowNum() != 0) {
					for (int cn = 0; cn <= row.getLastCellNum(); cn ++) {
						Cell cell = row.getCell(cn);
						if (cell == null) {
							log.info("cell empty: " + cell);
							listUploadData.add("");
						} else {
							String cellStr = fmt.formatCellValue(cell);
							log.info("cellStr: " + cellStr);
							listUploadData.add(cellStr);
						}
					}
					allRowsList.add(listUploadData);
				}
			}

//			Iterator<Row> iterator = sheet.iterator();
//			List<List<String>> allRowsList = new ArrayList<>();
//			while (iterator.hasNext()) {
//				Row currentRow = iterator.next();
//				Iterator<Cell> cellIterator = currentRow.iterator();
//
//				// Moving to data row instead of header row
//				currentRow = iterator.next();
//				cellIterator = currentRow.iterator();
//
//				List<String> listUploadData = new ArrayList<String>();
//				while (cellIterator.hasNext()) {
//					Cell currentCell = cellIterator.next();
//					log.info("===currentCell===== " + currentCell);
//					if (currentCell.getColumnIndex() == 7) {
//						listUploadData.add(" ");
//						log.info("=#= " + listUploadData.size());
//					}
//					if (currentCell.getCellType() == CellType.STRING) {
//						log.info(currentCell.getStringCellValue() + "*");
//						if (currentCell.getStringCellValue() != null
//								&& !currentCell.getStringCellValue().trim().isEmpty()) {
//							listUploadData.add(currentCell.getStringCellValue());
////							log.info("== " + listUploadData.size());
//						} else {
//							listUploadData.add(" ");
////							log.info("=#= " + listUploadData.size());
//						}
//					} else if (currentCell.getCellType() == CellType.NUMERIC) {
////						log.info(currentCell.getNumericCellValue() + "--");
//						listUploadData.add(String.valueOf(currentCell.getNumericCellValue()));
//					}
//				}
//				log.info("=#= " + listUploadData);
//				allRowsList.add(listUploadData);
//			}
			log.info("list data: " + allRowsList);
			return allRowsList;
		} catch (Exception ioe) {
			ioe.printStackTrace();
		}
		return null;
	}

	/**
	 * loadFileAsResource
	 *
	 * @param fileName
	 * @return
	 */
	public Resource loadFileAsResource(String fileName) {
		try {
			Path filePath = this.fileStorageLocation.resolve(fileName).normalize();
			Resource resource = new UrlResource(filePath.toUri());
			if (resource.exists()) {
				return resource;
			} else {
				throw new BadRequestException("File not found " + fileName);
			}
		} catch (MalformedURLException ex) {
			throw new BadRequestException("File not found " + fileName);
		}
	}

//================================================================================================================

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> processAsnOrders(MultipartFile file) throws Exception {
		try {
			Map<String, List<List<String>>> result = storeTheFile(file);
			String fileName = result.keySet().iterator().next();            // Get the first key
			List<List<String>> allRowsList = result.get(fileName);            // Get the value for that key
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<ASNV2> asnV2Orders = orderPreparationService.prepAsnData(allRowsList);
				log.info("asnOrders : " + asnV2Orders);

				// Uploading Orders
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				String authToken = getInboundTransactionAuthToken();
				dbWarehouseApiResponse = inboundTransactionService.postASNV2Upload(asnV2Orders, "Uploaded", authToken);

				if(dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + file.getOriginalFilename() + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param file
	 * @return
	 */
	public Map<String, String> processAsnOrders(String companyCodeId, String plantId, String languageId,
												String warehouseId, String loginUserId, MultipartFile file) {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<ASNV2> asnV2Orders = orderPreparationService.prepAsnData(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("asnOrders : " + asnV2Orders);

				// Uploading Orders
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				String authToken = getInboundTransactionAuthToken();
				dbWarehouseApiResponse = inboundTransactionService.postASNV2Upload(asnV2Orders, "Uploaded", authToken);

				if(dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	/**
	 * Walkaroo
	 *
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param file
	 * @return
	 */
	public Map<String, String> processAsnOrdersV3(String companyCodeId, String plantId, String languageId,
												  String warehouseId, String loginUserId, MultipartFile file) {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<ASNV2> asnV2Orders = orderPreparationService.prepAsnMultipleDataV3(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
				log.info("asnOrders : " + asnV2Orders);

				// Uploading Orders
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				String authToken = getInboundTransactionAuthToken();
				dbWarehouseApiResponse = inboundTransactionService.postASNV2Upload(asnV2Orders, "Uploaded", authToken);

				if(dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> processInterWarehouseTransferInOrders(MultipartFile file) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			if (allRowsList != null && !allRowsList.isEmpty()) {
				List<InterWarehouseTransferInV2> wh2whOrders = orderPreparationService.prepInterwareHouseInData(allRowsList);
				log.info("wh2whOrders : " + wh2whOrders);

				// Uploading Orders
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				String authToken = getInboundTransactionAuthToken();
				dbWarehouseApiResponse = inboundTransactionService.postInterWarehouseTransferInUploadV2(wh2whOrders, "Uploaded", authToken);

				if(dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> processBinToBin(MultipartFile file) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			if (allRowsList != null && !allRowsList.isEmpty()) {
				List<InhouseTransferUpload> inhouseTransferUploads = orderPreparationService.prepInHouseTransferHeaderV2(allRowsList);
				log.info("inhouseTransferUploads bin-to-bin : " + inhouseTransferUploads);

				// Uploading Orders
				String authToken = getInboundTransactionAuthToken();
				WarehouseApiResponse dbWarehouseApiResponse = inboundTransactionService.createInhouseTransferUploadV2(inhouseTransferUploads, "UP_AMS", authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> processStockAdjustment(MultipartFile file) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			if(allRowsList != null && !allRowsList.isEmpty()) {
				List<StockAdjustment> stockAdjustmentList = orderPreparationService.prepStockAdjustment(allRowsList);
				log.info("StockAdjustment List: " + stockAdjustmentList);

				// Uploading Orders
				String authToken = getInboundTransactionAuthToken();
				WarehouseApiResponse dbWarehouseApiResponse = inboundTransactionService.createStockAdjustmentUploadV2(stockAdjustmentList, authToken);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param file
	 * @param filePath
	 * @return
	 */
	public Map<String, String> storeSingleFile(MultipartFile file, String filePath) {

		if (!filePath.startsWith("/")) {
			filePath = "/" + filePath;
		}

		this.fileStorageLocation = Paths.get(propertiesConfig.getDocStorageBasePath() + filePath).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("location : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}

		Map<String, String> mapFileProps = new HashMap<>();
		mapFileProps.put("file", fileName);
		mapFileProps.put("location", filePath);
		mapFileProps.put("status", "UPLOADED");
		return mapFileProps;
	}

	/**
	 * @param location
	 * @param file
	 * @return
	 */
	public String getQualifiedFilePath(String location, String file) {
		String filePath = propertiesConfig.getDocStorageBasePath();

		log.info("getQualifiedFilePath---location------>: " + location);
		log.info("getQualifiedFilePath---file------>: " + file);

		if (location.startsWith("/")) {
			filePath = filePath + location;
		} else {
			filePath = filePath + "/" + location;
		}

		if (location.endsWith("/")) {
			filePath = filePath + file;
		} else {
			filePath = filePath + "/" + file;
		}
		log.info("filePath: " + filePath);
		return filePath;
	}

	//==================================================Walkaroo - V4=====INBOUND===============================================================

//	public static void validateStringCell(Cell cell, int rowIndex, int colIndex,String header, List<String> errors) {
//		boolean conditionPass = cell.getCellType() == CellType.STRING || cell.getCellType() == CellType.NUMERIC;
//		if (cell.getCellType() == CellType.STRING && cell.getStringCellValue().trim().isEmpty()) {
//			errors.add("Empty value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + ": String cannot be empty.");
//		} else if (!conditionPass) {
//			errors.add("Invalid data type at row " + (rowIndex + 1) + ", column " + (colIndex + 1) +" (" + header + ") : Expected String.");
//		}
//	}

	public static void validateStringCell(Cell cell, int rowIndex, int colIndex, String header, List<String> errors) {
		// Check if cell is blank
		if (cell == null || cell.getCellType() == CellType.BLANK) {
			errors.add("Empty value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : String cannot be empty.");
		} else {
			// Check if the cell is either STRING or NUMERIC
			boolean conditionPass = cell.getCellType() == CellType.STRING || cell.getCellType() == CellType.NUMERIC;

			if (cell.getCellType() == CellType.STRING && cell.getStringCellValue().trim().isEmpty()) {
				errors.add("Empty value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : String cannot be empty.");
			} else if (!conditionPass) {
				errors.add("Invalid data type at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + "): Expected String.");
			}
		}
	}

	public static void nullValidateStringCell(Cell cell, int rowIndex, int colIndex, String header, List<String> errors) {
		if (cell != null && cell.getCellType() != CellType.BLANK) {
			// Check if the cell is either STRING or NUMERIC
			boolean conditionPass = cell.getCellType() == CellType.STRING || cell.getCellType() == CellType.NUMERIC;
			if (!conditionPass) {
				errors.add("Invalid data type at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : Expected String.");
			}
		}
	}

//	public static void validateIntegerCell(Cell cell, int rowIndex, int colIndex,String header, List<String> errors) {
//		if (cell.getCellType() != CellType.NUMERIC) {
//			errors.add("Invalid data type at row " + (rowIndex + 1) + ", column " + (colIndex + 1)  + " (" + header + "): Expected Integer.");
//		} else {
//			double value = cell.getNumericCellValue();
//			if (value != (int) value) {
//				errors.add("Invalid value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + "): Expected Integer.");
//			}
//		}
//	}

	public static void validateIntegerCell(Cell cell, int rowIndex, int colIndex, String header, List<String> errors) {
		// Check if the cell is blank first
		if (cell == null || cell.getCellType() == CellType.BLANK) {
			errors.add("Empty value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : Integer cannot be empty.");
		} else {
			// Check if the cell is of numeric type
			if (cell.getCellType() != CellType.NUMERIC) {
				errors.add("Invalid data type at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + "): Expected Integer.");
			} else {
				double value = cell.getNumericCellValue();
				// Check if the value is an integer (i.e., no decimal part)
				if (value != (int) value) {
					errors.add("Invalid value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + "): Expected Integer.");
				}
			}
		}
	}


	// Validate date cell (ensure it's a date and not empty)
	public static void validateDateCell(Cell cell, int rowIndex, int colIndex, String header, List<String> errors) {
		if (cell.getCellType() != CellType.NUMERIC || !DateUtil.isCellDateFormatted(cell)) {
			errors.add("Invalid data type at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + ": Expected Date.");
		} else if (cell.getDateCellValue() == null) {
			errors.add("Empty value at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + ": Date cannot be empty.");
		}
	}

	private List<String> validationInboundDynamically(MultipartFile file) throws IOException {
		List<String> errors = new ArrayList<>();

		// Read Excel file
		try (InputStream inputStream = file.getInputStream()) {
			Workbook workbook = new XSSFWorkbook(inputStream);
			Sheet sheet = workbook.getSheetAt(0);

			// Assuming the first row contains the headers
			Row headerRow = sheet.getRow(0);
			// Validate data in each row (excluding the header row)
			for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
				Row row = sheet.getRow(rowIndex);
				// Skip the row if it is completely empty
				if (isRowEmpty(row)) {
					continue;
				}
				for (int colIndex = 0; colIndex < headerRow.getPhysicalNumberOfCells(); colIndex++) {
					Cell cell = row.getCell(colIndex);
					String header = headerRow.getCell(colIndex).getStringCellValue().toLowerCase();

					// Validate cell based on header and column index
					if (cell != null) {
						switch (header) {
							case "huserialnumber":
							case "material":
							case "pricesegment":
							case "plant":
							case "storagelocation":
							case "skucode":
							case "articlenumber":
							case "gender":
							case "color":
							case "size":
							case "customercode":
							case "customer":
							case "shiptocode":
							case "shiptoparty":
							case "outbound":
							case "inbound":
								validateStringCell(cell, rowIndex, colIndex, header, errors);
								break;
							case "specialstock":
							case "mtonumber":
								nullValidateStringCell(cell, rowIndex, colIndex, header, errors);
								break;
							case "noofpairs":
							case "qty":
							case "itm":
								validateIntegerCell(cell, rowIndex, colIndex, header, errors);
								break;
//							case "expecteddate":
//							case "requireddeliverydate":
//							case "date":
//								validateDateCell(cell,rowIndex,colIndex,header,errors);
//								break;
							default:
								errors.add("Unknown header at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + ": " + header);
								break;
						}
					} else {
						switch (header) {
							case "huserialnumber":
							case "skucode":
							case "inbound":
							case "qty":
							case "itm":
								errors.add("Empty cell at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : : Mandatory Field cannot be empty.");
								break;
						}
					}
				}
			}
			if (errors.isEmpty()) {
				System.out.println("No validation errors found.");
			} else {
				System.out.println("Validation errors:");
				for (String error : errors) {
					System.out.println(error);
				}
			}
		}
		return errors;
	}

	private List<String> validationDynamically(MultipartFile file) throws IOException {
		List<String> errors = new ArrayList<>();

		// Read Excel file
		try (InputStream inputStream = file.getInputStream()) {
			Workbook workbook = new XSSFWorkbook(inputStream);
			Sheet sheet = workbook.getSheetAt(0);

			// Assuming the first row contains the headers
			Row headerRow = sheet.getRow(0);
			// Validate data in each row (excluding the header row)
			for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
				Row row = sheet.getRow(rowIndex);
				// Skip the row if it is completely empty
				if (isRowEmpty(row)) {
					continue;
				}
				for (int colIndex = 0; colIndex < headerRow.getPhysicalNumberOfCells(); colIndex++) {
					Cell cell = row.getCell(colIndex);
					String header = headerRow.getCell(colIndex).getStringCellValue().toLowerCase();

					// Validate cell based on header and column index
					if (cell != null) {
						switch (header) {
							case "huserialnumber":
							case "material":
							case "pricesegment":
							case "plant":
							case "storagelocation":
							case "skucode":
							case "articlenumber":
							case "gender":
							case "color":
							case "size":
							case "customercode":
							case "customer":
							case "shiptocode":
							case "shiptoparty":
							case "outbound":
							case "inbound":
								validateStringCell(cell, rowIndex, colIndex, header ,errors);
								break;
							case "specialstock":
							case "mtonumber":
								nullValidateStringCell(cell, rowIndex, colIndex, header, errors);
								break;
							case "noofpairs":
							case "qty":
							case "itm":
								validateIntegerCell(cell, rowIndex, colIndex,header, errors);
								break;
//							case "expecteddate":
//							case "requireddeliverydate":
//							case "date":
//								validateDateCell(cell,rowIndex,colIndex,header,errors);
//								break;
							default:
								errors.add("Unknown header at row " + (rowIndex + 1) + ", column " + (colIndex + 1)+ ": " + header);
								break;
						}
					} else {
						switch (header) {
							case "skucode":
							case "outbound":
							case "inbound":
							case "qty":
							case "itm":
							case "shiptoparty":
								errors.add("Empty cell at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : : Mandatory Field cannot be empty.");
								break;
						}
//						errors.add("Empty cell at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : : String cannot be empty.");
					}
				}
			}
			if (errors.isEmpty()) {
				System.out.println("No validation errors found.");
			} else {
				System.out.println("Validation errors:");
				for (String error : errors) {
					System.out.println(error);
				}
			}
		}
		return errors;
	}

	// Helper method to check if a row is empty
	private boolean isRowEmpty(Row row) {
		if (row == null) {
			return true;
		}
		for (int colIndex = 0; colIndex < row.getLastCellNum(); colIndex++) {
			Cell cell = row.getCell(colIndex);
			if (cell != null && cell.getCellType() != CellType.BLANK) {
				return false;
			}
		}
		return true;
	}

	public List<Error> validationFormatOutbound(List<String> validationErrors) throws JsonProcessingException {
		Map<String, Object> response = null;
		List<Error> errorList = new ArrayList<>();
		for (String error : validationErrors) {
			String[] parts = error.split(":");
			String rowPart = parts[0];
			String message = parts[1].trim().concat(rowPart);

//			String extractedHeader = extractHeaderFromMessage(message);
//			if(extractedHeader != null) {
//				if (extractedHeader.equals("specialstock") && message.contains("Empty")) {
//					break;
//				}
//				else if(extractedHeader.equals("mtonumber") && message.contains("Empty")){
//					break;
//				}
//			}
			Pattern pattern = Pattern.compile("\\d+");
			Matcher matcher = pattern.matcher(rowPart);
			int extractedInteger=0;
			if (matcher.find()) {
				// Convert the extracted string to an integer
				extractedInteger = Integer.parseInt(matcher.group());
			}
			// Extract line number (e.g., "Row 2" -> 2)
//			int lineNo = Integer.parseInt(rowPart.replaceAll("\\D", ""));
			errorList.add(new Error(extractedInteger, message));
		}
		return errorList;
	}

	public static String extractHeaderFromMessage(String errorMessage) {
		// Extract the portion inside parentheses, assuming the format is consistent
		int startIndex = errorMessage.indexOf("(") + 1;
		int endIndex = errorMessage.indexOf(")");

		if (startIndex > 0 && endIndex > startIndex) {
			return errorMessage.substring(startIndex, endIndex);
		}

		return null; // Return null if no header is found
	}


	/**
	 *  Upload V4 Dynamic
	 *
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param orderTypeId
	 * @param loginUserId
	 * @param file
	 * @return
	 * @throws IOException
	 * @throws ValidationException
	 */
	public Map<String, String> processInboundOrdersV3(String companyCodeId, String plantId, String languageId,
													  String warehouseId, Long orderTypeId, String loginUserId, MultipartFile file) throws IOException, ValidationException {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		List<String> validationErrors = validationInboundDynamically(file);
		if (!validationErrors.isEmpty()){
			List<Error> errors = validationFormatInbound(validationErrors);
			ObjectMapper objectMapper = new ObjectMapper();
			String jsonResponse = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(errors);
			Map<String, String> mapFileProps = new HashMap<>();
			mapFileProps.put("errors",jsonResponse);
			return mapFileProps;
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

//			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			List<InboundOrderProcessV4> allRowsList = excelDataProcessService.inboundReadExcelFile(companyCodeId, plantId, languageId, warehouseId, orderTypeId, loginUserId, file);

			if(allRowsList != null && !allRowsList.isEmpty()) {
				// Uploading Orders
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				String authToken = getInboundTransactionAuthToken();

				if(orderTypeId == 1L) {
					List<ASNV2> asnV2Orders = orderPreparationService.prepAsnMultipleDataV4(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
					log.info("asnOrders : " + asnV2Orders);
					dbWarehouseApiResponse = inboundTransactionService.postASNV2Upload(asnV2Orders, loginUserId, authToken);
				}
				if(orderTypeId == 4L) {
					List<InterWarehouseTransferInV2> wh2whOrders = orderPreparationService.prepInterwareHouseInDataV4(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
					log.info("wh2whOrders : " + wh2whOrders);
					dbWarehouseApiResponse = inboundTransactionService.postInterWarehouseTransferInUploadV2(wh2whOrders, loginUserId, authToken);
				}
				if (orderTypeId == 2L) {
					List<SaleOrderReturnV2> saleOrderReturn = orderPreparationService.prepSoReturnMultipleData(allRowsList);
					log.info("salesOrderReturn : " + saleOrderReturn);
					dbWarehouseApiResponse = inboundTransactionService.postSOReturnUploadExcel(saleOrderReturn, authToken);
				}

				if(dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}

		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	private List<Error> validationFormatInbound(List<String> validationErrors) {
		Map<String, Object> response = null;
		List<Error> errorList = new ArrayList<>();
		for (String error : validationErrors) {
			String[] parts = error.split(":");
			String rowPart = parts[0];
			String message = parts[1].trim().concat(rowPart);

			Pattern pattern = Pattern.compile("\\d+");
			Matcher matcher = pattern.matcher(rowPart);
			int extractedInteger=0;
			if (matcher.find()) {
				// Convert the extracted string to an integer
				extractedInteger = Integer.parseInt(matcher.group());
			}
			// Extract line number (e.g., "Row 2" -> 2)
//			int lineNo = Integer.parseInt(rowPart.replaceAll("\\D", ""));
			errorList.add(new Error(extractedInteger, message));
		}
		return errorList;
	}

	//=======================================================OUTBOUND===============================================================

	/**
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param orderTypeId
	 * @param loginUserId
	 * @param file
	 * @return
	 */
	public Map<String, String> processOutboundOrdersV3(String companyCodeId, String plantId, String languageId,
													   String warehouseId, Long orderTypeId, String loginUserId, MultipartFile file) throws IOException, ValidationException {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		List<String> validationErrors = validationDynamically(file);
		if (!validationErrors.isEmpty()){
			List<Error> errors = validationFormatOutbound(validationErrors);
			if(!errors.isEmpty()) {
				ObjectMapper objectMapper = new ObjectMapper();
				String jsonResponse = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(errors);
				Map<String, String> mapFileProps = new HashMap<>();
				mapFileProps.put("errors", jsonResponse);
				return mapFileProps;
			}
		}


		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<OutboundOrderProcessV4> allRowsList = excelDataProcessService.outboundReadExcelFile(companyCodeId, plantId, languageId, warehouseId, orderTypeId, loginUserId, file);
			if(allRowsList != null && !allRowsList.isEmpty()) {
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				String authToken = getOutboundTransactionAuthToken();
				if(orderTypeId == 3L) {
					List<SalesOrderV2> salesOrders = orderPreparationService.prepSalesOrderDataV4(companyCodeId, plantId, languageId, warehouseId, loginUserId, allRowsList);
					log.info("salesOrders : " + salesOrders);
					dbWarehouseApiResponse = outboundTransactionService.postSalesOrderV4(salesOrders, authToken);
				}
				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	private Map<String, List<List<String>>> storeTheFile(MultipartFile file) throws Exception {
		try {
			this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
			if (!Files.exists(fileStorageLocation)) {
				try {
					Files.createDirectories(this.fileStorageLocation);
				} catch (Exception ex) {
					throw new BadRequestException(
							"Could not create the directory where the uploaded files will be stored.");
				}
			}

			log.info("loca : " + fileStorageLocation);

			// Normalize file name
			String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename())).replace(" ", "_");
			log.info("filename : " + fileName);
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);
			List<List<String>> allRowsList = readExcelData(targetLocation.toFile());
			return Map.of(fileName, allRowsList);
		} catch (Exception e) {
			log.error("Exception while storing file..!");
			throw e;
		}
	}

	/**
	 * @param fileName
	 * @return
	 */
	private Map<String, String> uploadSuccessMessage(String fileName) {
		Map<String, String> mapFileProps = new HashMap<>();
		mapFileProps.put("file", fileName);
		mapFileProps.put("status", "UPLOADED SUCCESSFULLY");
		return mapFileProps;
	}

	public Map<String, String> processInventory(String companyCodeId, String plantId, String languageID,
												String warehouseId, String loginUserId, MultipartFile file) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		List<String> validationErrors = validationInventory(file);
		if (!validationErrors.isEmpty()) {
			List<Error> errors = validationFormatInbound(validationErrors);
			ObjectMapper objectMapper = new ObjectMapper();
			String jsonResponse = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(errors);
			Map<String, String> mapFileProps = new HashMap<>();
			mapFileProps.put("errors", jsonResponse);
			return mapFileProps;
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<InventoryV2> allRowsList = inventoryReadExcelFile(companyCodeId, plantId, languageID, warehouseId, loginUserId, file);

			if (allRowsList != null && !allRowsList.isEmpty()) {
				// Uploading
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				List<InventoryV2> inventory = inventory(companyCodeId, plantId, languageID, warehouseId, loginUserId, allRowsList);
				log.info("inventory size " + inventory.size());
				AuthToken authToken = authTokenService.getInboundTransactionServiceAuthToken();
				dbWarehouseApiResponse = inboundTransactionService.postInventory(inventory, authToken.getAccess_token());

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}

		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	public List<InventoryV2> inventoryReadExcelFile(String companyCodeId, String plantId, String languageID, String warehouseId, String loginUserId, MultipartFile file) throws IOException {
		List<InventoryV2> inventoryV2List = new ArrayList<>();
		// Create Workbook for Excel file
		Workbook workbook = new XSSFWorkbook(file.getInputStream());
		Sheet sheet = workbook.getSheetAt(0);
		//Get the header row first row
		Row headerRow = sheet.getRow(0);
		// Map column names their corresponding index
		Map<String, Integer> columnIndexMap = new HashMap<>();
		for (Cell cell : headerRow) {
			columnIndexMap.put(cell.getStringCellValue().toLowerCase().trim(), cell.getColumnIndex());
		}

		// Iterate through rows (skip the header row)
		for (int i = 1; i <= sheet.getLastRowNum(); i++) {
			Row row = sheet.getRow(i);
			if (row != null) {

				InventoryV2 inventory = new InventoryV2();
				setFieldByColumnNameInv(inventory, row, columnIndexMap);
				inventory.setCompanyCodeId(companyCodeId);
				inventory.setPlantId(plantId);
				inventory.setLanguageId(languageID);
				inventory.setWarehouseId(warehouseId);
				inventory.setCreatedBy(loginUserId);
				// Add the mapped delivery object to the list
				inventoryV2List.add(inventory);
			}
		}

		// Close the workbook to free resource
		workbook.close();
		return inventoryV2List;
	}


	private List<String> validationInventory(MultipartFile file) throws IOException {
		List<String> errors = new ArrayList<>();

		// Read Excel file
		try (InputStream inputStream = file.getInputStream()) {
			Workbook workbook = new XSSFWorkbook(inputStream);
			Sheet sheet = workbook.getSheetAt(0);

			// Assuming the first row contains the headers
			Row headerRow = sheet.getRow(0);
			// Validate data in each row (excluding the header row)
			for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
				Row row = sheet.getRow(rowIndex);
				// Skip the row if it is completely empty
				if (isRowEmpty(row)) {
					continue;
				}
				for (int colIndex = 0; colIndex < headerRow.getPhysicalNumberOfCells(); colIndex++) {
					Cell cell = row.getCell(colIndex);
					String header = headerRow.getCell(colIndex).getStringCellValue().toLowerCase();

					// Validate cell based on header and column index
					if (cell != null) {
						switch (header) {

							case "itemcode":
							case "huserialnumber":
							case "materialno":
							case "pricesegment":
							case "articleno":
							case "gender":
							case "color":
							case "size":
							case "noofpairs":
							case "binlocation":
							case "mfrcode":
							case "palcode":
							case "invuom":
								validateStringCell(cell, rowIndex, colIndex, header, errors);
								break;

							case "levelid":
							case "zone":

								nullValidateStringCell(cell, rowIndex, colIndex, header, errors);
								break;

							case "inventoryqty":
							case "binclassid":
							case "deletionindicator":
							case "allocatedquantity":
							case "total":
							case "varid":
								validateIntegerCell(cell, rowIndex, colIndex, header, errors);
								break;
							default:
								errors.add("Unknown header at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + ": " + header);
								break;
						}
					} else
						switch (header) {
							case "itemcode":
							case "huserialnumber":
							case "materialno":
							case "pricesegment":
							case "articleno":
							case "gender":
							case "color":
							case "size":
							case "noofpairs":
							case "binlocation":
							case "mfrcode":
							case "inventoryqty":
							case "binclassid":
							case "deletionindicator":
							case "allocatedquantity":
							case "total":
								errors.add("Empty cell at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : : Mandatory Field cannot be empty.");
								break;
						}
				}
			}
			if (errors.isEmpty()) {
				System.out.println("No validation errors found.");
			} else {
				System.out.println("Validation errors:");
				for (String error : errors) {
					System.out.println(error);
				}
			}
		}
		return errors;
	}


	/**
	 *
	 * @param inventoryV2
	 * @param row
	 * @param columnIntexMap
	 */
	public void setFieldByColumnNameInv(InventoryV2 inventoryV2, Row row, Map<String, Integer> columnIntexMap) {
		try {
			for (Map.Entry<String, Integer> entry : columnIntexMap.entrySet()) {

				String columnName = entry.getKey().replaceAll("\\s+", "");
				Integer columnIndex = entry.getValue();
				Cell cell = row.getCell(columnIndex);

				switch (columnName) {

					case "itemcode":
						invokeSetter(inventoryV2, "setItemCode", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setDescription", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setReferenceField3", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "huserialnumber":
						invokeSetter(inventoryV2, "setBarcodeId", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "materialno":
						invokeSetter(inventoryV2, "setMaterialNo", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "pricesegment":
						invokeSetter(inventoryV2, "setPriceSegment", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "articleno":
						invokeSetter(inventoryV2, "setArticleNo", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "gender":
						invokeSetter(inventoryV2, "setGender", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "color":
						invokeSetter(inventoryV2, "setColor", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "size":
						invokeSetter(inventoryV2, "setSize", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "noofpairs":
						invokeSetter(inventoryV2, "setNoPairs", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "binlocation":
						invokeSetter(inventoryV2, "setStorageBin", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "mfrcode" :
						invokeSetter(inventoryV2, "setManufacturerName", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setManufacturerCode", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setReferenceField9", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "zone" :
						invokeSetter(inventoryV2, "setReferenceField10", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "levelid" :
						invokeSetter(inventoryV2, "setLevelId", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "binclassid" :
						invokeSetter(inventoryV2, "setBinClassId", cell != null ? getCellValueAsLong(cell) : null);
						break;
					case "allocatedquantity" :
						invokeSetter(inventoryV2, "setAllocatedQuantity", cell != null ? getCellValueAsDouble(cell) : null);
						break;
					case "inventoryqty" :
						invokeSetter(inventoryV2, "setInventoryQuantity", cell != null ? getCellValueAsDouble(cell) : null);
						break;
					case "total":
						invokeSetter(inventoryV2, "setReferenceField4", cell != null ? getCellValueAsDouble(cell) : null);
						break;
					case "deletionindicator" :
						invokeSetter(inventoryV2, "setDeletionIndicator", cell != null ? getCellValueAsLong(cell) : null);
						break;
					case "palcode":
						invokeSetter(inventoryV2, "setPalletCode", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setCaseCode", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setPackBarcodes", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "invuom":
						invokeSetter(inventoryV2, "setInventoryUom", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "varid":
						invokeSetter(inventoryV2, "setVariantSubCode", cell != null ? getCellValueAsString(cell) : null);
						invokeSetter(inventoryV2, "setVariantCode", cell != null ? getCellValueAsLong(cell) : null);
						invokeSetter(inventoryV2, "setStockTypeId", cell != null ? getCellValueAsLong(cell) : null);
						invokeSetter(inventoryV2, "setSpecialStockIndicatorId", cell != null ? getCellValueAsLong(cell) : null);
						break;
				}
			}
		} catch (Exception e) {
			log.info("Inventory Upload Field Set Failed <----------------------------->" + e.getMessage());
		}
	}

	// Helper method to invoke the setter method using reflection
	private void invokeSetter(Object obj, String methodName, Object value) {
		try {
			if (value != null) {
				Method method = obj.getClass().getMethod(methodName, value.getClass());
				method.invoke(obj, value);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}


	private Long getCellValueAsLong(Cell cell) {
		return cell != null && cell.getCellType() == CellType.NUMERIC ? (long) cell.getNumericCellValue() : null ;
	}

	public static boolean isValidDate(String date) {
		// Define the regex pattern
		String regex = "^\\d{4}\\-(0?[1-9]|1[012])\\-(0?[1-9]|[12][0-9]|3[01])$";

		// Compile the regex pattern
		Pattern pattern = Pattern.compile(regex);

		// Match the input date against the pattern
		return pattern.matcher(date).matches();
	}

	/**
	 *
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param loginUserID
	 * @param list
	 * @return
	 */
	private List<InventoryV2> inventory(String companyCodeId, String plantId,
										String languageId, String warehouseId, String loginUserID, List<InventoryV2> list) {
		List<InventoryV2> allRowsList = list.stream().sorted(Comparator.comparing(InventoryV2::getStorageBin)).collect(Collectors.toList());
		List<InventoryV2> saveInventory = new ArrayList<>();

		for (InventoryV2 inventoryV2 : allRowsList) {
			InventoryV2 inventory = new InventoryV2();
			BeanUtils.copyProperties(inventoryV2, inventory, CommonUtils.getNullPropertyNames(inventoryV2));
			inventory.setCompanyCodeId(companyCodeId);
			inventory.setPlantId(plantId);
			inventory.setWarehouseId(warehouseId);
			inventory.setLanguageId(languageId);
			inventory.setCreatedBy(loginUserID);
			saveInventory.add(inventory);
		}

		return saveInventory;
	}


	/**
	 *
	 * @param cell
	 * @return
	 */
	private Double getCellValueAsDouble(Cell cell) {
		return cell != null && cell.getCellType() == CellType.NUMERIC ? cell.getNumericCellValue() : 0.0;
	}

	/**
	 *
	 * @param cell
	 * @return
	 */
	private String getCellValueAsString(Cell cell) {
		// Check if the cell is of numeric type and not a date
		if (cell.getCellType() == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
			// Format as a whole number to avoid scientific notation
			return new BigDecimal(cell.getNumericCellValue()).toPlainString();
		} else {
			// Otherwise, use the default string representation
			cell.setCellType(CellType.STRING);
			return cell.getStringCellValue().trim();
		}
	}

	public Map<String, String> postInventoryAndInvMovement(String companyCodeId, String plantId, String languageID,
														   String warehouseId, String loginUserId, MultipartFile file) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		List<String> validationErrors = validationInventory(file);
		if (!validationErrors.isEmpty()) {
			List<Error> errors = validationFormatInbound(validationErrors);
			ObjectMapper objectMapper = new ObjectMapper();
			String jsonResponse = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(errors);
			Map<String, String> mapFileProps = new HashMap<>();
			mapFileProps.put("errors", jsonResponse);
			return mapFileProps;
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<InventoryV2> allRowsList = inventoryReadExcelFile(companyCodeId, plantId, languageID, warehouseId, loginUserId, file);

			if (allRowsList != null && !allRowsList.isEmpty()) {
				// Uploading
				WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
				List<InventoryV2> inventory = inventory(companyCodeId, plantId, languageID, warehouseId, loginUserId, allRowsList);
				log.info("inventory size " + inventory.size());
				AuthToken authToken = authTokenService.getOutboundTransactionServiceAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.postInventoryAndInvMovement(inventory, authToken.getAccess_token(),loginUserId);

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}

		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}


	//--------------------------------------------------------FileupdateUpload----------------------------//

	/**
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> fileUpdateUpload(String companyCodeId, String plantId, String languageId,
												String warehouseId, String loginUserId, MultipartFile file, String authTokens) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(file.getOriginalFilename());
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<List<String>> allRowsList = readExcelDataUpdateUpload(targetLocation.toFile());
			List<FileUpdateUpload> inventoryUpdate = uploadUpdate(allRowsList);
			log.info("InventoryUpdate : " + inventoryUpdate);

			// Uploading Orders
			WarehouseApiResponse[] dbWarehouseApiResponse = new WarehouseApiResponse[0];
			AuthToken authToken = authTokenService.getInboundTransactionServiceAuthToken();
			dbWarehouseApiResponse = inboundTransactionService.fileUpdateUpload(inventoryUpdate, companyCodeId, plantId, languageId, warehouseId, loginUserId, authToken.getAccess_token());

			if (dbWarehouseApiResponse != null) {
				Map<String, String> mapFileProps = new HashMap<>();
				mapFileProps.put("file", fileName);
				mapFileProps.put("status", "UPLOADED SUCCESSFULLY");
				return mapFileProps;
			}
		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}

	//
	private List<FileUpdateUpload> uploadUpdate(List<List<String>> allRowsList) {

		List<FileUpdateUpload> fileList = new ArrayList<>();

		for (List<String> row : allRowsList) {

			if (row == null || row.size() < 4) {
				continue;
			}
			FileUpdateUpload obj = new FileUpdateUpload();
			obj.setBarcodeId(row.get(0));
			obj.setItemCode(row.get(1));
			obj.setMaterialNo(row.get(2));
			obj.setPriceSegment(row.get(3));
			fileList.add(obj);
		}
		return fileList;
	}

	private List<List<String>> readExcelDataUpdateUpload(File file) {

		List<List<String>> allRowsList = new ArrayList<>();

		try (Workbook workbook = new XSSFWorkbook(file)) {

			Sheet sheet = workbook.getSheetAt(0);
			Iterator<Row> iterator = sheet.iterator();

			if (iterator.hasNext()) {
				iterator.next();
			}

			while (iterator.hasNext()) {
				Row currentRow = iterator.next();
				List<String> rowData = new ArrayList<>();

				for (int i = 0; i < 4; i++) {
					Cell cell = currentRow.getCell(i, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
					switch (cell.getCellType()) {
						case STRING:
							rowData.add(cell.getStringCellValue().trim());
							break;
						case NUMERIC:
							double numValue = cell.getNumericCellValue();
							if (numValue == Math.floor(numValue)) {
								rowData.add(String.valueOf((long) numValue));
							} else {
								rowData.add(String.valueOf(numValue));
							}
							break;

						default:
							rowData.add("");
					}
				}

				allRowsList.add(rowData);
			}
		} catch (Exception e) {
			e.printStackTrace();
			throw new BadRequestException("Error reading Excel file");
		}
		return allRowsList;
	}

	/**
	 *
	 * @param companyCodeId
	 * @param plantId
	 * @param languageID
	 * @param warehouseId
	 * @param loginUserId
	 * @param file
	 * @return
	 * @throws Exception
	 */
	public Map<String, String> processInHouseTransfer(String companyCodeId, String plantId, String languageID,
													  String warehouseId, String loginUserId, MultipartFile file, String auth) throws Exception {
		this.fileStorageLocation = Paths.get(propertiesConfig.getFileUploadDir()).toAbsolutePath().normalize();
		if (!Files.exists(fileStorageLocation)) {
			try {
				Files.createDirectories(this.fileStorageLocation);
			} catch (Exception ex) {
				throw new BadRequestException(
						"Could not create the directory where the uploaded files will be stored.");
			}
		}

		List<String> validationErrors = validationInHouseTransfer(file);
		if (!validationErrors.isEmpty()) {
			List<Error> errors = validationFormatInbound(validationErrors);
			ObjectMapper objectMapper = new ObjectMapper();
			String jsonResponse = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(errors);
			Map<String, String> mapFileProps = new HashMap<>();
			mapFileProps.put("errors", jsonResponse);
			return mapFileProps;
		}

		log.info("loca : " + fileStorageLocation);

		// Normalize file name
		String fileName = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
		log.info("filename before: " + fileName);
		fileName = fileName.replace(" ", "_");
		log.info("filename after: " + fileName);
		try {
			// Check if the file's name contains invalid characters
			if (fileName.contains("..")) {
				throw new BadRequestException("Sorry! Filename contains invalid path sequence " + fileName);
			}

			// Copy file to the target location (Replacing existing file with the same name)
			Path targetLocation = this.fileStorageLocation.resolve(fileName);
			Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
			log.info("Copied : " + targetLocation);

			List<InhouseTransferUploadNew> allRowsList = inHouseTransferReadExcelFile(companyCodeId, plantId, languageID, warehouseId, loginUserId, file);

			if (allRowsList != null && !allRowsList.isEmpty()) {
				// Uploading
				WarehouseApiResponse dbWarehouseApiResponse = new WarehouseApiResponse();
				NewAddInhouseTransferHeader inventory = inHouseTransfer(companyCodeId, plantId, languageID, warehouseId, loginUserId, allRowsList);

				AuthToken authToken = authTokenService.getOutboundTransactionServiceAuthToken();
				dbWarehouseApiResponse = outboundTransactionService.createInhouseTransferNewUpload(inventory, loginUserId, authToken.getAccess_token());

				if (dbWarehouseApiResponse != null) {
					return uploadSuccessMessage(fileName);
				}
			}

		} catch (IOException ex) {
			ex.printStackTrace();
			throw new BadRequestException("Could not store file " + fileName + ". Please try again!");
		}
		return null;
	}


	private List<String> validationInHouseTransfer(MultipartFile file) throws IOException {
		List<String> errors = new ArrayList<>();

		// Read Excel file
		try (InputStream inputStream = file.getInputStream()) {
			Workbook workbook = new XSSFWorkbook(inputStream);
			Sheet sheet = workbook.getSheetAt(0);

			// Assuming the first row contains the headers
			Row headerRow = sheet.getRow(0);
			// Validate data in each row (excluding the header row)
			for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
				Row row = sheet.getRow(rowIndex);
				// Skip the row if it is completely empty
				if (isRowEmpty(row)) {
					continue;
				}
				for (int colIndex = 0; colIndex < headerRow.getPhysicalNumberOfCells(); colIndex++) {
					Cell cell = row.getCell(colIndex);
					String header = headerRow.getCell(colIndex).getStringCellValue().toLowerCase();

					// Validate cell based on header and column index
					if (cell != null) {
						switch (header) {
							case "sourcebarcodeid":
							case "targetstoragebin":

								validateStringCell(cell, rowIndex, colIndex, header, errors);
								break;

							default:
								errors.add("Unknown header at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + ": " + header);
								break;
						}
					} else
						switch (header) {
							case "sourcebarcodeid":
							case "targetstoragebin":

								errors.add("Empty cell at row " + (rowIndex + 1) + ", column " + (colIndex + 1) + " (" + header + ") : : Mandatory Field cannot be empty.");
								break;
						}
				}
			}
			if (errors.isEmpty()) {
				System.out.println("No validation errors found.");
			} else {
				System.out.println("Validation errors:");
				for (String error : errors) {
					System.out.println(error);
				}
			}
		}
		return errors;
	}

	public List<InhouseTransferUploadNew> inHouseTransferReadExcelFile(String companyCodeId, String plantId, String languageID, String warehouseId,
																	   String loginUserId, MultipartFile file) throws IOException {
		List<InhouseTransferUploadNew> inventoryV2List = new ArrayList<>();
		// Create Workbook for Excel file
		Workbook workbook = new XSSFWorkbook(file.getInputStream());
		Sheet sheet = workbook.getSheetAt(0);
		//Get the header row first row
		Row headerRow = sheet.getRow(0);
		// Map column names their corresponding index
		Map<String, Integer> columnIndexMap = new HashMap<>();
		for (Cell cell : headerRow) {
			columnIndexMap.put(cell.getStringCellValue().toLowerCase().trim(), cell.getColumnIndex());
		}

		// Iterate through rows (skip the header row)
		for (int i = 1; i <= sheet.getLastRowNum(); i++) {
			Row row = sheet.getRow(i);
			if (row != null) {

				InhouseTransferUploadNew inventory = new InhouseTransferUploadNew();
				setFieldByColumnNameInHouseTransfer(inventory, row, columnIndexMap);
				inventory.setCompanyCodeId(companyCodeId);
				inventory.setPlantId(plantId);
				inventory.setLanguageId(languageID);
				inventory.setWarehouseId(warehouseId);
				// Add the mapped delivery object to the list
				inventoryV2List.add(inventory);
			}
		}

		// Close the workbook to free resource
		workbook.close();
		return inventoryV2List;
	}

	/**
	 *
	 * @param inventoryV2
	 * @param row
	 * @param columnIntexMap
	 */
	public void setFieldByColumnNameInHouseTransfer(InhouseTransferUploadNew inventoryV2, Row row, Map<String, Integer> columnIntexMap) {
		try {
			for (Map.Entry<String, Integer> entry : columnIntexMap.entrySet()) {

				String columnName = entry.getKey().replaceAll("\\s+", "");
				Integer columnIndex = entry.getValue();
				Cell cell = row.getCell(columnIndex);

				switch (columnName) {
					case "sourcebarcodeid":
						invokeSetter(inventoryV2, "setSourceBarcodeId", cell != null ? getCellValueAsString(cell) : null);
						break;
					case "targetstoragebin":
						invokeSetter(inventoryV2, "setTargetStorageBin", cell != null ? getCellValueAsString(cell) : null);
						break;

				}
			}
		} catch (Exception e) {
			log.info("InhouseTransfer Upload Field Set Failed <----------------------------->" + e.getMessage());
		}
	}

	/**
	 *
	 * @param companyCodeId
	 * @param plantId
	 * @param languageId
	 * @param warehouseId
	 * @param loginUserId
	 * @param listUploadedData
	 * @return
	 */
	public NewAddInhouseTransferHeader inHouseTransfer(String companyCodeId, String plantId,
													   String languageId, String warehouseId, String loginUserId,
													   List<InhouseTransferUploadNew> listUploadedData) {

		NewAddInhouseTransferHeader header = new NewAddInhouseTransferHeader();

		header.setCompanyCodeId(companyCodeId);
		header.setPlantId(plantId);
		header.setLanguageId(languageId);
		header.setWarehouseId(warehouseId);


		List<NewAddInhouseTransferLine> lineList = new ArrayList<>();

		for (InhouseTransferUploadNew row : listUploadedData) {
			NewAddInhouseTransferLine line = new NewAddInhouseTransferLine();
			BeanUtils.copyProperties(row, line, CommonUtils.getNullPropertyNames(row));

			line.setTargetStorageBin(row.getTargetStorageBin());
			line.setSourceBarcodeId(row.getSourceBarcodeId());

			lineList.add(line);
		}

		header.setInhouseTransferLine(lineList);

		return header;
	}
}