package org.example.car_rental_management_system.models.payment;

/**
 * Price breakdown shown before a rental is confirmed.
 *
 * @param days          rental length in days
 * @param basePrice     vehicle price for the period (incl. type surcharges)
 * @param discount      amount removed by the duration-based pricing strategy
 * @param insurance     optional insurance cost
 * @param total         amount to pay for the rental
 * @param deposit       refundable deposit (not part of the total)
 * @param strategyName  name of the pricing strategy used
 */
public record PriceQuote(long days, double basePrice, double discount, double insurance,
                         double total, double deposit, String strategyName) {
}
