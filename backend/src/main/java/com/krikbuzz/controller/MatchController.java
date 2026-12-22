
package com.krikbuzz.controller;

import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.entity.Match;
import com.krikbuzz.service.MatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    // Get all matches
    @GetMapping
    public ResponseEntity<List<MatchResponse>> getAllMatches() {
        return ResponseEntity.ok(matchService.getAllMatches());
    }

    // Get match by ID
    @GetMapping("/{id}")
    public ResponseEntity<MatchResponse> getMatchById(@PathVariable String id) {
        return ResponseEntity.ok(matchService.getMatchById(id));
    }
}
