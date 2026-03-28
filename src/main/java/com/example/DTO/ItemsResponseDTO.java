package com.example.DTO;

import lombok.Data;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ItemsResponseDTO {

    private String payoutItemId;
    private String transactionId;
    private String activityId;
    private String timeProcessed;

    private List<LinkResponseDTO> links;

    private String transactionStatus;

    private PayoutItemFeesResponseDTO payoutItemFee;

    private PayoutItemResponseDTO payoutItem;

    private CurrencyConversionResponseDTO currencyConversion;
}


/*
public String getSenderItemId() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getSenderItemId'");
    }
*/