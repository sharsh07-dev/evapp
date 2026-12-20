package com.voltops.driver.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.voltops.driver.R;
import com.voltops.driver.databinding.ItemNotificationBinding;
import com.voltops.driver.models.AppNotification;
import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {
    public interface Listener {
        void onNotificationClicked(AppNotification notification);
    }

    private final List<AppNotification> items = new ArrayList<>();
    private final Listener listener;

    public NotificationAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<AppNotification> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotificationBinding binding = ItemNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppNotification n = items.get(position);
        holder.binding.tvNotifType.setText(FormatUtils.formatStatusLabel(n.type));
        holder.binding.tvNotifTime.setText(FormatUtils.formatRelativeTime(n.createdAt));
        holder.binding.tvNotifTitle.setText(n.title);
        holder.binding.tvNotifBody.setText(n.body);
        holder.binding.viewUnreadDot.setVisibility(n.read ? View.GONE : View.VISIBLE);

        int iconRes = R.drawable.ic_notifications;
        int tintColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary);
        if (Constants.NOTIF_CHARGING.equals(n.type)) {
            iconRes = R.drawable.ic_charging;
            tintColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.voltops_green);
        } else if (Constants.NOTIF_BATTERY.equals(n.type) || Constants.NOTIF_EMERGENCY.equals(n.type)) {
            iconRes = R.drawable.ic_warning;
            tintColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.voltops_amber);
        } else if (Constants.NOTIF_ASSIGNMENT.equals(n.type) || Constants.NOTIF_ROUTE_CHANGE.equals(n.type)) {
            iconRes = R.drawable.ic_route;
        }
        holder.binding.ivNotifIcon.setImageResource(iconRes);
        holder.binding.ivNotifIcon.setColorFilter(tintColor);
        holder.itemView.setAlpha(n.read ? 0.78f : 1.0f);
        holder.itemView.setOnClickListener(v -> listener.onNotificationClicked(n));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemNotificationBinding binding;
        ViewHolder(ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
