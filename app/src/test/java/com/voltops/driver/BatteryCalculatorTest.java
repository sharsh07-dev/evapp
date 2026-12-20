package com.voltops.driver;

import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.Vehicle;
import com.voltops.driver.utils.BatteryCalculator;
import com.voltops.driver.utils.Constants;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BatteryCalculatorTest {

    @Test
    public void evaluate_healthyRoute_returnsSufficientAndPredictedSoc() {
        Vehicle v = new Vehicle();
        v.vehicleId = "EV-024";
        v.currentSOC = 72;
        v.estimatedRangeKm = 85.0;
        v.batteryCapacityKwh = 21.3;

        Assignment a = new Assignment();
        a.totalDistanceKm = 18.0;
        DeliveryStop s1 = new DeliveryStop();
        s1.status = Constants.DELIVERY_PENDING;
        DeliveryStop s2 = new DeliveryStop();
        s2.status = Constants.DELIVERY_PENDING;
        a.orderedStops = Arrays.asList(s1, s2);

        BatteryCalculator.EnergyAssessment result = BatteryCalculator.evaluate(v, a);
        assertFalse(result.insufficientForRoute);
        assertEquals(18.0, result.remainingDistanceKm, 0.1);
        assertTrue(result.predictedArrivalSoc > 40);
    }

    @Test
    public void evaluate_lowBatteryRoute_triggersWarning() {
        Vehicle v = new Vehicle();
        v.vehicleId = "EV-024";
        v.currentSOC = 18;
        v.estimatedRangeKm = 20.0;
        v.batteryCapacityKwh = 21.3;

        Assignment a = new Assignment();
        a.totalDistanceKm = 18.0;
        DeliveryStop s1 = new DeliveryStop();
        s1.status = Constants.DELIVERY_PENDING;
        a.orderedStops = Arrays.asList(s1);

        BatteryCalculator.EnergyAssessment result = BatteryCalculator.evaluate(v, a);
        assertTrue(result.insufficientForRoute);
        assertTrue(result.predictedArrivalSoc < 15);
    }
}
