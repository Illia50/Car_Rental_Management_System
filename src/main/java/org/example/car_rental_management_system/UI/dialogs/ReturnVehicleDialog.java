package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.interfaces.Chargeable;
import org.example.car_rental_management_system.models.rentals.Rental;
import org.example.car_rental_management_system.models.rentals.ReturnSummary;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.services.PricingService;
import org.example.car_rental_management_system.services.RentalService;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.LocalDate;

/** Dialog form 5: return a rented vehicle and calculate the final price. */
public class ReturnVehicleDialog extends FormDialog<ReturnSummary> {
    private final RentalService rentalService;
    private final Rental rental;
    private final DatePicker returnDate = datePicker(LocalDate.now());
    private final TextField endMileage = textField("", "km on the odometer");
    private final TextField battery = textField("100", "0-100");
    private final boolean electric;

    public ReturnVehicleDialog(Window owner, RentalService rentalService, Rental rental, Vehicle vehicle) {
        super(owner, "Return vehicle", "Rental #" + rental.getId() + ": " + rental.getVehicleDisplayName());
        this.rentalService = rentalService;
        this.rental = rental;
        this.electric = vehicle instanceof Chargeable;

        Label info = new Label(String.format(
                "Customer: %s%nPlanned return: %s%nStart mileage: %d km (included: %d km per day)",
                rental.getCustomerName(), rental.getPlannedEndDate(), rental.getStartMileage(),
                PricingService.INCLUDED_KM_PER_DAY));
        info.getStyleClass().add("quote-box");
        info.setMaxWidth(Double.MAX_VALUE);
        addFullWidth(info);
        addRow("Return date", returnDate);
        addRow("End mileage (km)", endMileage);
        if (electric) {
            addRow("Battery level (%)", battery);
            addFullWidth(new Label("Below " + Chargeable.REQUIRED_RETURN_LEVEL + " % a charging fee is added."));
        }
        setOkText("Return vehicle");
    }

    @Override
    protected ReturnSummary submit() {
        Integer batteryLevel = electric ? parseInt(battery, "Battery level") : null;
        return rentalService.returnVehicle(rental.getId(), date(returnDate, "Return date"),
                parseInt(endMileage, "End mileage"), batteryLevel);
    }
}
