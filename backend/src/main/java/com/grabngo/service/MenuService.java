package com.grabngo.service;

import com.grabngo.dto.MenuDtos.CreateMenuItemRequest;
import com.grabngo.dto.MenuDtos.MenuItemResponse;
import com.grabngo.dto.MenuDtos.UpdateMenuItemRequest;
import com.grabngo.entity.DailyMenu;
import com.grabngo.entity.DailyMenuItem;
import com.grabngo.entity.Dish;
import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.entity.enums.MenuAvailabilityStatus;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.DailyMenuItemRepository;
import com.grabngo.repository.DailyMenuRepository;
import com.grabngo.repository.DishRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MenuService {

    private final DishRepository dishRepository;
    private final DailyMenuRepository dailyMenuRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final Clock canteenClock;

    public MenuService(DishRepository dishRepository,
                       DailyMenuRepository dailyMenuRepository,
                       DailyMenuItemRepository dailyMenuItemRepository,
                       Clock canteenClock) {
        this.dishRepository = dishRepository;
        this.dailyMenuRepository = dailyMenuRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public DailyMenu ensureDailyMenuForDate(LocalDate date) {
        return dailyMenuRepository.findByMenuDate(date).orElseGet(() -> {
            DailyMenu menu = new DailyMenu();
            menu.setMenuDate(date);
            menu.setResetCompletedAt(LocalDateTime.now(canteenClock));
            DailyMenu savedMenu = dailyMenuRepository.save(menu);

            List<Dish> activeDishes = dishRepository.findByActiveTrueOrderByNameAsc();
            for (Dish dish : activeDishes) {
                DailyMenuItem item = buildDailyMenuItem(savedMenu, dish, dish.getDefaultDailyQuantity(), date);
                dailyMenuItemRepository.save(item);
            }
            return savedMenu;
        });
    }

    @Transactional
    public List<MenuItemResponse> getAdminMenu(LocalDate requestedDate,
                                               FoodCategory category,
                                               MenuAvailabilityStatus status,
                                               String search) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        if (date.equals(LocalDate.now(canteenClock))) {
            ensureDailyMenuForDate(date);
        }
        return dailyMenuItemRepository.findByMenuDateOrderByDishNameAsc(date).stream()
                .filter(item -> category == null || item.getCategory() == category)
                .filter(item -> status == null || item.getAvailabilityStatus() == status)
                .filter(item -> search == null || search.isBlank()
                        || item.getDishName().toLowerCase().contains(search.trim().toLowerCase()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<MenuItemResponse> getPublicStudentMenu(LocalDate requestedDate, FoodCategory category) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        if (date.equals(LocalDate.now(canteenClock))) {
            ensureDailyMenuForDate(date);
        }
        return dailyMenuItemRepository.findActiveForDate(date).stream()
                .filter(item -> category == null || item.getCategory() == category)
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public MenuItemResponse addDishToDailyMenu(CreateMenuItemRequest request) {
        LocalDate today = LocalDate.now(canteenClock);
        DailyMenu dailyMenu = ensureDailyMenuForDate(today);

        Dish dish = new Dish();
        dish.setName(request.dishName().trim());
        dish.setDescription(request.description() != null ? request.description().trim() : null);
        dish.setPrice(request.price());
        dish.setCategory(request.category());
        dish.setImageUrl(cleanImageUrl(request.imageUrl()));
        dish.setDefaultDailyQuantity(request.initialQuantity() > 0 ? request.initialQuantity() : 30);
        dish.setActive(true);
        Dish savedDish = dishRepository.save(dish);

        DailyMenuItem item = buildDailyMenuItem(dailyMenu, savedDish, request.initialQuantity(), today);
        return toResponse(dailyMenuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateDailyMenuItem(Long itemId, UpdateMenuItemRequest request) {
        DailyMenuItem item = dailyMenuItemRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));

        item.setDishName(request.dishName().trim());
        item.setDescription(request.description() != null ? request.description().trim() : null);
        item.setPrice(request.price());
        item.setCategory(request.category());
        item.setImageUrl(cleanImageUrl(request.imageUrl()));
        item.setRemainingQuantity(request.remainingQuantity());
        if (request.remainingQuantity() > item.getInitialQuantity()) {
            item.setInitialQuantity(request.remainingQuantity());
        }
        item.syncAvailabilityWithQuantity();

        // Sync permanent catalogue dish without affecting historical OrderItems
        Dish dish = item.getDish();
        dish.setName(item.getDishName());
        dish.setDescription(item.getDescription());
        dish.setPrice(item.getPrice());
        dish.setCategory(item.getCategory());
        dish.setImageUrl(item.getImageUrl());
        dishRepository.save(dish);

        return toResponse(dailyMenuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateAvailability(Long itemId, MenuAvailabilityStatus newStatus) {
        DailyMenuItem item = dailyMenuItemRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));
        item.setAvailabilityStatus(newStatus);
        return toResponse(dailyMenuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse removeFromDailyMenu(Long itemId) {
        DailyMenuItem item = dailyMenuItemRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Menu item not found"));
        item.setAvailabilityStatus(MenuAvailabilityStatus.REMOVED);
        return toResponse(dailyMenuItemRepository.save(item));
    }

    /**
     * Resets or creates the daily menu for the specified business date.
     * Preserves all permanent dishes, historical daily menus, orders, and payment transactions.
     */
    @Transactional
    public List<MenuItemResponse> resetDailyMenu(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now(canteenClock);
        DailyMenu menu = dailyMenuRepository.findByMenuDate(targetDate).orElseGet(() -> {
            DailyMenu created = new DailyMenu();
            created.setMenuDate(targetDate);
            return dailyMenuRepository.save(created);
        });

        List<Dish> activeDishes = dishRepository.findByActiveTrueOrderByNameAsc();
        for (Dish dish : activeDishes) {
            DailyMenuItem item = dailyMenuItemRepository.findByDailyMenuIdAndDishId(menu.getId(), dish.getId())
                    .orElseGet(() -> buildDailyMenuItem(menu, dish, dish.getDefaultDailyQuantity(), targetDate));

            item.setDishName(dish.getName());
            item.setDescription(dish.getDescription());
            item.setPrice(dish.getPrice());
            item.setCategory(dish.getCategory());
            item.setImageUrl(dish.getImageUrl());
            item.setInitialQuantity(dish.getDefaultDailyQuantity());
            item.setRemainingQuantity(dish.getDefaultDailyQuantity());
            item.setAvailabilityStatus(MenuAvailabilityStatus.AVAILABLE);
            item.syncAvailabilityWithQuantity();
            dailyMenuItemRepository.save(item);
        }

        menu.setResetCompletedAt(LocalDateTime.now(canteenClock));
        dailyMenuRepository.save(menu);

        return getAdminMenu(targetDate, null, null, null);
    }

    private DailyMenuItem buildDailyMenuItem(DailyMenu menu, Dish dish, int initialQty, LocalDate date) {
        DailyMenuItem item = new DailyMenuItem();
        item.setDailyMenu(menu);
        item.setDish(dish);
        item.setDishName(dish.getName());
        item.setDescription(dish.getDescription());
        item.setPrice(dish.getPrice());
        item.setCategory(dish.getCategory());
        item.setImageUrl(dish.getImageUrl());
        item.setInitialQuantity(Math.max(0, initialQty));
        item.setRemainingQuantity(Math.max(0, initialQty));
        item.setMenuDate(date);
        item.setAvailabilityStatus(MenuAvailabilityStatus.AVAILABLE);
        item.syncAvailabilityWithQuantity();
        return item;
    }

    private String cleanImageUrl(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        return url.trim();
    }

    public MenuItemResponse toResponse(DailyMenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getDish().getId(),
                item.getDishName(),
                item.getDescription(),
                item.getPrice(),
                item.getCategory(),
                item.getImageUrl(),
                item.getInitialQuantity(),
                item.getRemainingQuantity(),
                item.getAvailabilityStatus(),
                item.getMenuDate(),
                item.isOrderableByStudent()
        );
    }
}
