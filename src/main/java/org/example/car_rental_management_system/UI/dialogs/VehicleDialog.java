package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.exceptions.ValidationException;
import org.example.car_rental_management_system.models.vehicles.Car;
import org.example.car_rental_management_system.models.vehicles.ElectricCar;
import org.example.car_rental_management_system.models.vehicles.Motorcycle;
import org.example.car_rental_management_system.models.vehicles.Transmission;
import org.example.car_rental_management_system.models.vehicles.Van;
import org.example.car_rental_management_system.models.vehicles.Vehicle;
import org.example.car_rental_management_system.models.vehicles.VehicleStatus;
import org.example.car_rental_management_system.models.vehicles.VehicleType;
import org.example.car_rental_management_system.services.VehicleService;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.Year;

/**
 * Dialog form 2: add / edit a vehicle. The type-specific fields change with the selected vehicle type.
 */
public class VehicleDialog extends FormDialog<Vehicle> {
    private final VehicleService vehicleService;
    private final Vehicle existing;

    private final ComboBox<VehicleType> type = new ComboBox<>();
    private final TextField plate = textField("", "e.g. ABC123");
    private final TextField brand = textField("", "e.g. Toyota");
    private final TextField model = textField("", "e.g. Corolla");
    private final TextField year = textField(String.valueOf(Year.now().getValue()), "e.g. 2022");
    private final TextField dailyRate = textField("", "EUR per day, e.g. 35");
    private final TextField mileage = textField("0", "km");
    private final TextField lastService = textField("0", "km at last service");
    private final ComboBox<VehicleStatus> status = new ComboBox<>();

    private final TextField seats = textField("5", "2-9");
    private final ComboBox<Transmission> transmission = new ComboBox<>();
    private final TextField battery = textField("50", "kWh");
    private final TextField range = textField("300", "km");
    private final TextField cargo = textField("8", "m3");
    private final TextField maxLoad = textField("1000", "kg");
    private final TextField engine = textField("125", "cc");

    private final FormRow seatsRow;
    private final FormRow transmissionRow;
    private final FormRow batteryRow;
    private final FormRow rangeRow;
    private final FormRow cargoRow;
    private final FormRow maxLoadRow;
    private final FormRow engineRow;

    public VehicleDialog(Window owner, VehicleService vehicleService, Vehicle existing) {
        super(owner, existing == null ? "New vehicle" : "Edit vehicle",
                existing == null ? "Register a new vehicle in the fleet" : existing.getDisplayName());
        this.vehicleService = vehicleService;
        this.existing = existing;

        type.getItems().setAll(VehicleType.values());
        type.setValue(VehicleType.CAR);
        transmission.getItems().setAll(Transmission.values());
        transmission.setValue(Transmission.MANUAL);
        status.getItems().setAll(VehicleStatus.AVAILABLE, VehicleStatus.MAINTENANCE, VehicleStatus.RETIRED);
        status.setValue(VehicleStatus.AVAILABLE);

        addRow("Vehicle type", type);
        addRow("Plate number", plate);
        addRow("Brand", brand);
        addRow("Model", model);
        addRow("Production year", year);
        addRow("Daily rate (EUR)", dailyRate);
        addRow("Mileage (km)", mileage);
        addRow("Mileage at last service", lastService);
        addRow("Status", status);
        seatsRow = addRow("Seats", seats);
        transmissionRow = addRow("Transmission", transmission);
        batteryRow = addRow("Battery capacity (kWh)", battery);
        rangeRow = addRow("Range (km)", range);
        cargoRow = addRow("Cargo volume (m3)", cargo);
        maxLoadRow = addRow("Max load (kg)", maxLoad);
        engineRow = addRow("Engine (cc)", engine);

        if (existing != null) {
            fill(existing);
        }
        type.valueProperty().addListener((obs, old, value) -> updateTypeFields());
        updateTypeFields();
    }

    private void fill(Vehicle v) {
        type.setValue(v.getType());
        type.setDisable(true);
        plate.setText(v.getPlateNumber());
        brand.setText(v.getBrand());
        model.setText(v.getModel());
        year.setText(String.valueOf(v.getProductionYear()));
        dailyRate.setText(String.valueOf(v.getDailyRate()));
        mileage.setText(String.valueOf(v.getMileage()));
        lastService.setText(String.valueOf(v.getLastServiceMileage()));
        if (v.getStatus() == VehicleStatus.RENTED) {
            status.getItems().setAll(VehicleStatus.RENTED);
            status.setDisable(true);
        }
        status.setValue(v.getStatus());
        if (v instanceof Car car) {
            seats.setText(String.valueOf(car.getSeats()));
            transmission.setValue(car.getTransmission());
        }
        if (v instanceof ElectricCar ev) {
            battery.setText(String.valueOf(ev.getBatteryCapacityKwh()));
            range.setText(String.valueOf(ev.getRangeKm()));
        } else if (v instanceof Van van) {
            cargo.setText(String.valueOf(van.getCargoVolumeM3()));
            maxLoad.setText(String.valueOf(van.getMaxLoadKg()));
        } else if (v instanceof Motorcycle m) {
            engine.setText(String.valueOf(m.getEngineCc()));
        }
    }

    private void updateTypeFields() {
        VehicleType t = type.getValue();
        boolean car = t == VehicleType.CAR || t == VehicleType.ELECTRIC_CAR;
        seatsRow.setVisible(car);
        transmissionRow.setVisible(t == VehicleType.CAR);
        batteryRow.setVisible(t == VehicleType.ELECTRIC_CAR);
        rangeRow.setVisible(t == VehicleType.ELECTRIC_CAR);
        cargoRow.setVisible(t == VehicleType.VAN);
        maxLoadRow.setVisible(t == VehicleType.VAN);
        engineRow.setVisible(t == VehicleType.MOTORCYCLE);
        resize();
    }

    @Override
    protected Vehicle submit() {
        Vehicle v = selected(type, "Vehicle type").newInstance();
        if (existing != null) {
            v.setId(existing.getId());
        }
        v.setPlateNumber(plate.getText());
        v.setBrand(brand.getText());
        v.setModel(model.getText());
        v.setProductionYear(parseInt(year, "Production year"));
        v.setDailyRate(parseDouble(dailyRate, "Daily rate"));
        v.setMileage(parseInt(mileage, "Mileage"));
        v.setLastServiceMileage(parseInt(lastService, "Mileage at last service"));
        if (v.getLastServiceMileage() > v.getMileage()) {
            throw new ValidationException("Mileage at last service cannot be higher than the current mileage.");
        }
        v.setStatus(selected(status, "Status"));
        if (v instanceof Car car) {
            car.setSeats(parseInt(seats, "Seats"));
            car.setTransmission(selected(transmission, "Transmission"));
        }
        if (v instanceof ElectricCar ev) {
            ev.setBatteryCapacityKwh(parseDouble(battery, "Battery capacity"));
            ev.setRangeKm(parseInt(range, "Range"));
        } else if (v instanceof Van van) {
            van.setCargoVolumeM3(parseDouble(cargo, "Cargo volume"));
            van.setMaxLoadKg(parseInt(maxLoad, "Max load"));
        } else if (v instanceof Motorcycle m) {
            m.setEngineCc(parseInt(engine, "Engine"));
        }
        return vehicleService.save(v);
    }
}
