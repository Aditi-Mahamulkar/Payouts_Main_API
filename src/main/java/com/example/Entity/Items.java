package com.example.Entity;

import java.util.UUID;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "items")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Items {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "recipient_type")
    private String recipientType;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @Column(name = "receiver")
    private String receiver;

    @Column(name = "sender_item_id")
    private String senderItemId;

    @Column(name = "recipient_wallet")
    private String recipientWallet;

    @Column(name = "notification_language")
    private String notificationLanguage;

    @Column(name = "purpose")
    private String purpose;

    @OneToOne
    @JoinColumn(name = "amount_id")
    private Amount amount;

    @OneToOne
    @JoinColumn(name = "alternate_notification_method_id")
    private AlternateNotificationMethod alternateNotificationMethod;

    @OneToOne
    @JoinColumn(name = "application_context_id")
    private ApplicationContext applicationContext;


    @ManyToOne
    @JoinColumn(name = "batch_id")
    private SenderBatchHeader senderBatchHeader;


    @Column(name = "transaction_status")
    private String transactionStatus;

}