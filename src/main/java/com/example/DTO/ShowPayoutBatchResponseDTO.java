package com.example.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShowPayoutBatchResponseDTO {

    private Integer totalItems;
    private Integer totalPages;

    private List<ItemsResponseDTO> items;

    private ErrorResponseDTO errors;

    private List<LinkResponseDTO> links;

    private BatchHeaderResponseDTO batchHeader;
}