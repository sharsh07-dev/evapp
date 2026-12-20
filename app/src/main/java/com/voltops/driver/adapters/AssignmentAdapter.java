package com.voltops.driver.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.voltops.driver.databinding.ItemAssignmentBinding;
import com.voltops.driver.models.Assignment;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;
import com.voltops.driver.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.ViewHolder> {
    public interface Listener {
        void onAccept(Assignment assignment);
        void onOpenRoute(Assignment assignment);
        void onReportIssue(Assignment assignment);
    }

    private final List<Assignment> items = new ArrayList<>();
    private final Listener listener;

    public AssignmentAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Assignment> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAssignmentBinding binding = ItemAssignmentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Assignment a = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.binding.tvAssignmentId.setText(a.assignmentId);
        UiUtils.applyStatusPill(holder.binding.tvAssignmentStatus, a.status);

        int stopCount = a.orderedStops != null ? a.orderedStops.size() : 0;
        holder.binding.tvVehicleAndStops.setText(a.vehicleId + " (" + a.vehicleRegistration + ") • " + stopCount + " Stops");
        holder.binding.tvPickupLocation.setText("Pickup: " + a.pickupLocation);

        StringBuilder locs = new StringBuilder("Stops: ");
        if (a.orderedStops != null && !a.orderedStops.isEmpty()) {
            for (int i = 0; i < a.orderedStops.size(); i++) {
                DeliveryStop s = a.orderedStops.get(i);
                if (i > 0) locs.append(" → ");
                locs.append(s.customerName);
            }
        } else {
            locs.append("No stops");
        }
        holder.binding.tvDeliveryLocations.setText(locs.toString());

        holder.binding.tvDistanceDuration.setText("Route: " + FormatUtils.formatDistanceKm(a.totalDistanceKm)
                + "  •  Est. time: " + FormatUtils.formatDurationMinutes(a.estimatedDurationMinutes));
        holder.binding.tvBatteryForecast.setText("Start SOC: " + a.startingSOC + "%  →  Predicted End SOC: " + a.predictedArrivalSOC + "%");

        if (Constants.ASSIGNMENT_NEW.equals(a.status)) {
            holder.binding.btnPrimaryAction.setText("Accept Assignment");
            holder.binding.btnPrimaryAction.setOnClickListener(v -> listener.onAccept(a));
        } else if (Constants.ASSIGNMENT_COMPLETED.equals(a.status)
                || Constants.ASSIGNMENT_CANCELLED.equals(a.status)
                || Constants.ASSIGNMENT_REJECTED.equals(a.status)) {
            holder.binding.btnPrimaryAction.setText("View Route Summary");
            holder.binding.btnPrimaryAction.setOnClickListener(v -> listener.onOpenRoute(a));
        } else {
            holder.binding.btnPrimaryAction.setText("Open Route & Navigate");
            holder.binding.btnPrimaryAction.setOnClickListener(v -> listener.onOpenRoute(a));
        }

        boolean canReport = !Constants.ASSIGNMENT_COMPLETED.equals(a.status)
                && !Constants.ASSIGNMENT_CANCELLED.equals(a.status);
        holder.binding.btnReportIssue.setVisibility(canReport ? View.VISIBLE : View.GONE);
        holder.binding.btnReportIssue.setOnClickListener(v -> listener.onReportIssue(a));
        holder.itemView.setOnClickListener(v -> listener.onOpenRoute(a));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemAssignmentBinding binding;
        ViewHolder(ItemAssignmentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
