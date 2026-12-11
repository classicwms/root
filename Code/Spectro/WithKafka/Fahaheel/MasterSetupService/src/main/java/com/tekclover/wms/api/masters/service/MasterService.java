package com.tekclover.wms.api.masters.service;

import com.tekclover.wms.api.masters.config.PropertiesConfig;
import com.tekclover.wms.api.masters.exception.BadRequestException;
import com.tekclover.wms.api.masters.model.auth.AuthTokenRequest;
import com.tekclover.wms.api.masters.model.auth.AuthTokenSpectro;
import com.tekclover.wms.api.masters.model.dto.BinLocationRequest;
import com.tekclover.wms.api.masters.model.masters.Customer;
import com.tekclover.wms.api.masters.model.masters.Item;
import com.tekclover.wms.api.masters.model.masters.WarehouseApiResponse;
import com.tekclover.wms.api.masters.repository.CustomerMasterRepository;
import com.tekclover.wms.api.masters.repository.ItemMasterRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
public class MasterService {
    @Autowired
    private CustomerMasterRepository customerMasterRepository;
    @Autowired
    private ItemMasterRepository itemMasterRepository;
    //-------------------------------------------------------------------------------------------

    @Autowired
    PropertiesConfig propertiesConfig;
    @Autowired
    MasterOrderService masterOrderService;

    @Autowired
    private AuthTokenService authTokenService;


    private String getSpectroURL () {
        return propertiesConfig.getSpectroUrl();
    }

    private String getSpectroTokenURL () {
        return propertiesConfig.getSpectroAccessTokenUrl();
    }

    private RestTemplate getRestTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        return restTemplate;
    }

    //-------------------------------------------------------------------------------------------

    public Item processItemMaster(Item item) throws IllegalAccessException, InvocationTargetException {
        try {
            log.info("Item Master Received : " + item);
            Item inboundItemMaster = itemMasterRepository.save(item);
            if (inboundItemMaster != null) {
                // Updating the Processed Status
//                masterOrderService.updateProcessedItemMaster(item.getSku());
                return inboundItemMaster;
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("Error on item master processing : " + e.toString());
            // Updating the Processed Status
//            masterOrderService.updateProcessedItemMaster(item.getSku());
//            masterOrderService.createInboundIntegrationLog(item);
        }
        return null;
    }

    /**
     *  Item Master save api Modified to Bulk update
     *
     * @param itemList
     * @return
     * @throws IllegalAccessException
     * @throws InvocationTargetException
     */
    public List<Item> processItemMasterList(List<Item> itemList) throws Exception {
        try {
            List<Item> createdItemList = new ArrayList<>();
            log.info("Item Master List Received : " + itemList);
            for (Item item : itemList) {
                if (item != null) {
                    createdItemList.add(item);
                }
            }
            if (!createdItemList.isEmpty()) {
                itemMasterRepository.saveAll(createdItemList);
                log.info("Created Item Master List ------> {}", createdItemList);
                return createdItemList;
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("Error on item master processing : " + e);
        }
        return null;
    }

    //=====================================================================Customer Master=============================================================================

    // CustomerMaster
    public Customer processCustomerMaster(Customer customer) throws IllegalAccessException, InvocationTargetException {

        try {
            log.info("Customer Master received : " + customer);
            Customer inboundCustomerMaster = customerMasterRepository.save(customer);
            if (inboundCustomerMaster != null) {
                // Updating the Processed Status
//                masterOrderService.updateProcessedCustomerMaster(customer.getPartnerCode());
                return inboundCustomerMaster;
            }
        } catch (Exception e) {
            e.printStackTrace();
            log.error("Error on customer master processing : " + e.toString());
            // Updating the Processed Status
//            masterOrderService.updateProcessedCustomerMaster(customer.getPartnerCode());
//            masterOrderService.createInboundIntegrationLog(businessPartnerV2);
        }
        return null;
    }
//    public ImBasicData1V2 processItemMaster(Item item) throws IllegalAccessException, InvocationTargetException {
//
//        ImBasicData1V2 imBasicData1 = new ImBasicData1V2();
//
//        imBasicData1.setCompanyCodeId(item.getCompanyCode());
//        imBasicData1.setPlantId(item.getBranchCode());
//        imBasicData1.setItemCode(item.getSku());
//        imBasicData1.setDescription(item.getSkuDescription());
//        imBasicData1.setUomId(item.getUom());
//        imBasicData1.setItemGroup(item.getItemGroupId());
//        imBasicData1.setSubItemGroup(item.getSubItemGroupId());
//        imBasicData1.setManufacturerPartNo(item.getManufacturerName());
//        imBasicData1.setManufacturerName(item.getManufacturerName());
//        imBasicData1.setManufacturerCode(item.getManufacturerCode());
//        imBasicData1.setManufacturerFullName(item.getManufacturerFullName());
//        imBasicData1.setBrand(item.getBrand());
//        imBasicData1.setSupplierPartNumber(item.getSupplierPartNumber());
//        imBasicData1.setCreatedBy(item.getCreatedBy());
//
//        try {
//            Date reqDelDate = DateUtils.convertStringToDateWithTime(item.getCreatedOn());
//            imBasicData1.setCreatedOn(reqDelDate);
//        } catch (Exception e) {
//            e.printStackTrace();
//            throw new BadRequestException("Date format should be MM-dd-yyyy");
//        }
//
//        imBasicData1.setDeletionIndicator(0L);
//        imBasicData1.setMiddlewareId(item.getMiddlewareId());
//        imBasicData1.setMiddlewareTable(item.getMiddlewareTable());
//
//        try {
//            log.info("Imbasic Data 1 sku : " + item.getSku());
//            ImBasicData1V2 inboundItemMaster = masterOrderService.processItemMasterReceived(imBasicData1);
//            if (inboundItemMaster != null) {
//                // Updating the Processed Status
//                masterOrderService.updateProcessedItemMaster(imBasicData1.getItemCode());
//                return inboundItemMaster;
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//            log.error("Error on item master processing : " + e.toString());
//            // Updating the Processed Status
//            masterOrderService.updateProcessedItemMaster(imBasicData1.getItemCode());
//            masterOrderService.createInboundIntegrationLog(imBasicData1);
//        }
//        return null;
//    }
//
//    //=====================================================================Customer Master=============================================================================
//
//    // CustomerMaster
//    public BusinessPartnerV2 processCustomerMaster(Customer customer) throws IllegalAccessException, InvocationTargetException {
//        BusinessPartnerV2 businessPartnerV2 = new BusinessPartnerV2();
//
//        businessPartnerV2.setCompanyCodeId(customer.getCompanyCode());
//        businessPartnerV2.setPlantId(customer.getBranchCode());
//        businessPartnerV2.setPartnerCode(customer.getPartnerCode());
//        businessPartnerV2.setPartnerName(customer.getPartnerName());
//        businessPartnerV2.setBusinessPartnerType(2L);
//        businessPartnerV2.setAddress1(customer.getAddress1());
//        businessPartnerV2.setAddress2(customer.getAddress2());
//        businessPartnerV2.setPhoneNumber(customer.getPhoneNumber());
//        businessPartnerV2.setCivilId(customer.getCivilId());
//        businessPartnerV2.setCountry(customer.getCountry());
//        businessPartnerV2.setAlternatePhoneNumber(customer.getAlternatePhoneNumber());
//        businessPartnerV2.setCreatedBy(customer.getCreatedBy());
//        try {
//            Date reqDelDate = DateUtils.convertStringToDateWithTime(customer.getCreatedOn());
//            businessPartnerV2.setCreatedOn(reqDelDate);
//        } catch (Exception e) {
//            e.printStackTrace();
//            throw new BadRequestException("Date format should be MM-dd-yyyy");
//        }
//        businessPartnerV2.setDeletionIndicator(0L);
//        businessPartnerV2.setMiddlewareId(customer.getMiddlewareId());
//        businessPartnerV2.setMiddlewareTable(customer.getMiddlewareTable());
//
//        try {
//            log.info("Customer Code : " + customer.getPartnerCode());
//            BusinessPartnerV2 inboundCustomerMaster = masterOrderService.processCustomerMasterReceived(businessPartnerV2);
//            if (inboundCustomerMaster != null) {
//                // Updating the Processed Status
//                masterOrderService.updateProcessedCustomerMaster(customer.getPartnerCode());
//                return inboundCustomerMaster;
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//            log.error("Error on customer master processing : " + e.toString());
//            // Updating the Processed Status
//            masterOrderService.updateProcessedCustomerMaster(businessPartnerV2.getPartnerCode());
//            masterOrderService.createInboundIntegrationLog(businessPartnerV2);
//        }
//        return null;
//    }

    //=============================================BinLocation================================================================//

    public WarehouseApiResponse pushBinLocation(BinLocationRequest request){
        try {

            log.info("StorageBin Creation Input's: {} ", request);
            HttpHeaders headers = new HttpHeaders();
            headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
            headers.set("User-Agent", "MySpringApp/1.0");
            headers.add("Authorization", "Bearer " + spectroToken().getToken());
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(getSpectroURL());

            HttpEntity<?> entity = new HttpEntity<>(request,headers);
            ResponseEntity<WarehouseApiResponse> result =
                    getRestTemplate().exchange(builder.toUriString(), HttpMethod.POST, entity, WarehouseApiResponse .class);

            log.info("Status Code : {}", result.getStatusCodeValue());
            log.info("Response : {}", result.getBody());

            return result.getBody();
        } catch (Exception e) {
            e.printStackTrace();
            throw new BadRequestException(e.getLocalizedMessage());
        }
    }

    public AuthTokenSpectro spectroToken(){
        try {
            AuthTokenRequest authTokenRequest = new AuthTokenRequest();
            authTokenRequest.setApiName("Spectro-AMS-service");
            authTokenRequest.setClientId(propertiesConfig.getSpectroClientId());
            authTokenRequest.setClientSecretKey(propertiesConfig.getSpectroClientSecretKey());
            authTokenRequest.setGrantType(propertiesConfig.getSpectroGrantType());
            authTokenRequest.setOauthUserName(propertiesConfig.getSpectroUsername());
            authTokenRequest.setOauthPassword(propertiesConfig.getSpectroPassword());

            log.info("Token Input: {} ", authTokenRequest);
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(getSpectroTokenURL());
            HttpEntity<?> entity = new HttpEntity<>(authTokenRequest);
            ResponseEntity<AuthTokenSpectro> result = getRestTemplate().exchange(builder.toUriString(), HttpMethod.POST, entity, AuthTokenSpectro .class);

            log.info("Status Code : {}", result.getStatusCodeValue());
            log.info("Response : {}", result.getBody());

            return result.getBody();
        } catch (Exception e) {
            e.printStackTrace();
            throw new BadRequestException(e.getLocalizedMessage());
        }
    }
}