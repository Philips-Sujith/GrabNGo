package com.grabngo.config;

import com.grabngo.entity.MenuItem;
import com.grabngo.entity.TimeSlot;
import com.grabngo.repository.MenuItemRepository;
import com.grabngo.repository.TimeSlotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds baseline canteen menu items and pickup slots if the database is empty.
 * Does not seed hardcoded student orders.
 */
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedCatalog(MenuItemRepository menuItemRepository, TimeSlotRepository timeSlotRepository) {
        return args -> {
            if (menuItemRepository.count() == 0) {
                menuItemRepository.saveAll(List.of(
                        createDish("Masala Dosa", "Crispy rice crepe with spiced potato filling and chutney", "South Indian", "55.00", true),
                        createDish("Veg Biryani", "Fragrant basmati rice cooked with mixed vegetables and raita", "Meals", "85.00", true),
                        createDish("Paneer Roll", "Grilled paneer wrapped in flaky paratha with mint sauce", "Snacks", "70.00", true),
                        createDish("Cold Coffee", "Chilled blended coffee with milk and cocoa", "Beverages", "45.00", true),
                        createDish("Samosa Plate (2 pcs)", "Crispy golden samosas served with tamarind chutney", "Snacks", "30.00", false)
                ));
            }

            if (timeSlotRepository.count() == 0) {
                timeSlotRepository.saveAll(List.of(
                        createSlot("10:30 AM - 11:00 AM", "10:30", "11:00"),
                        createSlot("12:00 PM - 12:30 PM", "12:00", "12:30"),
                        createSlot("12:30 PM - 01:00 PM", "12:30", "13:00"),
                        createSlot("01:00 PM - 01:30 PM", "13:00", "13:30"),
                        createSlot("04:00 PM - 04:30 PM", "16:00", "16:30")
                ));
            }
        };
    }

    private MenuItem createDish(String name, String description, String category, String price, boolean available) {
        MenuItem item = new MenuItem();
        item.setName(name);
        item.setDescription(description);
        item.setCategory(category);
        item.setPrice(new BigDecimal(price));
        item.setAvailable(available);
        return item;
    }

    private TimeSlot createSlot(String label, String start, String end) {
        TimeSlot slot = new TimeSlot();
        slot.setLabel(label);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setMaxCapacity(60);
        slot.setActive(true);
        return slot;
    }
}
