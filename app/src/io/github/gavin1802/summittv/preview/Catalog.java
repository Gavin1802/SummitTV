package io.github.gavin1802.summittv.preview;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.text.TextUtils;
import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Discovery adapted from dumbtv contributors' Catalog.java. See third_party/dumbtv/LICENSE. */
final class Catalog {
    static final class Target {
        final String id, label;
        final Intent intent;
        Target(String id, CharSequence label, Intent intent) {
            this.id = id;
            this.label = TextUtils.isEmpty(label) ? id : label.toString();
            this.intent = intent;
        }
    }

    final List<Target> apps = new ArrayList<>();
    final List<Target> ports = new ArrayList<>();
    String warning = "";

    Catalog(Context context) {
        PackageManager pm = context.getPackageManager();
        Set<String> seen = new HashSet<>();
        seen.add(context.getPackageName());
        Collator order = Collator.getInstance();
        try {
            for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
                Intent filter = new Intent(Intent.ACTION_MAIN).addCategory(category);
                for (ResolveInfo result : pm.queryIntentActivities(filter, 0)) {
                    ActivityInfo ai = result.activityInfo;
                    if (ai == null || !ai.exported || !ai.enabled || !seen.add(ai.packageName)) continue;
                    Intent open = new Intent(filter).setClassName(ai.packageName, ai.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                    apps.add(new Target(ai.packageName, result.loadLabel(pm), open));
                }
            }
            apps.sort((a,b) -> order.compare(a.label, b.label));
        } catch (RuntimeException e) {
            warning = "Some apps could not be listed.";
        }
        try {
            TvInputManager tv = (TvInputManager) context.getSystemService(Context.TV_INPUT_SERVICE);
            if (tv == null) return;
            for (TvInputInfo input : tv.getTvInputList()) {
                if (input.getType() != TvInputInfo.TYPE_HDMI || !input.isPassthroughInput() || input.isHidden(context)) continue;
                CharSequence name = input.loadCustomLabel(context);
                if (TextUtils.isEmpty(name)) name = input.loadLabel(context);
                Intent open = new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input.getId()));
                ports.add(new Target(input.getId(), name, open));
            }
            ports.sort((a,b) -> order.compare(a.label,b.label));
        } catch (RuntimeException e) {
            warning += " HDMI discovery unavailable. Use the TV input selector.";
        }
    }

    Target lookup(int slot, String saved) {
        List<Target> choices = slot < Shelf.INPUT_START ? apps : ports;
        Target match = null;
        for (Target item : choices) {
            if (saved != null) {
                if (saved.equals(item.id)) return item;
            } else if (slot < Shelf.INPUT_START && Shelf.appSlot(item.label) == slot) {
                if (match != null) return null; // let the user resolve duplicate labels
                match = item;
            }
        }
        return match;
    }
}
