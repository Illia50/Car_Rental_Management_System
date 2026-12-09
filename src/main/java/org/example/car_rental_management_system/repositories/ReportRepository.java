package org.example.car_rental_management_system.repositories;

import org.example.car_rental_management_system.models.reports.FleetReportRow;
import org.example.car_rental_management_system.models.reports.RevenueReportRow;

import java.time.LocalDate;
import java.util.List;

/** Read-only aggregate queries used by reports. */
public interface ReportRepository {
    List<RevenueReportRow> revenueByVehicleType(LocalDate from, LocalDate to);

    List<FleetReportRow> fleetPerformance(LocalDate from, LocalDate to);
}
