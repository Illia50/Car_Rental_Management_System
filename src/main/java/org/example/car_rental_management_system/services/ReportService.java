package org.example.car_rental_management_system.services;

import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.models.reports.FleetReportRow;
import org.example.car_rental_management_system.models.reports.RevenueReportRow;
import org.example.car_rental_management_system.repositories.ReportRepository;
import org.example.car_rental_management_system.util.CsvWriter;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Builds the topic reports and exports them to CSV. */
public class ReportService {
    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    public List<RevenueReportRow> revenueByVehicleType(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return reportRepository.revenueByVehicleType(from, to);
    }

    public List<FleetReportRow> fleetPerformance(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return reportRepository.fleetPerformance(from, to);
    }

    public void exportRevenue(List<RevenueReportRow> rows, Path file) throws IOException {
        CsvWriter.write(file,
                List.of("Vehicle type", "Rentals", "Rental days", "Rental revenue", "Extra charges", "Total revenue"),
                rows.stream().map(r -> List.of(r.vehicleType(), String.valueOf(r.rentals()),
                        String.valueOf(r.rentalDays()), amount(r.rentalRevenue()), amount(r.extraCharges()),
                        amount(r.totalRevenue()))).toList());
    }

    public void exportFleet(List<FleetReportRow> rows, Path file) throws IOException {
        CsvWriter.write(file,
                List.of("Plate", "Vehicle", "Type", "Rentals", "Days rented", "Revenue", "Maintenance cost",
                        "Damage cost", "Net result"),
                rows.stream().map(r -> List.of(r.plateNumber(), r.vehicle(), r.vehicleType(),
                        String.valueOf(r.rentals()), String.valueOf(r.daysRented()), amount(r.revenue()),
                        amount(r.maintenanceCost()), amount(r.damageCost()), amount(r.net()))).toList());
    }

    private static String amount(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static void validatePeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ValidationException("Select both report dates.");
        }
        if (from.isAfter(to)) {
            throw new ValidationException("'From' date must not be after 'To' date.");
        }
    }
}
