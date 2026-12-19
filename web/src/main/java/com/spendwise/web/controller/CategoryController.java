package com.spendwise.web.controller;

import com.spendwise.web.dto.CategoryRequest;
import com.spendwise.web.dto.CategoryResponse;
import com.spendwise.web.service.SpendWiseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final SpendWiseService service;

    public CategoryController(SpendWiseService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategoryResponse> list() {
        return service.listCategories();
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(@RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createCategory(request));
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable int id, @RequestBody CategoryRequest request) {
        return service.updateCategory(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable int id) {
        service.deleteCategory(id);
        return Map.of("deleted", true, "id", id);
    }
}
