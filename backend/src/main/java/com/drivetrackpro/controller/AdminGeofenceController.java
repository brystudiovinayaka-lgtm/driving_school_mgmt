package com.drivetrackpro.controller;

import com.drivetrackpro.dto.GeofenceDto;
import com.drivetrackpro.entity.Geofence;
import com.drivetrackpro.service.GeofenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/geofences")
@RequiredArgsConstructor
public class AdminGeofenceController {

    private final GeofenceService geofenceService;

    @GetMapping
    public List<Geofence> all() {
        return geofenceService.findAll();
    }

    @PostMapping
    public Geofence create(@Valid @RequestBody GeofenceDto dto) {
        return geofenceService.create(dto);
    }

    @PutMapping("/{id}")
    public Geofence update(@PathVariable Long id, @Valid @RequestBody GeofenceDto dto) {
        return geofenceService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        geofenceService.delete(id);
    }
}
