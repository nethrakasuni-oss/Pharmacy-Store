package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.StockAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockAlertRepository extends JpaRepository<StockAlert, Long> {

    // 1. Fetch all UNACKNOWLEDGED alerts
    List<StockAlert> findByIsAcknowledgedFalseOrderByAlertDateDesc();

    // 🟢 CORRECTED METHOD 🟢
    // Finds alerts by traversing StockAlert.product and checking its primary key, productId.
    List<StockAlert> findByProductProductIdAndIsAcknowledgedFalse(Long productId);

    // Counts the number of StockAlert entities where isAcknowledged is false.
    long countByIsAcknowledgedFalse();
}