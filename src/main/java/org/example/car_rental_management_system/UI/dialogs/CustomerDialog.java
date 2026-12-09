package org.example.car_rental_management_system.UI.dialogs;

import org.example.car_rental_management_system.models.customers.Customer;
import org.example.car_rental_management_system.services.CustomerService;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.LocalDate;

/** Dialog form 3: add / edit a customer. */
public class CustomerDialog extends FormDialog<Customer> {
    private final CustomerService customerService;
    private final Customer existing;

    private final TextField firstName = textField("", "First name");
    private final TextField lastName = textField("", "Last name");
    private final TextField email = textField("", "name@example.com");
    private final TextField phone = textField("", "+370 600 12345");
    private final DatePicker birthDate = datePicker(null);
    private final TextField license = textField("", "Licence number, e.g. LT1234567");
    private final DatePicker licenseExpiry = datePicker(LocalDate.now().plusYears(5));

    public CustomerDialog(Window owner, CustomerService customerService, Customer existing) {
        super(owner, existing == null ? "New customer" : "Edit customer",
                existing == null ? "Register a new customer" : existing.getFullName());
        this.customerService = customerService;
        this.existing = existing;
        addRow("First name", firstName);
        addRow("Last name", lastName);
        addRow("E-mail", email);
        addRow("Phone", phone);
        addRow("Date of birth", birthDate);
        addRow("Driving licence no.", license);
        addRow("Licence valid until", licenseExpiry);
        if (existing != null) {
            firstName.setText(existing.getFirstName());
            lastName.setText(existing.getLastName());
            email.setText(existing.getEmail());
            phone.setText(existing.getPhone());
            birthDate.setValue(existing.getDateOfBirth());
            license.setText(existing.getLicenseNumber());
            licenseExpiry.setValue(existing.getLicenseExpiry());
        }
    }

    @Override
    protected Customer submit() {
        Customer c = new Customer();
        if (existing != null) {
            c.setId(existing.getId());
        }
        c.setFirstName(firstName.getText());
        c.setLastName(lastName.getText());
        c.setEmail(email.getText());
        c.setPhone(phone.getText());
        c.setDateOfBirth(date(birthDate, "Date of birth"));
        c.setLicenseNumber(license.getText());
        c.setLicenseExpiry(date(licenseExpiry, "Licence expiry date"));
        return customerService.save(c);
    }
}
