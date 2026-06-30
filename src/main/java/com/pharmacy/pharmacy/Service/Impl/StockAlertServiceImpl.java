package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.StockAlert;
import com.pharmacy.pharmacy.Repository.StockAlertRepository;
import com.pharmacy.pharmacy.Service.StockAlertService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Transactional
public class StockAlertServiceImpl implements StockAlertService {

    @Autowired
    private StockAlertRepository stockAlertRepository;

    @Override
    @Transactional(readOnly = true)
    public List<StockAlert> getUnacknowledgedAlerts() {
        // Uses the custom method defined in StockAlertRepository
        return stockAlertRepository.findByIsAcknowledgedFalseOrderByAlertDateDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnacknowledgedAlertCount() {
        // Uses the custom count method provided by Spring Data JPA convention
        return stockAlertRepository.countByIsAcknowledgedFalse();
    }

    @Override
    public void acknowledgeAlert(Long alertId) {
        StockAlert alert = stockAlertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Stock Alert not found with ID: " + alertId));

        // Only update if it hasn't been acknowledged already
        if (!alert.isAcknowledged()) {
            alert.setAcknowledged(true);
            stockAlertRepository.save(alert);
        }
    }
}