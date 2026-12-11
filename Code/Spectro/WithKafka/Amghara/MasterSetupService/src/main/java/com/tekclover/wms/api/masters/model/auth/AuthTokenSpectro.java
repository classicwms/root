package com.tekclover.wms.api.masters.model.auth;


import lombok.Data;

@Data
public class AuthTokenSpectro {
        private String token;
        private String expiry;
        private String tokenType;
        private String expiresIn;
    }


