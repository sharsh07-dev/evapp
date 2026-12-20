package com.voltops.driver.routes;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;
import com.voltops.driver.BuildConfig;
import com.voltops.driver.R;
import com.voltops.driver.VoltOpsApplication;
import com.voltops.driver.adapters.StopTimelineAdapter;
import com.voltops.driver.data.DriverRepository;
import com.voltops.driver.databinding.ActivityRouteDetailsBinding;
import com.voltops.driver.deliveries.DeliveryDetailsActivity;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.models.LiveLocation;
import com.voltops.driver.services.RouteTrackingService;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;
import com.voltops.driver.utils.NavigationHelper;
import com.voltops.driver.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RouteDetailsActivity extends AppCompatActivity {
    private ActivityRouteDetailsBinding binding;
    private DriverRepository repository;
    private StopTimelineAdapter stopAdapter;
    private String assignmentId;
    private Assignment currentAssignment;
    private DeliveryStop nextPendingStop;
    private GoogleMap googleMap;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.get(Manifest.permission.ACCESS_FINE_LOCATION);
                Boolean coarse = result.get(Manifest.permission.ACCESS_COARSE_LOCATION);
                if (Boolean.TRUE.equals(fine) || Boolean.TRUE.equals(coarse)) {
                    proceedStartRoute();
                } else {
                    new AlertDialog.Builder(this)
                            .setTitle("Location Permission Required")
                            .setMessage("VoltOps needs location permission to share live delivery GPS with the fleet control center during an active route.")
                            .setPositiveButton("OK", null)
                            .show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRouteDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = ((VoltOpsApplication) getApplication()).getRepository();
        assignmentId = getIntent().getStringExtra(Constants.EXTRA_ASSIGNMENT_ID);
        if (assignmentId == null) {
            Assignment fallback = repository.getPrimaryOrActiveAssignment();
            if (fallback != null) assignmentId = fallback.assignmentId;
        }

        binding.btnBack.setOnClickListener(v -> finish());

        stopAdapter = new StopTimelineAdapter(stop -> {
            Intent i = new Intent(this, DeliveryDetailsActivity.class);
            i.putExtra(Constants.EXTRA_DELIVERY_ID, stop.deliveryId);
            startActivity(i);
        });
        binding.rvRouteStops.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRouteStops.setAdapter(stopAdapter);

        setupMapLayer();

        binding.btnStartRoute.setOnClickListener(v -> requestPermissionsAndStart());
        binding.btnNavigateGoogleMaps.setOnClickListener(v -> {
            if (nextPendingStop != null) {
                NavigationHelper.openTurnByTurnNavigation(this,
                        nextPendingStop.latitude, nextPendingStop.longitude, nextPendingStop.customerName);
            } else {
                Toast.makeText(this, "All stops in this route are finished.", Toast.LENGTH_SHORT).show();
            }
        });

        binding.cardNextStop.setOnClickListener(v -> {
            if (nextPendingStop != null) {
                Intent i = new Intent(this, DeliveryDetailsActivity.class);
                i.putExtra(Constants.EXTRA_DELIVERY_ID, nextPendingStop.deliveryId);
                startActivity(i);
            }
        });

        binding.tvSimulateRecalc.setOnClickListener(v -> {
            if (currentAssignment != null) {
                repository.simulateDispatcherRouteUpdate(currentAssignment.assignmentId);
                Toast.makeText(this, "Checked central route & refreshed ETAs.", Toast.LENGTH_SHORT).show();
            }
        });

        repository.getAssignmentsLive().observe(this, list -> bindAssignment());
        repository.getLocationLive().observe(this, loc -> {
            bindLocation(loc);
            renderMap();
        });
    }

    private void setupMapLayer() {
        if (BuildConfig.HAS_MAPS_API_KEY) {
            binding.googleMapContainer.setVisibility(View.VISIBLE);
            binding.fallbackMapView.setVisibility(View.GONE);
            binding.tvMapLayerBadge.setText("GOOGLE MAPS LIVE");
            SupportMapFragment mapFragment = SupportMapFragment.newInstance();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.googleMapContainer, mapFragment)
                    .commit();
            mapFragment.getMapAsync(map -> {
                googleMap = map;
                renderMap();
            });
        } else {
            binding.googleMapContainer.setVisibility(View.GONE);
            binding.fallbackMapView.setVisibility(View.VISIBLE);
            binding.tvMapLayerBadge.setText("ROUTE VECTOR PREVIEW");
        }
    }

    private void bindAssignment() {
        currentAssignment = repository.getAssignmentById(assignmentId);
        if (currentAssignment == null) {
            binding.tvRouteTitle.setText("Route Unavailable");
            return;
        }
        binding.tvRouteTitle.setText(currentAssignment.assignmentId);
        UiUtils.applyStatusPill(binding.tvRouteStatusBadge, currentAssignment.status);
        binding.tvRouteRevisedBanner.setVisibility(currentAssignment.routeRevised ? View.VISIBLE : View.GONE);

        binding.tvDepotOrigin.setText("Depot Origin: " + currentAssignment.depotName);
        binding.tvRouteMetrics.setText(FormatUtils.formatDistanceKm(currentAssignment.totalDistanceKm)
                + "  •  Est. " + FormatUtils.formatDurationMinutes(currentAssignment.estimatedDurationMinutes)
                + "  •  Pred. End SOC " + currentAssignment.predictedArrivalSOC + "%");

        stopAdapter.submitList(currentAssignment.orderedStops);
        nextPendingStop = findNextPendingStop(currentAssignment.orderedStops);
        if (nextPendingStop != null) {
            binding.cardNextStop.setVisibility(View.VISIBLE);
            binding.tvNextStopTitle.setText("Stop " + nextPendingStop.stopOrder + ": " + nextPendingStop.customerName
                    + " (" + nextPendingStop.etaText + ")");
            binding.tvNextStopAddress.setText(nextPendingStop.address);
        } else {
            binding.cardNextStop.setVisibility(View.GONE);
        }

        if (Constants.ASSIGNMENT_COMPLETED.equals(currentAssignment.status)) {
            binding.btnStartRoute.setVisibility(View.GONE);
            binding.btnNavigateGoogleMaps.setVisibility(View.GONE);
            RouteTrackingService.stop(this);
        } else if (Constants.ASSIGNMENT_IN_PROGRESS.equals(currentAssignment.status)) {
            binding.btnStartRoute.setVisibility(View.VISIBLE);
            binding.btnStartRoute.setText("ACTIVE ROUTE • OPEN NEXT STOP");
            binding.btnNavigateGoogleMaps.setVisibility(View.VISIBLE);
        } else {
            binding.btnStartRoute.setVisibility(View.VISIBLE);
            binding.btnStartRoute.setText(R.string.action_start_route);
            binding.btnNavigateGoogleMaps.setVisibility(View.VISIBLE);
        }

        renderMap();
    }

    private DeliveryStop findNextPendingStop(List<DeliveryStop> stops) {
        if (stops == null) return null;
        for (DeliveryStop s : stops) {
            if (Constants.DELIVERY_ARRIVED.equals(s.status)) return s;
        }
        for (DeliveryStop s : stops) {
            if (Constants.DELIVERY_PENDING.equals(s.status)) return s;
        }
        return null;
    }

    private void bindLocation(LiveLocation loc) {
        if (loc == null) return;
        binding.tvLiveGpsStatus.setText(String.format(Locale.getDefault(),
                "GPS: %.4f, %.4f  •  %s", loc.latitude, loc.longitude, FormatUtils.formatStatusLabel(loc.syncState)));
    }

    private void renderMap() {
        LiveLocation loc = repository.getLocationLive().getValue();
        binding.fallbackMapView.setRouteData(currentAssignment, loc);
        if (googleMap == null || currentAssignment == null) return;

        googleMap.clear();
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        PolylineOptions poly = new PolylineOptions()
                .width(10f)
                .color(ContextCompat.getColor(this, R.color.voltops_black));

        LatLng depot = new LatLng(currentAssignment.depotLatitude, currentAssignment.depotLongitude);
        googleMap.addMarker(new MarkerOptions()
                .position(depot)
                .title(currentAssignment.depotName)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        poly.add(depot);
        bounds.include(depot);

        if (currentAssignment.orderedStops != null) {
            for (DeliveryStop s : currentAssignment.orderedStops) {
                LatLng pos = new LatLng(s.latitude, s.longitude);
                float hue = Constants.DELIVERY_DELIVERED.equals(s.status)
                        ? BitmapDescriptorFactory.HUE_GREEN
                        : (Constants.DELIVERY_FAILED.equals(s.status)
                        ? BitmapDescriptorFactory.HUE_RED
                        : BitmapDescriptorFactory.HUE_ORANGE);
                googleMap.addMarker(new MarkerOptions()
                        .position(pos)
                        .title("Stop " + s.stopOrder + ": " + s.customerName)
                        .snippet(s.status + " • ETA " + s.etaText)
                        .icon(BitmapDescriptorFactory.defaultMarker(hue)));
                poly.add(pos);
                bounds.include(pos);
            }
        }
        googleMap.addPolyline(poly);
        try {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), 100));
        } catch (Exception ignored) {}
    }

    private void requestPermissionsAndStart() {
        if (currentAssignment == null) return;
        if (Constants.ASSIGNMENT_IN_PROGRESS.equals(currentAssignment.status) && nextPendingStop != null) {
            Intent i = new Intent(this, DeliveryDetailsActivity.class);
            i.putExtra(Constants.EXTRA_DELIVERY_ID, nextPendingStop.deliveryId);
            startActivity(i);
            return;
        }

        boolean hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (hasFine || hasCoarse) {
            proceedStartRoute();
        } else {
            List<String> perms = new ArrayList<>();
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
            perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS);
            }
            permissionLauncher.launch(perms.toArray(new String[0]));
        }
    }

    private void proceedStartRoute() {
        if (currentAssignment == null) return;
        repository.startRoute(currentAssignment.assignmentId, (ok, message) -> {
            if (ok) {
                RouteTrackingService.start(this, currentAssignment.assignmentId);
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }
}
