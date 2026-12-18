package com.grabngo.service;

import com.grabngo.dto.AdminDtos.*;
import com.grabngo.dto.StudentDtos.DishDto;
import com.grabngo.entity.*;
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
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class MenuService {

    private final DishRepository dishRepository;
    private final DailyMenuRepository dailyMenuRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final DtoMapper mapper;
    private final Clock canteenClock;

    public MenuService(
            DishRepository dishRepository,
            DailyMenuRepository dailyMenuRepository,
            DailyMenuItemRepository dailyMenuItemRepository,
            DtoMapper mapper,
            Clock canteenClock) {
        this.dishRepository = dishRepository;
        this.dailyMenuRepository = dailyMenuRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.mapper = mapper;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public DailyMenu ensureDailyMenuForDate(LocalDate date) {
        DailyMenu menu = dailyMenuRepository.findByMenuDate(date).orElseGet(() -> {
            DailyMenu created = new DailyMenu();
            created.setMenuDate(date);
            created.setResetCompletedAt(LocalDateTime.now(canteenClock));
            return dailyMenuRepository.save(created);
        });

        List<Dish> activeDishes = dishRepository.findByActiveTrueOrderByNameAsc();
        for (Dish dish : activeDishes) {
            if (dailyMenuItemRepository.findByDailyMenuIdAndDishId(menu.getId(), dish.getId()).isEmpty()) {
                int qty = dish.getRemainingQuantity() != null
                        ? dish.getRemainingQuantity()
                        : dish.getDefaultDailyQuantity();
                DishAvailability status = dish.getAvailability() != null
                        ? dish.getAvailability()
                        : (qty == 0 ? DishAvailability.LOW_QUANTITY : DishAvailability.AVAILABLE);
                DailyMenuItem item = buildDailyMenuItem(menu, dish, qty, status, date);
                dailyMenuItemRepository.save(item);
            }
        }
        return menu;
    }

    @Transactional
    public List<MenuItemResponse> getAdminMenu(
            LocalDate requestedDate,
            DishCategory category,
            DishAvailability status,
            String search) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        if (date.equals(LocalDate.now(canteenClock))) {
            ensureDailyMenuForDate(date);
        }
        return dailyMenuItemRepository.findByMenuDateOrderByDishNameAsc(date).stream()
                .filter(item -> category == null || item.getCategory() == category)
                .filter(item -> status == null || item.getAvailabilityStatus() == status)
                .filter(item -> search == null || search.isBlank()
                        || item.getDishName().toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT)))
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional
    public List<MenuItemResponse> getPublicStudentMenu(LocalDate requestedDate, DishCategory category) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        if (date.equals(LocalDate.now(canteenClock))) {
            ensureDailyMenuForDate(date);
        }
        return dailyMenuItemRepository.findActiveForDate(date).stream()
                .filter(item -> category == null || item.getCategory() == category)
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional
    public List<DishDto> getStudentMenu(DishCategory category, String search, String sort) {
        LocalDate today = LocalDate.now(canteenClock);
        ensureDailyMenuForDate(today);

        var stream = dailyMenuItemRepository.findActiveForDate(today).stream()
                .filter(d -> category == null || d.getCategory() == category)
                .filter(d -> search == null || search.isBlank()
                        || d.getDishName().toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT))
                        || (d.getDescription() != null && d.getDescription().toLowerCase(Locale.ROOT)
                            .contains(search.trim().toLowerCase(Locale.ROOT))));

        if ("price_asc".equalsIgnoreCase(sort)) {
            stream = stream.sorted(Comparator.comparing(DailyMenuItem::getPrice));
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            stream = stream.sorted(Comparator.comparing(DailyMenuItem::getPrice).reversed());
        }

        return stream.map(mapper::toDishDto).toList();
    }

    @Transactional
    public DishDto getStudentDish(Long id) {
        LocalDate today = LocalDate.now(canteenClock);
        ensureDailyMenuForDate(today);

        DailyMenuItem byMenuItem = dailyMenuItemRepository.findById(id)
                .filter(i -> i.getAvailabilityStatus() != DishAvailability.REMOVED)
                .orElse(null);
        if (byMenuItem != null) {
            return mapper.toDishDto(byMenuItem);
        }

        DailyMenuItem byDish = dailyMenuItemRepository.findByMenuDateAndDishId(today, id)
                .filter(i -> i.getAvailabilityStatus() != DishAvailability.REMOVED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DISH_NOT_FOUND", "Dish not found"));
        return mapper.toDishDto(byDish);
    }

    @Transactional
    public MenuItemResponse addDishToDailyMenu(CreateMenuItemRequest request) {
        LocalDate today = LocalDate.now(canteenClock);
        DailyMenu dailyMenu = ensureDailyMenuForDate(today);

        DishAvailability status = request.initialQuantity() == 0
                ? DishAvailability.LOW_QUANTITY
                : DishAvailability.AVAILABLE;

        Dish dish = new Dish();
        dish.setName(request.dishName().trim());
        dish.setDescription(request.description() != null ? request.description().trim() : null);
        dish.setPrice(request.price());
        dish.setCategory(request.category());
        dish.setImageUrl(cleanImageUrl(request.imageUrl()));
        dish.setDefaultDailyQuantity(request.initialQuantity() > 0 ? request.initialQuantity() : 30);
        dish.setRemainingQuantity(request.initialQuantity());
        dish.setAvailability(status);
        dish.setActive(true);
        Dish savedDish = dishRepository.save(dish);

        DailyMenuItem item = buildDailyMenuItem(dailyMenu, savedDish, request.initialQuantity(), status, today);
        return toAdminResponse(dailyMenuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateDailyMenuItem(Long itemId, UpdateMenuItemRequest request) {
        DailyMenuItem item = dailyMenuItemRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MENU_ITEM_NOT_FOUND", "Menu item not found"));

        item.setDishName(request.dishName().trim());
        item.setDescription(request.description() != null ? request.description().trim() : null);
        item.setPrice(request.price());
        item.setCategory(request.category());
        item.setRemainingQuantity(request.remainingQuantity());
        if (request.imageUrl() != null) {
            item.setImageUrl(cleanImageUrl(request.imageUrl()));
        }

        if (request.availabilityStatus() != null) {
            item.setAvailabilityStatus(request.availabilityStatus());
        } else if (request.remainingQuantity() == 0 && item.getAvailabilityStatus() == DishAvailability.AVAILABLE) {
            // Quantity 0 transitions to LOW_QUANTITY (still orderable), never auto-FINISHED
            item.setAvailabilityStatus(DishAvailability.LOW_QUANTITY);
        } else if (request.remainingQuantity() > 0 && item.getAvailabilityStatus() == DishAvailability.LOW_QUANTITY) {
            item.setAvailabilityStatus(DishAvailability.AVAILABLE);
        }

        Dish dish = item.getDish();
        dish.setName(item.getDishName());
        dish.setDescription(item.getDescription());
        dish.setPrice(item.getPrice());
        dish.setCategory(item.getCategory());
        dish.setImageUrl(item.getImageUrl());
        dish.setAvailability(item.getAvailabilityStatus());
        dish.setRemainingQuantity(item.getRemainingQuantity());
        if (request.remainingQuantity() > 0) {
            dish.setDefaultDailyQuantity(request.remainingQuantity());
        }
        dishRepository.save(dish);

        return toAdminResponse(dailyMenuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse updateAvailability(Long itemId, DishAvailability status) {
        DailyMenuItem item = dailyMenuItemRepository.findById(itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MENU_ITEM_NOT_FOUND", "Menu item not found"));
        item.setAvailabilityStatus(status);
        Dish dish = item.getDish();
        dish.setAvailability(status);
        dishRepository.save(dish);
        return toAdminResponse(dailyMenuItemRepository.save(item));
    }

    @Transactional
    public MenuItemResponse removeFromDailyMenu(Long itemId) {
        return updateAvailability(itemId, DishAvailability.REMOVED);
    }

    @Transactional
    public List<MenuItemResponse> resetDailyMenu(LocalDate requestedDate) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        DailyMenu menu = dailyMenuRepository.findByMenuDate(date).orElseGet(() -> {
            DailyMenu created = new DailyMenu();
            created.setMenuDate(date);
            created.setResetCompletedAt(LocalDateTime.now(canteenClock));
            return dailyMenuRepository.save(created);
        });
        menu.setResetCompletedAt(LocalDateTime.now(canteenClock));
        dailyMenuRepository.save(menu);

        for (Dish dish : dishRepository.findByActiveTrueOrderByNameAsc()) {
            DailyMenuItem item = dailyMenuItemRepository.findByDailyMenuIdAndDishId(menu.getId(), dish.getId())
                    .orElseGet(() -> buildDailyMenuItem(menu, dish, dish.getDefaultDailyQuantity(), DishAvailability.AVAILABLE, date));
            item.setDishName(dish.getName());
            item.setDescription(dish.getDescription());
            item.setPrice(dish.getPrice());
            item.setCategory(dish.getCategory());
            item.setImageUrl(dish.getImageUrl());
            item.setRemainingQuantity(dish.getDefaultDailyQuantity());
            item.setAvailabilityStatus(DishAvailability.AVAILABLE);
            dish.setAvailability(DishAvailability.AVAILABLE);
            dish.setRemainingQuantity(dish.getDefaultDailyQuantity());
            dishRepository.save(dish);
            dailyMenuItemRepository.save(item);
        }

        return dailyMenuItemRepository.findByMenuDateOrderByDishNameAsc(date).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    private DailyMenuItem buildDailyMenuItem(
            DailyMenu menu,
            Dish dish,
            int qty,
            DishAvailability status,
            LocalDate date) {
        DailyMenuItem item = new DailyMenuItem();
        item.setDailyMenu(menu);
        item.setDish(dish);
        item.setMenuDate(date);
        item.setDishName(dish.getName());
        item.setDescription(dish.getDescription());
        item.setPrice(dish.getPrice());
        item.setCategory(dish.getCategory());
        item.setImageUrl(dish.getImageUrl());
        item.setRemainingQuantity(qty);
        item.setAvailabilityStatus(status);
        return item;
    }

    public MenuItemResponse toAdminResponse(DailyMenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getDish().getId(),
                item.getMenuDate(),
                item.getDishName(),
                item.getDescription(),
                item.getPrice(),
                item.getCategory(),
                item.getImageUrl(),
                item.getAvailabilityStatus(),
                item.getRemainingQuantity(),
                item.isOrderable(),
                item.getUpdatedAt()
        );
    }

    private String cleanImageUrl(String url) {
        return url != null && !url.isBlank() ? url.trim() : null;
    }
}
