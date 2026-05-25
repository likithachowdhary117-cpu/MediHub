package com.meplus.inventory.controller;

import com.meplus.inventory.model.Branch;
import com.meplus.inventory.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/branches")
@RequiredArgsConstructor
public class BranchController {

    private final BranchRepository branchRepository;

    @PostMapping
    public ResponseEntity<Branch> createBranch(@RequestBody Branch branch) {
        return ResponseEntity.ok(branchRepository.save(branch));
    }

    @GetMapping
    public ResponseEntity<List<Branch>> listBranches() {
        return ResponseEntity.ok(branchRepository.findAll());
    }
}
