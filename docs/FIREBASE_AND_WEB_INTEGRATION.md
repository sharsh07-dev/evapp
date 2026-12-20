# VoltOps / VoltFleet (`ev_management`) — Firebase Database & Integration Guide

## 1. Shared Firebase Project (`evseva-3f25f`)
Both the **Android Rider App (`com.voltops.driver`)** and the cloned **VoltFleet React/TypeScript Web App (`ev_management/ev_management/ev/`)** are configured to share Firebase project **`evseva-3f25f`**:
- **Android Config:** `app/google-services.json`
- **Web Config:** `ev_management/ev_management/ev/src/services/firebaseConfig.ts`
- **Realtime Database:** `https://evseva-3f25f-default-rtdb.firebaseio.com`
- **Storage Bucket:** `evseva-3f25f.firebasestorage.app`

## 2. Database Schema Compatibility (`VoltOps` + `ev_management`)
The Android app (`FirestoreCollections.java` + `DriverRepository.java`) and Web bridge (`src/services/firebaseSync.ts`) support both naming conventions:

| Entity | Collection / Path | Dual-Compatible Fields |
|---|---|---|
| **Driver Profile** | `users/{uid}`, `drivers/{DR####}` | `driver_id` (`DR0001`), `user_id` (`USR0001`), `name`/`driver_name`, `email`, `phone`, `role` (`DRIVER`/`Driver`), `fleet_manager_id`/`organizationId` (`MGR001`), `vehicle_id`/`assignedVehicleId` (`VH00001`), `account_status`/`active` |
| **EV Vehicle** | `vehicles/{vehicleId}` | `vehicleId`/`vehicle_id`, `registrationNumber`/`registration_number`, `vehicle_make`, `model`/`vehicle_model`, `batteryCapacityKwh`/`battery_capacity_kwh`, `currentSOC`/`battery_percentage`, `estimatedRangeKm`/`remaining_range_km`, `batteryHealthPercent`/`battery_health_percent`, `batteryTemperature`/`battery_temperature`, `batteryVoltage`/`battery_voltage`, `tireHealthPercent`/`tire_health_percent`, `maintenanceAlert`/`maintenance_alert`, `chargingStatus`/`charging_status` |
| **Assignments / Trips** | `assignments/{id}`, `trips/{id}` | `assignmentId`/`trip_id`, `driverId`/`driver_id`, `vehicleId`/`vehicle_id`, `fleet_manager_id`/`organizationId`, `depotName`/`start_location`, `orderedStops` (or auto-synthesized stop from `destination`, `destination_latitude`, `destination_longitude`), `totalDistanceKm`/`route_distance_km`, `estimatedDurationMinutes`/`eta_minutes`, `startingSOC`/`battery_percentage`, `status` |
| **Deliveries** | `deliveries/{deliveryId}` | `deliveryId`, `orderId`, `assignmentId`, `driverId`/`driver_id`, `organizationId`/`fleet_manager_id`, `customerName`, `deliveryAddress`, `status`, `proofOfDeliveryUrl`, `deliveryTimestamp`, `deliveryLatitude`, `deliveryLongitude`, `failureReason` |
| **Live GPS** | RTDB `liveLocations/{driverId}` | `latitude`, `longitude`, `speed`, `speed_kmph`, `heading`, `batterySOC`, `battery_percentage`, `vehicleId`/`vehicle_id`, `driver_id`, `assignmentId`, `timestamp` |
| **Alerts** | `operationalAlerts/{alertId}` | `alertId`, `driverId`, `vehicleId`/`vehicle_id`, `organizationId`/`fleet_manager_id`, `category`, `reason`, `message`, `createdAt` |

## 3. Running Both Apps
- **Android APK:** `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest assembleDebug`
- **Web Dashboard (`ev_management`):** `cd ev_management/ev_management/ev && npm run dev` (or `npm run build`)
- **Deploy Firebase Rules & Indexes:** `firebase deploy --only firestore,database,storage`
