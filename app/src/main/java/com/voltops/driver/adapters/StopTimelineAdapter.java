package com.voltops.driver.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.voltops.driver.databinding.ItemRouteStopBinding;
import com.voltops.driver.models.DeliveryStop;
import com.voltops.driver.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;

public class StopTimelineAdapter extends RecyclerView.Adapter<StopTimelineAdapter.ViewHolder> {
    public interface OnStopClickListener {
        void onStopClicked(DeliveryStop stop);
    }

    private final List<DeliveryStop> stops = new ArrayList<>();
    private final OnStopClickListener listener;

    public StopTimelineAdapter(OnStopClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DeliveryStop> list) {
        stops.clear();
        if (list != null) stops.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRouteStopBinding binding = ItemRouteStopBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DeliveryStop stop = stops.get(position);
        holder.binding.tvStopNumber.setText(String.valueOf(stop.stopOrder));
        holder.binding.tvStopCustomer.setText(stop.orderId + " • " + stop.customerName);
        holder.binding.tvStopAddress.setText(stop.address);
        holder.binding.tvStopEta.setText("ETA: " + stop.etaText);
        UiUtils.applyStatusPill(holder.binding.tvStopStatus, stop.status);
        holder.itemView.setOnClickListener(v -> listener.onStopClicked(stop));
    }

    @Override
    public int getItemCount() {
        return stops.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemRouteStopBinding binding;
        ViewHolder(ItemRouteStopBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
