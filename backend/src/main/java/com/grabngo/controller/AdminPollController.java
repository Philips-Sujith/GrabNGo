package com.grabngo.controller;

import com.grabngo.dto.MenuDtos.MenuItemResponse;
import com.grabngo.dto.PollDtos.CreatePollRequest;
import com.grabngo.dto.PollDtos.IntroduceWinnerToMenuRequest;
import com.grabngo.dto.PollDtos.PollResponse;
import com.grabngo.dto.PollDtos.SelectWinnerRequest;
import com.grabngo.service.PollService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/polls")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPollController {

    private final PollService pollService;

    public AdminPollController(PollService pollService) {
        this.pollService = pollService;
    }

    @PostMapping
    public ResponseEntity<PollResponse> createPoll(@Valid @RequestBody CreatePollRequest request,
                                                   Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pollService.createPoll(request, authentication.getName()));
    }

    @GetMapping
    public ResponseEntity<List<PollResponse>> getAllPolls() {
        return ResponseEntity.ok(pollService.getAllPolls());
    }

    @PatchMapping("/{id}/publish")
    public ResponseEntity<PollResponse> publishPoll(@PathVariable Long id) {
        return ResponseEntity.ok(pollService.publishPoll(id));
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<PollResponse> closePoll(@PathVariable Long id) {
        return ResponseEntity.ok(pollService.closePoll(id));
    }

    @GetMapping("/{id}/results")
    public ResponseEntity<PollResponse> getResults(@PathVariable Long id) {
        return ResponseEntity.ok(pollService.getPollResults(id));
    }

    @PatchMapping("/{id}/winner")
    public ResponseEntity<PollResponse> selectWinner(@PathVariable Long id,
                                                     @Valid @RequestBody SelectWinnerRequest request) {
        return ResponseEntity.ok(pollService.selectWinner(id, request.winningOptionId()));
    }

    @PostMapping("/{id}/introduce-to-menu")
    public ResponseEntity<MenuItemResponse> introduceWinnerToMenu(
            @PathVariable Long id,
            @Valid @RequestBody IntroduceWinnerToMenuRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pollService.introduceWinnerToMenu(id, request));
    }
}
