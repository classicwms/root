package com.tekclover.wms.api.transaction.service;

import java.util.Arrays;

import com.tekclover.wms.api.transaction.model.auth.*;
import org.apache.commons.codec.binary.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.tekclover.wms.api.transaction.config.PropertiesConfig;
import com.tekclover.wms.api.transaction.controller.exception.BadRequestException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
public class AuthTokenService {

	@Autowired
	PropertiesConfig propertiesConfig;

	private String getSpectroTokenURL () {
		return propertiesConfig.getSpectroAccessTokenUrl();
	}

	/**
	 * Returns RestTemplate Object
	 * @return
	 */
	public RestTemplate getRestTemplate() {
		RestTemplate restTemplate = new RestTemplate();

		// Object Convertor
		MappingJackson2HttpMessageConverter mappingJackson2HttpMessageConverter = new MappingJackson2HttpMessageConverter();
		mappingJackson2HttpMessageConverter
				.setSupportedMediaTypes(Arrays.asList(MediaType.APPLICATION_JSON, MediaType.APPLICATION_OCTET_STREAM));
		restTemplate.getMessageConverters().add(mappingJackson2HttpMessageConverter);
		return restTemplate;
	}

	/**
	 * 
	 * @param apiUrl
	 * @param clientId
	 * @param clientSecretKey
	 * @param grantType
	 * @param oauthUserName
	 * @param oauthPassword
	 * @return
	 */
	private AuthToken generateOAuthToken(String apiUrl, String clientId, String clientSecretKey, String grantType,
			String oauthUserName, String oauthPassword) {
		// Client Id and Client Secret Key to be sent as part of header for
		// authentication
		String credentials = clientId + ":" + clientSecretKey;
		String encodedCredentials = new String(Base64.encodeBase64(credentials.getBytes()));

		RestTemplate restTemplate = new RestTemplate();

		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
		headers.add("Authorization", "Basic " + encodedCredentials);

		HttpEntity<String> request = new HttpEntity<String>(headers);
		String accessTokenUrl = apiUrl;

		// AuthToken URL dynamically
		if (apiUrl.equalsIgnoreCase("wms-masters-service")) {
			accessTokenUrl = propertiesConfig.getMastersAccessTokenUrl();
		} else if (apiUrl.equalsIgnoreCase("wms-idmaster-service")) {
			accessTokenUrl = propertiesConfig.getIdmasterAccessTokenUrl();
		} else if (apiUrl.equalsIgnoreCase("wms-connector-service")) {
			accessTokenUrl = propertiesConfig.getConnectorAccessTokenUrl();
		} else {
			log.info("The given URL is not available. Quiting.");
			throw new BadRequestException("The given URL is not available. Quiting");
		}

//		log.info("Access token url: " + accessTokenUrl);
		accessTokenUrl += "?grant_type=" + grantType + "&username=" + oauthUserName + "&password=" + oauthPassword;
		log.info("accessTokenUrl : " + accessTokenUrl);

		ResponseEntity<AuthToken> response = restTemplate.exchange(accessTokenUrl, HttpMethod.POST, request, AuthToken.class);
//		log.info("Access Token Response ---------" + response.getBody());
		return response.getBody();
	}


    private AuthTokenSpectro generateOAuthTokenSpectro(AuthTokenRequest authTokenRequest) {
        // Client Id and Client Secret Key to be sent as part of header for
        // authentication
        String credentials = authTokenRequest.getClientId() + ":" + authTokenRequest.getClientSecretKey();
        String encodedCredentials = new String(Base64.encodeBase64(credentials.getBytes()));

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
        headers.add("Authorization", "Basic " + encodedCredentials);

        HttpEntity<String> request = new HttpEntity<String>(headers);
        String accessTokenUrl = authTokenRequest.getApiName();

        // AuthToken URL dynamically
        if (authTokenRequest.getApiName().equalsIgnoreCase("wms-masters-service")) {
            accessTokenUrl = propertiesConfig.getMastersAccessTokenUrl();
        } else if (authTokenRequest.getApiName().equalsIgnoreCase("wms-idmaster-service")) {
            accessTokenUrl = propertiesConfig.getIdmasterAccessTokenUrl();
        } else if (authTokenRequest.getApiName().equalsIgnoreCase("wms-connector-service")) {
            accessTokenUrl = propertiesConfig.getConnectorAccessTokenUrl();
        } else if (authTokenRequest.getApiName().equalsIgnoreCase("spectro-ams-service")){
            accessTokenUrl = propertiesConfig.getSpectroAccessTokenUrl();
        } else {
            log.info("The given URL is not available. Quiting.");
            throw new BadRequestException("The given URL is not available. Quiting");
        }

//		log.info("Access token url: " + accessTokenUrl);
        accessTokenUrl += "?grant_type=" + authTokenRequest.getGrantType() + "&username=" + authTokenRequest.getOauthUserName() + "&password=" + authTokenRequest.getOauthPassword();
        log.info("accessTokenUrl : " + accessTokenUrl);

        ResponseEntity<AuthTokenSpectro> response = restTemplate.exchange(accessTokenUrl, HttpMethod.POST, request, AuthTokenSpectro.class);
//		log.info("Access Token Response ---------" + response.getBody());
        return response.getBody();
    }

	/**
	 * 
	 * @param authTokenRequest
	 * @return
	 */
	public AuthToken getAuthToken(AuthTokenRequest authTokenRequest) {
		return generateOAuthToken(authTokenRequest.getApiName(), authTokenRequest.getClientId(),
				authTokenRequest.getClientSecretKey(), authTokenRequest.getGrantType(),
				authTokenRequest.getOauthUserName(), authTokenRequest.getOauthPassword());
	}

//    /**
//     *
//     * @param authTokenRequest
//     * @return
//     */
//    public AuthTokenSpectro getAuthTokenSpectro(AuthTokenRequest authTokenRequest) {
//        return generateOAuthTokenSpectro(authTokenRequest.getApiName(), authTokenRequest.getClientId(),
//                authTokenRequest.getClientSecretKey(), authTokenRequest.getGrantType(),
//                authTokenRequest.getOauthUserName(), authTokenRequest.getOauthPassword());
//    }

	/**
	 * getSetupServiceAuthToken
	 * 
	 * @return
	 */
	public AuthToken getIDMasterServiceAuthToken() {
		// Generate AuthToken for IDMasterService
		AuthTokenRequest authTokenRequest = new AuthTokenRequest();
		authTokenRequest.setApiName("wms-idmaster-service");
		authTokenRequest.setClientId(propertiesConfig.getClientId());
		authTokenRequest.setClientSecretKey(propertiesConfig.getClientSecretKey());
		authTokenRequest.setGrantType(propertiesConfig.getGrantType());
		authTokenRequest.setOauthUserName(propertiesConfig.getUsername());
		authTokenRequest.setOauthPassword(propertiesConfig.getPassword());
		return getAuthToken(authTokenRequest);
	}

	/**
	 * getCommonServiceAuthToken
	 * 
	 * @return
	 */
	public AuthToken getMastersServiceAuthToken() {
		// Generate AuthToken for MastersService
		AuthTokenRequest authTokenRequest = new AuthTokenRequest();
		authTokenRequest.setApiName("wms-masters-service");
		authTokenRequest.setClientId(propertiesConfig.getClientId());
		authTokenRequest.setClientSecretKey(propertiesConfig.getClientSecretKey());
		authTokenRequest.setGrantType(propertiesConfig.getGrantType());
		authTokenRequest.setOauthUserName(propertiesConfig.getUsername());
		authTokenRequest.setOauthPassword(propertiesConfig.getPassword());
		return getAuthToken(authTokenRequest);
	}

	// Generate AuthToken for ConnectorService
	public AuthToken getConnectorServiceAuthToken() {
		AuthTokenRequest authTokenRequest = new AuthTokenRequest();
		authTokenRequest.setApiName("wms-connector-service");
		authTokenRequest.setClientId(propertiesConfig.getClientId());
		authTokenRequest.setClientSecretKey(propertiesConfig.getClientSecretKey());
		authTokenRequest.setGrantType(propertiesConfig.getGrantType());
		authTokenRequest.setOauthUserName(propertiesConfig.getUsername());
		authTokenRequest.setOauthPassword(propertiesConfig.getPassword());
		return getAuthToken(authTokenRequest);
	}


    public AuthTokenSpectro getSpectroAmsServiceAuthToken() {
        // Generate AuthToken for IDMasterService
        AuthTokenRequest authTokenRequest = new AuthTokenRequest();
        authTokenRequest.setApiName("spectro-ams-service");
        authTokenRequest.setClientId(propertiesConfig.getSpectroClientId());
        authTokenRequest.setClientSecretKey(propertiesConfig.getSpectroClientSecretKey());
        authTokenRequest.setGrantType(propertiesConfig.getSpectroGrantType());
        authTokenRequest.setOauthUserName(propertiesConfig.getSpectroUsername());
        authTokenRequest.setOauthPassword(propertiesConfig.getSpectroPassword());
        return generateOAuthTokenSpectro(authTokenRequest);
    }
	/*------------------AX-API----AUTH-TOKEN---------------------------*/
	/**
	 * 
	 * @return
	 */
	public AXAuthToken generateAXOAuthToken() {
		RestTemplate restTemplate = new RestTemplate();
		HttpHeaders headers = new HttpHeaders();
		headers.setAccept(Arrays.asList(MediaType.APPLICATION_JSON));
		
		AXUserAuth axapiUserAuth = new AXUserAuth();
		axapiUserAuth.setUsername(propertiesConfig.getAxapiAccessTokenUsername());
		axapiUserAuth.setPassword(propertiesConfig.getAxapiAccessTokenPassword());
		
		HttpEntity<?> entity = new HttpEntity<>(axapiUserAuth, headers);
		String accessTokenUrl = propertiesConfig.getAxapiAccessTokenUrl();
		log.info("Access token url: " + accessTokenUrl);
		
		ResponseEntity<AXAuthToken> response = 
				restTemplate.exchange(accessTokenUrl, HttpMethod.POST, entity, AXAuthToken.class);
		log.info("Access Token Response ---------" + response.getBody());
		return response.getBody();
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
