package com.drivetrackpro.bootstrap;

import java.time.LocalTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.drivetrackpro.entity.Geofence;
import com.drivetrackpro.entity.Role;
import com.drivetrackpro.entity.StaffType;
import com.drivetrackpro.entity.User;
import com.drivetrackpro.repository.GeofenceRepository;
import com.drivetrackpro.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Seeds startup data so the app is usable immediately after `mvn spring-boot:run`.
 * Safe to run repeatedly - only seeds when the DB is empty.
 *
 * Controlled by:
 *   app.seed.enabled     - master on/off switch (default true)
 *   app.seed.demo-data   - true = full fake demo roster (old behavior)
 *                          false = just one bootstrap ADMIN account (default)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final GeofenceRepository geofenceRepository;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.demo-data:false}")
    private boolean seedDemoData;

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            log.info("app.seed.enabled=false - skipping all seeding. DB starts empty.");
            return;
        }

        if (userRepository.count() > 0) {
            log.info("Database already has users - skipping seed.");
            return;
        }

        if (!seedDemoData) {
            seedBootstrapAdminOnly();
            return;
        }

        seedFullDemoData();
    }

    /**
     * Seeds exactly one ADMIN account so you have a way to log in.
     * From there, use the Admin dashboard / POST /api/admin/users to add your
     * real drivers, instructors, office staff, students, and geofences.
     */
    private void seedBootstrapAdminOnly() {
    	
    	  Geofence mainCampus = geofenceRepository.save(Geofence.builder()
                  .name("Vinayaka Driving School - Main Campus")
                  .latitude(18.616559)
                  .longitude(78.120016) // Mopal, as a sample campus location
                  .radiusMeters(300)
                  .active(true)
                  .build());
    	  
        userRepository.save(User.builder()
                .fullName("Admin User")
                .phone("9000000001")
                .role(Role.ADMIN)
                .active(true)
                .shiftStart(LocalTime.of(9, 0))
                .shiftEnd(LocalTime.of(18, 0))
                .assignedGeofence(mainCampus)
                .build());

        log.info("============================================================");
        log.info(" DriveTrack Pro started with an EMPTY database.");
        log.info(" One bootstrap admin account was created so you can log in:");
        log.info("   Admin : 9000000001");
        log.info(" Use POST /api/auth/request-otp then check the API response/logs for the OTP (dev mode).");
        log.info(" Add your real staff, students and geofences from the Admin dashboard.");
        log.info(" (Set app.seed.demo-data=true in application.yml to load the old fake demo roster instead.)");
        log.info("============================================================");
    }

    private void seedFullDemoData() {
        Geofence mainCampus = geofenceRepository.save(Geofence.builder()
                .name("Vinayaka Driving School - Main Campus")
                .latitude(17.385044)
                .longitude(78.486671) // Hyderabad, as a sample campus location
                .radiusMeters(300)
                .active(true)
                .build());

        userRepository.save(User.builder()
                .fullName("Admin User")
                .phone("9000000001")
                .role(Role.ADMIN)
                .active(true)
                .shiftStart(LocalTime.of(9, 0))
                .shiftEnd(LocalTime.of(18, 0))
                .build());

        userRepository.save(User.builder()
                .fullName("Ravi Kumar (Driver)")
                .phone("9000000002")
                .role(Role.STAFF)
                .staffType(StaffType.DRIVER)
                .active(true)
                .shiftStart(LocalTime.of(9, 0))
                .shiftEnd(LocalTime.of(17, 0))
                .assignedGeofence(mainCampus)
                .build());

        userRepository.save(User.builder()
                .fullName("Anita Rao (Instructor)")
                .phone("9000000003")
                .role(Role.STAFF)
                .staffType(StaffType.INSTRUCTOR)
                .active(true)
                .shiftStart(LocalTime.of(9, 30))
                .shiftEnd(LocalTime.of(17, 30))
                .assignedGeofence(mainCampus)
                .build());

        userRepository.save(User.builder()
                .fullName("Suresh Babu (Office Staff)")
                .phone("9000000004")
                .role(Role.STAFF)
                .staffType(StaffType.OFFICE_STAFF)
                .active(true)
                .shiftStart(LocalTime.of(9, 0))
                .shiftEnd(LocalTime.of(17, 0))
                .build());

        userRepository.save(User.builder()
                .fullName("Priya Sharma (Student)")
                .phone("9000000005")
                .role(Role.STUDENT)
                .active(true)
                .shiftStart(LocalTime.of(10, 0))
                .shiftEnd(LocalTime.of(11, 0))
                .build());

        userRepository.save(User.builder()
                .fullName("Karthik Reddy (Student)")
                .phone("9000000006")
                .role(Role.STUDENT)
                .active(true)
                .shiftStart(LocalTime.of(16, 0))
                .shiftEnd(LocalTime.of(17, 0))
                .build());

        log.info("============================================================");
        log.info(" DriveTrack Pro demo data seeded. Login with any phone below:");
        log.info("   Admin              : 9000000001");
        log.info("   Staff - Driver     : 9000000002");
        log.info("   Staff - Instructor : 9000000003");
        log.info("   Staff - Office     : 9000000004");
        log.info("   Student            : 9000000005 / 9000000006");
        log.info(" Use POST /api/auth/request-otp then check console/API response for the OTP (dev mode).");
        log.info(" Demo geofence center: lat=17.385044, lng=78.486671, radius=300m");
        log.info("============================================================");
    }
}
