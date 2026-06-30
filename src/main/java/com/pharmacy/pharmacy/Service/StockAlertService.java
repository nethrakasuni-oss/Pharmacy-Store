package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.StockAlert;
import java.util.List;

// Defines the contract for managing stock alerts
public interface StockAlertService {


    List<StockAlert> getUnacknowledgedAlerts();


    long getUnacknowledgedAlertCount();


    void acknowledgeAlert(Long alertId);
}