
package com.example.Repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.Entity.Items;
import com.example.Entity.SenderBatchHeader;

public interface ItemsRepository extends JpaRepository<Items, UUID> {

  List<Items> findBySenderBatchHeader(SenderBatchHeader senderBatchHeader);

    
    
}
