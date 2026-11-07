package com.drivetrackpro.service;

import com.drivetrackpro.dto.GeofenceDto;
import com.drivetrackpro.entity.Geofence;
import com.drivetrackpro.exception.ApiException;
import com.drivetrackpro.repository.GeofenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GeofenceService {

    private final GeofenceRepository geofenceRepository;

    public List<Geofence> findAll() {
        return geofenceRepository.findAll();
    }

    public List<Geofence> findActive() {
        return geofenceRepository.findByActiveTrue();
    }

    public Geofence create(GeofenceDto dto) {
        Geofence g = Geofence.builder()
                .name(dto.getName())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .radiusMeters(dto.getRadiusMeters())
                .active(true)
                .build();
        return geofenceRepository.save(g);
    }

    public Geofence update(Long id, GeofenceDto dto) {
        Geofence g = geofenceRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Geofence not found"));
        g.setName(dto.getName());
        g.setLatitude(dto.getLatitude());
        g.setLongitude(dto.getLongitude());
        g.setRadiusMeters(dto.getRadiusMeters());
        g.setActive(dto.isActive());
        return geofenceRepository.save(g);
    }

	public void delete(Long id) {
		if (!geofenceRepository.existsById(id)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "Geofence not found");
		}
		geofenceRepository.deleteById(id);
	}

	public boolean isWithinGeofence(Geofence assigned, double lat, double lng) {
		if (assigned == null) {
			return false;
		}
		if (!assigned.isActive()) {
			return false;
		}
		if (assigned.getRadiusMeters() <= 0) {
			return false;
		}
		return GeoUtils.distanceMeters(assigned.getLatitude(), assigned.getLongitude(), lat, lng) <= assigned
				.getRadiusMeters();
	}
	
//    /** Returns true if the given point falls within ANY active geofence (or the user's assigned one, if set). */
//    public boolean isWithinGeofence(Geofence assigned, double lat, double lng) {
//        if (assigned != null) {
//            return GeoUtils.distanceMeters(assigned.getLatitude(), assigned.getLongitude(), lat, lng) <= assigned.getRadiusMeters();
//        }
//        return findActive().stream().anyMatch(g ->
//                GeoUtils.distanceMeters(g.getLatitude(), g.getLongitude(), lat, lng) <= g.getRadiusMeters());
//    }
}
