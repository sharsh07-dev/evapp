import { ref, onValue } from 'firebase/database';
import {
  collection,
  doc,
  onSnapshot,
  setDoc,
  serverTimestamp,
  writeBatch,
} from 'firebase/firestore';
import toast from 'react-hot-toast';
import { fbDb, fbRtdb } from '@/services/firebaseConfig';
import { useDataStore, type LiveLocationEntry, type LiveAssignmentEntry, type LiveAlertEntry } from '@/store/dataStore';
import type { Driver, TripRecord } from '@/types';

let unsubscribers: Array<() => void> = [];

export function startFirebaseRealtimeSync() {
  stopFirebaseRealtimeSync();

  try {
    // 1. Live GPS & battery updates from Android app (RTDB: liveLocations/{driverId})
    const locRef = ref(fbRtdb, 'liveLocations');
    const unsubLoc = onValue(locRef, (snapshot) => {
      const val = snapshot.val() as Record<string, LiveLocationEntry> | null;
      if (val) {
        useDataStore.getState().setLiveLocations(val);
      }
    }, (err) => {
      console.warn('[VoltFleet Firebase] RTDB liveLocations listener:', err.message);
    });
    unsubscribers.push(unsubLoc);

    // 2. Live Assignments status sync (Firestore: assignments)
    const unsubAsn = onSnapshot(collection(fbDb, 'assignments'), (snap) => {
      const list: LiveAssignmentEntry[] = snap.docs.map((d) => {
        const data = d.data();
        return {
          assignmentId: String(data.assignmentId || d.id),
          driverId: String(data.driverId || data.driver_id || ''),
          driver_id: data.driver_id ? String(data.driver_id) : undefined,
          vehicleId: String(data.vehicleId || data.vehicle_id || ''),
          status: String(data.status || 'NEW'),
          totalDistanceKm: typeof data.totalDistanceKm === 'number' ? data.totalDistanceKm : undefined,
          estimatedDurationMinutes: typeof data.estimatedDurationMinutes === 'number' ? data.estimatedDurationMinutes : undefined,
          predictedArrivalSOC: typeof data.predictedArrivalSOC === 'number' ? data.predictedArrivalSOC : undefined,
        };
      });
      useDataStore.getState().setLiveAssignments(list);
    }, (err) => {
      console.warn('[VoltFleet Firebase] assignments listener:', err.message);
    });
    unsubscribers.push(unsubAsn);

    // 3. Operational Alerts from Android riders (charger unavailable, failed delivery, low battery)
    let initialAlertLoad = true;
    const unsubAlerts = onSnapshot(collection(fbDb, 'operationalAlerts'), (snap) => {
      const list: LiveAlertEntry[] = snap.docs.map((d) => {
        const data = d.data();
        return {
          alertId: String(data.alertId || d.id),
          driverId: String(data.driverId || ''),
          vehicleId: data.vehicleId ? String(data.vehicleId) : undefined,
          category: String(data.category || 'ALERT'),
          reason: data.reason ? String(data.reason) : undefined,
          message: String(data.message || ''),
        };
      });
      useDataStore.getState().setLiveAlerts(list);
      if (!initialAlertLoad && snap.docChanges().some((c) => c.type === 'added')) {
        const latest = snap.docChanges().find((c) => c.type === 'added')?.doc.data();
        if (latest?.message) {
          toast.error(`Driver Alert: ${latest.message}`, { duration: 5000 });
        }
      }
      initialAlertLoad = false;
    }, (err) => {
      console.warn('[VoltFleet Firebase] operationalAlerts listener:', err.message);
    });
    unsubscribers.push(unsubAlerts);
  } catch (err) {
    console.warn('[VoltFleet Firebase] Realtime sync skipped:', err);
  }
}

export function stopFirebaseRealtimeSync() {
  unsubscribers.forEach((fn) => {
    try { fn(); } catch { /* noop */ }
  });
  unsubscribers = [];
}

/**
 * Publishes an assignment from the web dashboard in a dual-compatible format
 * readable by the VoltOps Android Driver app.
 */
export async function publishAssignmentToDriver(params: {
  assignmentId: string;
  driver: Driver;
  latestTrip?: TripRecord;
  stops: Array<{
    stopOrder: number;
    orderId: string;
    deliveryId: string;
    customerName: string;
    address: string;
    latitude: number;
    longitude: number;
    etaText: string;
  }>;
  totalDistanceKm: number;
  estimatedDurationMinutes: number;
}) {
  const { assignmentId, driver, latestTrip, stops, totalDistanceKm, estimatedDurationMinutes } = params;
  const startingSOC = Math.round(latestTrip?.battery_percentage ?? 75);
  const predictedArrivalSOC = Math.max(10, Math.round(startingSOC - totalDistanceKm * 0.45));

  await setDoc(doc(fbDb, 'assignments', assignmentId), {
    assignmentId,
    driverId: driver.user_id || driver.driver_id,
    driver_id: driver.driver_id,
    vehicleId: driver.vehicle_id,
    vehicle_id: driver.vehicle_id,
    vehicleRegistration: driver.registration_number,
    registration_number: driver.registration_number,
    organizationId: driver.fleet_manager_id,
    fleet_manager_id: driver.fleet_manager_id,
    depotId: driver.fleet_manager_id,
    depotName: latestTrip?.start_location || 'Central EV Hub',
    depotLatitude: latestTrip?.start_latitude || 28.6139,
    depotLongitude: latestTrip?.start_longitude || 77.2090,
    pickupLocation: latestTrip?.start_location || 'Central EV Hub',
    orderIds: stops.map((s) => s.orderId),
    orderedStops: stops.map((s) => ({ ...s, status: 'PENDING' })),
    totalDistanceKm,
    estimatedDurationMinutes,
    startingSOC,
    predictedArrivalSOC,
    status: 'NEW',
    publishedAt: serverTimestamp(),
  });

  const batch = writeBatch(fbDb);
  for (const s of stops) {
    batch.set(doc(fbDb, 'deliveries', s.deliveryId), {
      deliveryId: s.deliveryId,
      orderId: s.orderId,
      assignmentId,
      driverId: driver.user_id || driver.driver_id,
      driver_id: driver.driver_id,
      organizationId: driver.fleet_manager_id,
      customerName: s.customerName,
      deliveryAddress: s.address,
      etaText: s.etaText,
      latitude: s.latitude,
      longitude: s.longitude,
      status: 'PENDING',
      otpRequired: false,
      podPhotoRequired: false,
    });
  }
  await batch.commit();
}
