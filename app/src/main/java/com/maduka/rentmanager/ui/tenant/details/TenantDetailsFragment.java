package com.maduka.rentmanager.ui.tenant.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.ValueEventListener;
import com.maduka.rentmanager.R;
import com.maduka.rentmanager.data.AuthRepository;
import com.maduka.rentmanager.data.ShopRepository;
import com.maduka.rentmanager.data.TenantRepository;
import com.maduka.rentmanager.data.model.PresenceStatus;
import com.maduka.rentmanager.data.model.Shop;
import com.maduka.rentmanager.data.model.Tenant;
import com.maduka.rentmanager.ui.common.StatusPill;
import com.maduka.rentmanager.util.DateCalculator;
import com.maduka.rentmanager.util.StatusPresentation;

import java.util.Locale;

/** Tenant's own shop/lease details - retrieves only the signed-in tenant's own record
 * (observeTenant(uid)) and their own shop (observeShop(shopId)), never the full portfolio. */
public class TenantDetailsFragment extends Fragment {
    private final TenantRepository tenantRepository = new TenantRepository();
    private final ShopRepository shopRepository = new ShopRepository();

    private TextView tvSubtitle;
    private Row rowShop, rowPhone, rowRent, rowMoveIn, rowDueDate, rowStatus;
    private String tenantUid, tenantShopId;
    private ValueEventListener tenantRegistration, shopRegistration;

    private static class Row {
        final TextView label, value;
        Row(View root) {
            label = root.findViewById(R.id.tvLabel);
            value = root.findViewById(R.id.tvValue);
        }
        void set(String labelText, String valueText) {
            label.setText(labelText);
            value.setText(valueText);
        }
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tenant_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tvSubtitle = view.findViewById(R.id.tvSubtitle);
        rowShop = new Row(view.findViewById(R.id.rowShop));
        rowPhone = new Row(view.findViewById(R.id.rowPhone));
        rowRent = new Row(view.findViewById(R.id.rowRent));
        rowMoveIn = new Row(view.findViewById(R.id.rowMoveIn));
        rowDueDate = new Row(view.findViewById(R.id.rowDueDate));
        rowStatus = new Row(view.findViewById(R.id.rowStatus));

        tenantUid = new AuthRepository().currentUid();
        if (tenantUid == null) return;
        tenantRegistration = tenantRepository.observeTenant(tenantUid, new TenantRepository.TenantListener() {
            @Override
            public void onTenant(Tenant tenant) {
                if (!isAdded() || tenant == null) return;
                bind(tenant);
            }

            @Override
            public void onError(String message) { }
        });
    }

    @Override
    public void onDestroyView() {
        if (tenantRegistration != null) tenantRepository.stopObservingTenant(tenantUid, tenantRegistration);
        if (shopRegistration != null) shopRepository.stopObservingShop(tenantShopId, shopRegistration);
        tenantRegistration = null;
        shopRegistration = null;
        super.onDestroyView();
    }

    private void bind(Tenant tenant) {
        tenantShopId = tenant.getShopId();
        shopRegistration = shopRepository.observeShop(tenant.getShopId(), new ShopRepository.ShopListener() {
            @Override
            public void onShop(Shop shop) {
                if (!isAdded()) return;
                String shopName = shop != null && shop.getName() != null ? shop.getName() : tenant.getShopId();
                tvSubtitle.setText(shopName);
                rowShop.set(getString(R.string.tenant_details_shop_label), shopName);
            }

            @Override
            public void onError(String message) { }
        });

        String phone = com.maduka.rentmanager.util.PhoneFormat.display(tenant.getPhone());
        rowPhone.set(getString(R.string.tenant_details_phone), phone.isEmpty() ? "—" : phone);
        if (!phone.isEmpty()) {
            rowPhone.value.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.md_accent_300));
        }
        View phoneRow = getView() != null ? getView().findViewById(R.id.rowPhone) : null;
        if (phoneRow != null && !phone.isEmpty()) {
            phoneRow.setOnClickListener(v ->
                    com.maduka.rentmanager.ui.common.PhoneActions.show(requireContext(), tenant.getPhone()));
        }
        rowRent.set(getString(R.string.tenant_details_monthly_rent),
                String.format(Locale.US, "TSh %,d", tenant.getMonthlyRent()));
        rowMoveIn.set(getString(R.string.tenant_details_move_in_date), DateCalculator.formatDdMmYyyy(tenant.getMoveInDate()));
        rowDueDate.set(getString(R.string.label_due_date), DateCalculator.formatDdMmYyyy(tenant.getDueDate()));

        PresenceStatus presence = tenant.getPresenceStatus() != null ? tenant.getPresenceStatus() : PresenceStatus.YUPO;
        boolean overdue = DateCalculator.isOverdue(tenant.getDueDate(), System.currentTimeMillis());
        StatusPresentation.Tone tone;
        int labelRes;
        if (overdue) {
            tone = StatusPresentation.Tone.BAD;
            labelRes = R.string.status_overdue;
        } else if (presence == PresenceStatus.YUPO) {
            tone = StatusPresentation.Tone.GOOD;
            labelRes = R.string.status_active;
        } else {
            tone = StatusPresentation.Tone.BAD;
            labelRes = R.string.status_disabled;
        }
        StatusPill.apply(rowStatus.value, tone, labelRes);
        rowStatus.label.setText(getString(R.string.tenant_details_status));
    }
}
