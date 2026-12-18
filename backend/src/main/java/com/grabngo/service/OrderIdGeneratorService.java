package com.grabngo.service;

import com.grabngo.entity.DailyOrderSequence;
import com.grabngo.repository.DailyOrderSequenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class OrderIdGeneratorService {

    private static final DateTimeFormatter DDMM = DateTimeFormatter.ofPattern("ddMM");

    private final DailyOrderSequenceRepository sequenceRepository;

    public OrderIdGeneratorService(DailyOrderSequenceRepository sequenceRepository) {
        this.sequenceRepository = sequenceRepository;
    }

    @Transactional
    public String generateNextOrderNumber(LocalDate orderDate) {
        DailyOrderSequence sequence = sequenceRepository.findByOrderDateForUpdate(orderDate)
                .orElseGet(() -> sequenceRepository.save(new DailyOrderSequence(orderDate, 0)));

        int nextSeq = sequence.getLastSequence() + 1;
        sequence.setLastSequence(nextSeq);
        sequenceRepository.save(sequence);

        return orderDate.format(DDMM) + String.format("%04d", nextSeq);
    }
}
