package com.example.DTO;

import com.example.Entity.SenderBatchHeader;

import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Data;

@Data
public class ItemsRequestDTO {

    private String recipient_type;
    private String note;
    private String receiver;
    private String sender_item_id;
    private String recipient_wallet;

    private AmountRequestDTO amount;

    private AlternateNotificationMethodRequestDTO alternate_notification_method;

    private String notification_language;

    private ApplicationContextRequestDTO application_context;

    private String purpose;

    @ManyToOne
    @JoinColumn(name = "batch_id")
    private SenderBatchHeader senderBatchHeader;

}