package com.voltops.driver.utils;

import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.Vehicle;

public final class BatteryCalculator {
    private static final double SAFETY_RESERVE_SOC = 15.0;

    private BatteryCalculator() {}

    public static class EnergyAssessment {
        public final double remainingDistanceKm;
        public final double requiredEnergyKwh;
        public final int predictedArrivalSoc;
        public final boolean insufficientForRoute;
        public final String recommendation;

        public EnergyAssessment(double remainingDistanceKm, double requiredEnergyKwh,
                                int predictedArrivalSoc, boolean insufficientForRoute, String recommendation) {
            this.remainingDistanceKm = remainingDistanceKm;
            this.requiredEnergyKwh = requiredEnergyKwh;
            this.predictedArrivalSoc = predictedArrivalSoc;
            this.insufficientForRoute = insufficientForRoute;
            this.recommendation = recommendation;
        }
    }

    public static EnergyAssessment evaluate(Vehicle vehicle, Assignment activeAssignment) {
        if (vehicle == null) {
            return new EnergyAssessment(0, 0, 0, false, "Vehicle telemetry unavailable.");
        }
        if (activeAssignment == null || activeAssignment.orderedStops == null || activeAssignment.orderedStops.isEmpty()) {
            return new EnergyAssessment(0, 0, vehicle.currentSOC, false,
                    "No active route. Battery sufficient for depot standby.");
        }

        int totalStops = activeAssignment.orderedStops.size();
        int remainingStops = 0;
        for (DeliveryStop stop : activeAssignment.orderedStops) {
            if (!Constants.DELIVERY_DELIVERED.equals(stop.status)
                    && !Constants.DELIVERY_FAILED.equals(stop.status)) {
                remainingStops++;
            }
        }
        double ratio = totalStops > 0 ? (double) remainingStops / totalStops : 0.0;
        double remainingKm = Math.round(activeAssignment.totalDistanceKm * ratio * 10.0) / 10.0;

        double kmPerPct = vehicle.currentSOC > 0 && vehicle.estimatedRangeKm > 0
                ? vehicle.estimatedRangeKm / vehicle.currentSOC
                : 1.18;
        double socDrop = kmPerPct > 0 ? (remainingKm / kmPerPct) : 0;
        int predictedSoc = Math.max(0, (int) Math.round(vehicle.currentSOC - socDrop));
        double requiredKwh = Math.round((socDrop / 100.0) * vehicle.batteryCapacityKwh * 10.0) / 10.0;

        boolean insufficient = vehicle.estimatedRangeKm < (remainingKm + 8.0) || predictedSoc < SAFETY_RESERVE_SOC;
        String action;
        if (insufficient) {
            action = "Low reserve margin (" + predictedSoc + "% predicted). Proceed to assigned VoltOps fast charger before final stops and notify dispatcher.";
        } else if (predictedSoc < 30) {
            action = "Moderate reserve (" + predictedSoc + "% predicted). Plan charging stop after route completion.";
        } else {
            action = "Battery healthy for remaining " + FormatUtils.formatDistanceKm(remainingKm) + " route.";
        }
        return new EnergyAssessment(remainingKm, requiredKwh, predictedSoc, insufficient, action);
    }
}
