package com.maduka.rentmanager.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.maduka.rentmanager.R;
import com.maduka.rentmanager.util.PhoneFormat;

/** Call, SMS, and WhatsApp for a tenant phone number. No email actions. */
public final class PhoneActions {
    private PhoneActions() {}

    public static void show(Context context, String rawPhone) {
        String digits = PhoneFormat.e164Digits(rawPhone);
        if (digits.isEmpty()) {
            toast(context, R.string.tenant_phone_missing);
            return;
        }
        String shown = PhoneFormat.display(rawPhone);
        new ActionSheet(context, shown, context.getString(R.string.tenant_details_phone))
                .add(R.drawable.ic_call, R.string.tenant_action_call, () -> dial(context, digits))
                .add(R.drawable.ic_sms, R.string.tenant_action_sms, () -> sms(context, digits))
                .add(R.drawable.ic_whatsapp, R.string.tenant_action_whatsapp, () -> whatsApp(context, digits))
                .show();
    }

    /** Puts call / SMS / WhatsApp at the top of an existing sheet when a phone is on file. */
    public static ActionSheet prepend(Context context, ActionSheet sheet, String rawPhone) {
        String digits = PhoneFormat.e164Digits(rawPhone);
        if (digits.isEmpty()) return sheet;
        String shown = PhoneFormat.display(rawPhone);
        return sheet
                .add(R.drawable.ic_call, R.string.tenant_action_call, shown, () -> dial(context, digits))
                .add(R.drawable.ic_sms, R.string.tenant_action_sms, shown, () -> sms(context, digits))
                .add(R.drawable.ic_whatsapp, R.string.tenant_action_whatsapp, shown, () -> whatsApp(context, digits));
    }

    private static void dial(Context context, String digits) {
        start(context, new Intent(Intent.ACTION_DIAL, Uri.parse("tel:+" + digits)));
    }

    private static void sms(Context context, String digits) {
        start(context, new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:+" + digits)));
    }

    private static void whatsApp(Context context, String digits) {
        start(context, new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + digits)));
    }

    private static void start(Context context, Intent intent) {
        try {
            if (!(context instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Exception ignored) {
            toast(context, R.string.tenant_phone_missing);
        }
    }

    private static void toast(Context context, int messageRes) {
        if (context instanceof Activity) {
            MadukaToast.show((Activity) context, context.getString(messageRes), MadukaToast.Kind.INFO);
        }
    }
}
