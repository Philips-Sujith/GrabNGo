package com.grabngo.repository;

import com.grabngo.entity.Dish;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DishRepository extends JpaRepository<Dish, Long> {
    List<Dish> findByActiveTrueOrderByNameAsc();
}
