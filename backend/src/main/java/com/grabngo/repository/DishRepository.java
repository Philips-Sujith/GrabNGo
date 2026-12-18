package com.grabngo.repository;

import com.grabngo.entity.Dish;
import com.grabngo.entity.DishAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DishRepository extends JpaRepository<Dish, Long> {
    List<Dish> findByAvailabilityNotOrderByNameAsc(DishAvailability excluded);
    Optional<Dish> findByIdAndAvailabilityNot(Long id, DishAvailability excluded);
}
