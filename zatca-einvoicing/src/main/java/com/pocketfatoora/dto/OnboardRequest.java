package com.pocketfatoora.dto;

import lombok.Data;

@Data
public class OnboardRequest {
    private String businessName;
    private String vatNumber;
    private String crn;
    private String branchName;
    private String otp;

    private String streetName;
    private String buildingNumber;
    private String district;
    private String city;
    private String postalCode;
}