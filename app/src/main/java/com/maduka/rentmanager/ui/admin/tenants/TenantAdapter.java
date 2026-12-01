package com.maduka.rentmanager.ui.admin.tenants;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.maduka.rentmanager.R;
import com.maduka.rentmanager.data.model.PresenceStatus;
import com.maduka.rentmanager.data.model.Tenant;
import com.maduka.rentmanager.ui.common.StatusPill;
import com.maduka.rentmanager.util.DateCalculator;
import com.maduka.rentmanager.util.StatusPresentation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TenantAdapter extends RecyclerView.Adapter<TenantAdapter.ViewHolder> {

    /** Confirms whether an overdue tenant is still physically at the shop - Super Admin only.
     * Yupo reaffirms presence (TenantRepository.setPresence); Hayupo ends the tenancy outright
     * (TenantRepository.endTenancy) - mirrors ShopAdapter's identical prompt on shop cards. */
    public interface OnPresenceDecisionListener {
        void onYupo(Tenant tenant);
        void onHayupo(Tenant tenant);
    }

    /** Tap on a tenant card - wired for Super Admin only (set due date / delete). */
    public interface OnTenantClickListener { void onTenantClick(Tenant tenant); }

    private OnTenantClickListener clickListener;

    public void setOnTenantClickListener(OnTenantClickListener listener) {
        this.clickListener = listener;
    }

    private final List<Tenant> tenants = new ArrayList<>();
    private Map<String, String> shopNamesById = new HashMap<>();
    private boolean showPresenceActions;
    private OnPresenceDecisionListener presenceListener;

    public void submitList(List<Tenant> newTenants) {
        tenants.clear();
        tenants.addAll(newTenants);
        notifyDataSetChanged();
    }

    /** The Yupo/Hayupo decision is Super-Admin-only - TenantsFragment passes true only for that role. */
    public void setShowPresenceActions(boolean show) {
        this.showPresenceActions = show;
        notifyDataSetChanged();
    }

    public void setOnPresenceDecisionListener(OnPresenceDecisionListener listener) {
        this.presenceListener = listener;
    }

    public String shopNameFor(String shopId) {
        String name = shopNamesById.get(shopId);
        return name != null ? name : shopId;
    }

    /** Maps shopId -> display name, so the card can show the tenant's shop by name rather than
     * its internal Firebase key. Supplied separately from TenantsFragment's ShopRepository feed
     * since Tenant itself only stores shopId. */
    public void setShopNames(Map<String, String> newShopNames) {
        shopNamesById = newShopNames;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tenant_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Tenant tenant = tenants.get(position);
        holder.bind(tenant, shopNamesById, showPresenceActions, presenceListener);
        holder.itemView.setOnClickListener(clickListener == null ? null : v -> clickListener.onTenantClick(tenant));
        holder.itemView.setClickable(clickListener != null);
    }

    @Override
    public int getItemCount() { return tenants.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final View accentBar;
        private final TextView tvName;
        private final TextView tvContact;
        private final TextView tvStatus;
        private final TextView tvRent;
        private final TextView tvLastPayment;
        private final TextView tvDueDate;
        private final TextView tvDaysRemaining;
        private final View rowPresenceCheck;
        private final TextView btnYupo;
        private final TextView btnHayupo;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            accentBar = itemView.findViewById(R.id.accentBar);
            tvName = itemView.findViewById(R.id.tvName);
            tvContact = itemView.findViewById(R.id.tvContact);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvRent = itemView.findViewById(R.id.tvRent);
            tvLastPayment = itemView.findViewById(R.id.tvLastPayment);
            tvDueDate = itemView.findViewById(R.id.tvDueDate);
            tvDaysRemaining = itemView.findViewById(R.id.tvDaysRemaining);
            rowPresenceCheck = itemView.findViewById(R.id.rowPresenceCheck);
            btnYupo = itemView.findViewById(R.id.btnYupo);
            btnHayupo = itemView.findViewById(R.id.btnHayupo);
        }

        void bind(Tenant tenant, Map<String, String> shopNamesById, boolean showPresenceActions,
                  OnPresenceDecisionListener presenceListener) {
            tvName.setText(tenant.getName());

            String phone = com.maduka.rentmanager.util.PhoneFormat.display(tenant.getPhone());
            String shopName = shopNamesById.get(tenant.getShopId());
            if (shopName == null) shopName = tenant.getShopId();

            StringBuilder detail = new StringBuilder();
            detail.append(shopName);
            if (!phone.isEmpty()) detail.append("  ·  ").append(phone);
            tvContact.setText(detail.toString());

            tvRent.setText(String.format(Locale.US, "TSh %,d", tenant.getMonthlyRent()));

            long now = System.currentTimeMillis();
            boolean overdue = DateCalculator.isOverdue(tenant.getDueDate(), now);
            PresenceStatus presence = tenant.getPresenceStatus() != null ? tenant.getPresenceStatus() : PresenceStatus.YUPO;

            StatusPresentation.Tone tone = StatusPresentation.toneFor(presence, overdue);
            int labelRes;
            if (tone == StatusPresentation.Tone.WAIT) {
                labelRes = R.string.status_awaiting;
            } else if (tone == StatusPresentation.Tone.BAD) {
                labelRes = R.string.status_hayupo;
            } else {
                labelRes = R.string.status_yupo;
            }
            if (tenant.isLeaving()) {
                tone = StatusPresentation.Tone.WAIT;
                labelRes = R.string.status_leaving;
            }
            StatusPill.apply(tvStatus, tone, labelRes);
            StatusPill.accent(accentBar, tone);

            String notSet = itemView.getContext().getString(R.string.label_date_not_set);
            tvLastPayment.setText(DateCalculator.formatDueDateOrUnknown(tenant.getLastPaymentDate(), notSet));
            tvDueDate.setText(DateCalculator.formatDueDateOrUnknown(tenant.getDueDate(), notSet));
            if (!DateCalculator.hasValidDueDate(tenant.getDueDate())) {
                tvDaysRemaining.setText(notSet);
            } else {
                int days = DateCalculator.daysBetween(now, tenant.getDueDate());
                tvDaysRemaining.setText(overdue
                        ? itemView.getContext().getString(R.string.card_days_overdue_short, Math.abs(days))
                        : itemView.getContext().getString(R.string.card_days_left_short, days));
                tvDaysRemaining.setTextColor(androidx.core.content.ContextCompat.getColor(itemView.getContext(),
                        StatusPresentation.fgColorRes(tone)));
            }

            boolean showPresence = overdue && presence == PresenceStatus.YUPO && showPresenceActions;
            rowPresenceCheck.setVisibility(showPresence ? View.VISIBLE : View.GONE);
            if (showPresence) {
                btnYupo.setOnClickListener(v -> {
                    if (presenceListener != null) presenceListener.onYupo(tenant);
                });
                btnHayupo.setOnClickListener(v -> {
                    if (presenceListener != null) presenceListener.onHayupo(tenant);
                });
            }
        }
    }
}
