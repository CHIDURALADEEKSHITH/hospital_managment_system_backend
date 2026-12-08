package com.hospital.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.Department;
import com.hospital.repository.DepartmentRepository;

@RestController
public class DepartmentController {

    private final DepartmentRepository departmentRepository;

    public DepartmentController(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @GetMapping({"/departments", "/admin/departments"})
    public ResponseEntity<List<Department>> getAllDepartments() {
        return ResponseEntity.ok(departmentRepository.findAll());
    }

    @PostMapping("/admin/department")
    public ResponseEntity<?> createDepartment(@RequestBody Department department) {
        if (department.getName() == null || department.getName().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Department name is required"));
        }
        String cleanName = department.getName().trim();
        if (departmentRepository.existsByName(cleanName)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Department already exists"));
        }
        department.setId(null);
        department.setName(cleanName);
        if (department.getStatus() == null || department.getStatus().isBlank()) {
            department.setStatus("ACTIVE");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentRepository.save(department));
    }

    @PutMapping("/admin/department/{id}")
    public ResponseEntity<?> updateDepartment(
            @PathVariable Long id,
            @RequestBody Department updated) {
        Department existing = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));
        if (updated.getName() != null && !updated.getName().isBlank()) {
            String cleanName = updated.getName().trim();
            departmentRepository.findByName(cleanName).ifPresent(other -> {
                if (!other.getId().equals(id)) {
                    throw new RuntimeException("Department name already exists");
                }
            });
            existing.setName(cleanName);
        }
        existing.setDescription(updated.getDescription());
        if (updated.getStatus() != null && !updated.getStatus().isBlank()) {
            existing.setStatus(updated.getStatus().trim().toUpperCase());
        }
        return ResponseEntity.ok(departmentRepository.save(existing));
    }

    @DeleteMapping("/admin/department/{id}")
    public ResponseEntity<?> deleteDepartment(@PathVariable Long id) {
        Department existing = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));
        departmentRepository.delete(existing);
        return ResponseEntity.ok(Map.of("message", "Department deleted successfully"));
    }
}
