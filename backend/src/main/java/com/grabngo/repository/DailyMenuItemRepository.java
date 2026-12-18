package com.grabngo.repository;

import com.grabngo.entity.DailyMenuItem;
import com.grabngo.entity.DishAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyMenuItemRepository extends JpaRepository<DailyMenuItem, Long> {

    List<DailyMenuItem> findByMenuDateOrderByDishNameAsc(LocalDate menuDate);

    @Query("SELECT d FROM DailyMenuItem d WHERE d.menuDate = :menuDate AND d.availabilityStatus <> 'REMOVED' ORDER BY d.dishName ASC")
    List<DailyMenuItem> findActiveForDate(@Param("menuDate") LocalDate menuDate);

    @Query("SELECT d FROM DailyMenuItem d WHERE d.menuDate = :menuDate AND d.availabilityStatus IN :statuses ORDER BY d.dishName ASC")
    List<DailyMenuItem> findByMenuDateAndAvailabilityStatusIn(
            @Param("menuDate") LocalDate menuDate,
            @Param("statuses") List<DishAvailability> statuses);

    Optional<DailyMenuItem> findByDailyMenuIdAndDishId(Long dailyMenuId, Long dishId);

    Optional<DailyMenuItem> findByMenuDateAndDishId(LocalDate menuDate, Long dishId);
}
