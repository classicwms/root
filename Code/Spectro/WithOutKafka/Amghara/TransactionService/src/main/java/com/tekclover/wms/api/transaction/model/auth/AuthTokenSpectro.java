package com.tekclover.wms.api.transaction.model.auth;


import lombok.Data;

@Data
public class AuthTokenSpectro {
        private String token;
        private String expiry;
        private String tokenType;
        private Integer expiresIn;
    }


