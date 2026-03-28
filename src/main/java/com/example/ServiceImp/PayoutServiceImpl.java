package com.example.ServiceImp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.DTO.*;
import com.example.Entity.*;
import com.example.Repository.*;
import com.example.Service.PayoutService;

@Service
public class PayoutServiceImpl implements PayoutService {

    private final ItemsRepository itemsRepo;
    private final SenderBatchHeaderRepository senderBatchHeaderRepository;
    private final AmountRepository amountRepository;
    private final AlternateNotificationMethodRepository altRepo;
    private final PhoneRepository phoneRepository;

    @Autowired
    public PayoutServiceImpl(
            ItemsRepository itemsRepo,
            SenderBatchHeaderRepository senderBatchHeaderRepository,
            PhoneRepository phoneRepository,
            AlternateNotificationMethodRepository altRepo,
            AmountRepository amountRepository) {

        this.itemsRepo = itemsRepo;
        this.senderBatchHeaderRepository = senderBatchHeaderRepository;
        this.phoneRepository = phoneRepository;
        this.altRepo = altRepo;
        this.amountRepository = amountRepository;
    }

    @Override
    public createResponseDTO createPayout(createRequestDTO requestDTO) {

        
        //  SAVE BATCH HEADER
      
        SenderBatchHeaderRequestDTO senderDTO = requestDTO.getSenderBatchHeader();

        SenderBatchHeader senderEntity = new SenderBatchHeader();
        senderEntity.setSenderBatchId(senderDTO.getSenderBatchId());
        senderEntity.setEmailSubject(senderDTO.getEmailSubject());
        senderEntity.setEmailMessage(senderDTO.getEmailMessage());
        senderEntity.setRecipientType(senderDTO.getRecipientType());
        senderEntity.setNote(senderDTO.getNote());

        senderBatchHeaderRepository.save(senderEntity);

       
        //  PROCESS ITEMS LIST
       
        List<ItemsRequestDTO> itemsList = requestDTO.getItems();

        if (itemsList != null) {
            for (ItemsRequestDTO itemDTO : itemsList) {

                Items item = new Items();

                
                item.setRecipientType(itemDTO.getRecipient_type());
                item.setNote(itemDTO.getNote());
                item.setReceiver(itemDTO.getReceiver());
                item.setSenderItemId(itemDTO.getSender_item_id());
                item.setRecipientWallet(itemDTO.getRecipient_wallet());
                item.setNotificationLanguage(itemDTO.getNotification_language());
                item.setPurpose(itemDTO.getPurpose());
                item.setSenderBatchHeader(senderEntity);

                
                // AMOUNT
                
                if (itemDTO.getAmount() != null) {
                    Amount amount = new Amount();
                    amount.setCurrency(itemDTO.getAmount().getCurrency());
                    amount.setValue(itemDTO.getAmount().getValue());

                    amountRepository.save(amount);
                    item.setAmount(amount);
                }

                
                // PHONE + ALT NOTIFICATION
                
                if (itemDTO.getAlternate_notification_method() != null &&
                        itemDTO.getAlternate_notification_method().getPhone() != null) {

                    Phone phone = new Phone();
                    phone.setCountryCode(
                            itemDTO.getAlternate_notification_method()
                                    .getPhone()
                                    .getCountryCode());
                    phone.setNationalNumber(
                            itemDTO.getAlternate_notification_method()
                                    .getPhone()
                                    .getNationalNumber());

                    phone.setExtensionNumber(
                            itemDTO.getAlternate_notification_method().getPhone().getExtensionNumber());

                    phoneRepository.save(phone);

                    AlternateNotificationMethod alt = new AlternateNotificationMethod();
                    alt.setPhone(phone);

                    altRepo.save(alt);
                    item.setAlternateNotificationMethod(alt);
                }

                
                // SAVE ITEM
               
                item.setTransactionStatus("UNCLAIMED");
                itemsRepo.save(item);
            }
        }

        //  BUILD RESPONSE
       

        // LINK 
        LinkResponseDTO link = new LinkResponseDTO();
        link.setHref("/v1/payouts/" + senderEntity.getSenderBatchId());
        link.setRel("self");
        link.setMethod("GET");

        // SENDER RESPONSE dto
        SenderBatchHeaderResponseDTO senderRes = new SenderBatchHeaderResponseDTO();
        senderRes.setSenderBatchId(senderDTO.getSenderBatchId());
        senderRes.setEmailSubject(senderDTO.getEmailSubject());
        senderRes.setEmailMessage(senderDTO.getEmailMessage());
        senderRes.setRecipientType(senderDTO.getRecipientType());
        senderRes.setNote(senderDTO.getNote());

        // BATCH HEADER
        BatchHeaderResponseDTO batchHeader = new BatchHeaderResponseDTO();
        batchHeader.setPayoutBatchId(senderEntity.getSenderBatchId());
        batchHeader.setBatchStatus("PENDING");
        batchHeader.setTimeCreated(LocalDateTime.now().toString());
        batchHeader.setSenderBatchHeader(senderRes);

        // FINAL RESPONSE 
        createResponseDTO response = new createResponseDTO(null, null);
        response.setLinks(link);
        response.setBatchHeader(batchHeader);

        return response;
    }

    @Override
    public ShowPayoutBatchResponseDTO getBatchDetails(String payoutBatchId) {

       
        // FETCH BATCH
        
        SenderBatchHeader sender = senderBatchHeaderRepository.findBySenderBatchId(payoutBatchId);

        if (sender == null) {
            throw new RuntimeException("Batch not found");
        }

        
        // FETCH ITEMS
        
        List<Items> itemsList = itemsRepo.findBySenderBatchHeader(sender);

        List<ItemsResponseDTO> itemResponses = new ArrayList<>();

        for (Items item : itemsList) {

            ItemsResponseDTO itemRes = new ItemsResponseDTO();

            itemRes.setPayoutItemId(item.getId().toString());
            itemRes.setTransactionId(UUID.randomUUID().toString());
            itemRes.setActivityId(UUID.randomUUID().toString());
            itemRes.setTransactionStatus("SUCCESS");
            itemRes.setTimeProcessed(LocalDateTime.now().toString());

            
            // LINKS
           
            LinkResponseDTO link = new LinkResponseDTO();
            link.setHref("/v1/payments/payouts-item/" + item.getId());
            link.setRel("item");
            link.setMethod("GET");

            List<LinkResponseDTO> linkList = new ArrayList<>();
            linkList.add(link);
            itemRes.setLinks(linkList);

           
            // PAYOUT ITEM
           
            PayoutItemResponseDTO payoutItem = new PayoutItemResponseDTO();

            payoutItem.setNote(item.getNote());
            payoutItem.setReceiver(item.getReceiver());
            payoutItem.setSenderItemId(item.getSenderItemId());
            payoutItem.setRecipientType(item.getRecipientType());
            payoutItem.setRecipientWallet(item.getRecipientWallet());
            payoutItem.setPurpose(item.getPurpose());

            if (item.getAmount() != null) {
                AmountResponseDTO amt = new AmountResponseDTO();
                amt.setCurrency(item.getAmount().getCurrency());
                amt.setValue(item.getAmount().getValue());
                payoutItem.setAmount(amt);
            }

            itemRes.setPayoutItem(payoutItem);

            
            // FEES
           
            PayoutItemFeesResponseDTO fee = new PayoutItemFeesResponseDTO();
            fee.setCurrency("USD");
            fee.setValue("0.25");
            itemRes.setPayoutItemFee(fee);

            
            // CURRENCY CONVERSION
            
            CurrencyConversionResponseDTO conversion = new CurrencyConversionResponseDTO();

            FromAmountResponseDTO from = new FromAmountResponseDTO();
            from.setCurrency("USD");
            from.setValue("80");

            ToAmountResponseDTO to = new ToAmountResponseDTO();
            to.setCurrency("USD");
            to.setValue("70");

            conversion.setExchangeRate("USD");
            conversion.setFromAmount(from);
            conversion.setToAmount(to);

            itemRes.setCurrencyConversion(conversion);

            itemResponses.add(itemRes);
        }

        
        // SENDER HEADER
        
        SenderBatchHeaderResponseDTO senderRes = new SenderBatchHeaderResponseDTO();
        senderRes.setSenderBatchId(sender.getSenderBatchId());
        senderRes.setEmailSubject(sender.getEmailSubject());
        senderRes.setEmailMessage(sender.getEmailMessage());
        senderRes.setRecipientType(sender.getRecipientType());

        
        // BATCH HEADER
        
        BatchHeaderResponseDTO batchHeader = new BatchHeaderResponseDTO();
        batchHeader.setPayoutBatchId(sender.getSenderBatchId());
        batchHeader.setBatchStatus("SUCCESS");
        batchHeader.setTimeCreated(LocalDateTime.now().toString());
        batchHeader.setSenderBatchHeader(senderRes);

        
        // LINKS
        
        List<LinkResponseDTO> links = new ArrayList<>();

        LinkResponseDTO selfLink = new LinkResponseDTO();
        selfLink.setHref("/v1/payments/payouts/" + payoutBatchId);
        selfLink.setRel("self");
        selfLink.setMethod("GET");

        links.add(selfLink);

        
        // FINAL RESPONSE
       
        ShowPayoutBatchResponseDTO response = new ShowPayoutBatchResponseDTO();

        response.setTotalItems(itemResponses.size());
        response.setTotalPages(1);
        response.setItems(itemResponses);
        response.setLinks(links);
        response.setBatchHeader(batchHeader);

        return response;
    }

    @Override
    public ShowPayoutItemResponseDTO getPayoutItemDetails(String payoutItemId) {

       
        // FETCH ITEM
        
        Items item = itemsRepo.findById(UUID.fromString(payoutItemId))
                .orElseThrow(() -> new RuntimeException("Payout item not found: " + payoutItemId));

        SenderBatchHeader sender = item.getSenderBatchHeader();

        
        //  PAYOUT ITEM
        
        PayoutItemResponseDTO payoutItem = new PayoutItemResponseDTO();
        payoutItem.setNote(item.getNote());
        payoutItem.setReceiver(item.getReceiver());
        payoutItem.setSenderItemId(item.getSenderItemId());
        payoutItem.setRecipientType(item.getRecipientType());
        payoutItem.setRecipientWallet(item.getRecipientWallet());
        payoutItem.setPurpose(item.getPurpose());

        if (item.getAmount() != null) {
            AmountResponseDTO amt = new AmountResponseDTO();
            amt.setCurrency(item.getAmount().getCurrency());
            amt.setValue(item.getAmount().getValue());
            payoutItem.setAmount(amt);
        }

        
        // FEES
        
        AmountResponseDTO fee = new AmountResponseDTO();
        fee.setCurrency("USD");
        fee.setValue("0.35");

       
        // CURRENCY CONVERSION
        
        CurrencyConversionResponseDTO conversion = new CurrencyConversionResponseDTO();

        FromAmountResponseDTO from = new FromAmountResponseDTO();
        from.setCurrency(item.getAmount() != null ? item.getAmount().getCurrency() : "USD");
        from.setValue(item.getAmount() != null ? item.getAmount().getValue() : "0.00");

        ToAmountResponseDTO to = new ToAmountResponseDTO();
        to.setCurrency(item.getAmount() != null ? item.getAmount().getCurrency() : "USD");
        to.setValue(item.getAmount() != null ? item.getAmount().getValue() : "0.00");

        conversion.setExchangeRate("1.0");
        conversion.setFromAmount(from);
        conversion.setToAmount(to);

       
        // LINKS
        
        LinkResponseDTO selfLink = new LinkResponseDTO();
        selfLink.setHref("/v1/payments/payouts-item/" + item.getId());
        selfLink.setRel("self");
        selfLink.setMethod("GET");

        LinkResponseDTO batchLink = new LinkResponseDTO();
        batchLink.setHref("/v1/payments/payouts/" + sender.getSenderBatchId());
        batchLink.setRel("batch");
        batchLink.setMethod("GET");

        
        // BUILD FINAL RESPONSE
        
        ShowPayoutItemResponseDTO response = new ShowPayoutItemResponseDTO();
        response.setPayoutItemId(item.getId().toString());
        response.setTransactionId(UUID.randomUUID().toString());
        response.setActivityId(UUID.randomUUID().toString());
        response.setPayoutBatchId(sender.getSenderBatchId());
        response.setSenderBatchId(sender.getSenderBatchId());
        response.setTimeProcessed(LocalDateTime.now().toString());
        response.setTransactionStatus("SUCCESS");
        response.setPayoutItemFee(fee);
        response.setPayoutItem(payoutItem);
        response.setCurrencyConversion(conversion);
        response.setLinks(List.of(selfLink, batchLink));
        

        return response;
    }

    @Override
    public CancelResponseDTO cancelPayout(String payoutItemId) {

        
        //  FETCH ITEM
        
        Items item = itemsRepo.findById(UUID.fromString(payoutItemId))
                .orElseThrow(() -> new RuntimeException("Payout item not found: " + payoutItemId));

        SenderBatchHeader sender = item.getSenderBatchHeader();

        
        // CHECK STATUS — only UNCLAIMED can be cancelled
        
        if (!"UNCLAIMED".equals(item.getTransactionStatus())) {
            throw new RuntimeException(
                    "Cannot cancel payout item. Only UNCLAIMED items can be cancelled. " +
                            "Current status: " + item.getTransactionStatus());
        }

        
        // UPDATE STATUS TO RETURNED
        
        item.setTransactionStatus("RETURNED");
        itemsRepo.save(item);

     
        //  PAYOUT ITEM
       
        PayoutItemResponseDTO payoutItem = new PayoutItemResponseDTO();
        payoutItem.setNote(item.getNote());
        payoutItem.setReceiver(item.getReceiver());
        payoutItem.setSenderItemId(item.getSenderItemId());
        payoutItem.setRecipientType(item.getRecipientType());
        payoutItem.setRecipientWallet(item.getRecipientWallet());
        payoutItem.setPurpose(item.getPurpose());

        if (item.getAmount() != null) {
            AmountResponseDTO amt = new AmountResponseDTO();
            amt.setCurrency(item.getAmount().getCurrency());
            amt.setValue(item.getAmount().getValue());
            payoutItem.setAmount(amt);
        }

       
        //  FEES
        
        AmountResponseDTO fee = new AmountResponseDTO();
        fee.setCurrency("USD");
        fee.setValue("0.35");

        
        //  CURRENCY CONVERSION
        
        CurrencyConversionResponseDTO conversion = new CurrencyConversionResponseDTO();

        FromAmountResponseDTO from = new FromAmountResponseDTO();
        from.setCurrency(item.getAmount() != null ? item.getAmount().getCurrency() : "USD");
        from.setValue(item.getAmount() != null ? item.getAmount().getValue() : "0.00");

        ToAmountResponseDTO to = new ToAmountResponseDTO();
        to.setCurrency(item.getAmount() != null ? item.getAmount().getCurrency() : "USD");
        to.setValue(item.getAmount() != null ? item.getAmount().getValue() : "0.00");

        conversion.setExchangeRate("1.0");
        conversion.setFromAmount(from);
        conversion.setToAmount(to);

        
        //  LINKS
        
        LinkResponseDTO selfLink = new LinkResponseDTO();
        selfLink.setHref("/v1/payments/payouts-item/" + item.getId());
        selfLink.setRel("self");
        selfLink.setMethod("GET");

        LinkResponseDTO batchLink = new LinkResponseDTO();
        batchLink.setHref("/v1/payments/payouts/" + sender.getSenderBatchId());
        batchLink.setRel("batch");
        batchLink.setMethod("GET");

        
        //  BUILD FINAL RESPONSE
        
        CancelResponseDTO response = new CancelResponseDTO();
        response.setPayoutItemId(item.getId().toString());
        response.setTransactionId(UUID.randomUUID().toString());
        response.setActivityId(UUID.randomUUID().toString());
        response.setPayoutBatchId(sender.getSenderBatchId());
        response.setSenderBatchId(sender.getSenderBatchId());
        response.setTimeProcessed(LocalDateTime.now().toString());
        response.setTransactionStatus("RETURNED"); 
        response.setPayoutItemFee(fee);
        response.setPayoutItem(payoutItem);
        response.setCurrencyConversion(conversion);
        response.setLinks(List.of(selfLink, batchLink));
       
        return response;
    }

}
