package dev.oneweather.trial;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

/* loaded from: classes.dex */
final class Header {
    final HeaderMeta meta=new HeaderMeta();
    boolean compose;
    int height;
    int labels;
    int limit;
    int views;
    final Reading reading = new Reading();
    final Rect rect = new Rect();
    int budget = 400;

    Header() {
    }

    void inspect(CharSequence charSequence, int i, boolean z, boolean z2) {
        if (charSequence == null || charSequence.length() == 0 || charSequence.length() > 160) {
            return;
        }
        this.labels++;
        this.reading.label(charSequence.toString(), i, z, this.height, z2);
    }

    void scan(View view, int i) {
        int i2 = this.budget - 1;
        this.budget = i2;
        if (i2 < 0 || i > 48 || view.getVisibility() != 0 || view.getAlpha() < 0.1f || !view.getGlobalVisibleRect(this.rect) || this.rect.top >= this.limit) {
            return;
        }
        int centerY = this.rect.centerY();
        this.views++;
        if (view.getClass().getName().contains("ComposeView")) {
            this.compose = true;
        }
        if (centerY < this.limit && !(view instanceof EditText)) {
            String id="";
            if(view.getId()>0)try{id=view.getResources().getResourceEntryName(view.getId());}catch(android.content.res.Resources.NotFoundException ignored){}
            CharSequence desc=view.getContentDescription();
            if(desc!=null)meta.label("",desc.toString());
            if (view instanceof TextView) {
                TextView textView = (TextView) view;
                if(textView.getText()!=null)meta.label(id,textView.getText().toString());
                inspect(textView.getText(), centerY, textView.getTextSize() >= view.getResources().getDisplayMetrics().density * 36.0f, true);
            }
            inspect(view.getContentDescription(), centerY, false, false);
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i3 = 0; i3 < viewGroup.getChildCount() && this.budget > 0; i3++) {
                scan(viewGroup.getChildAt(i3), i + 1);
            }
        }
    }

    Bundle read(View view) {
        this.height = view.getHeight();
        this.limit = Math.round(this.height * 0.37f);
        scan(view, 0);
        Bundle bundle = new Bundle();
        bundle.putString("diag", String.valueOf(this.reading.reason()) + " · " + this.reading.skies + " sky · " + this.reading.temps + " temp" + (this.compose ? " · Compose" : ""));
        bundle.putLong("scanAt",System.currentTimeMillis());
        bundle.putString("owCity",meta.conflict?"":meta.city);
        bundle.putString("owObserved",meta.observed);
        bundle.putString("owUpdated",meta.updated);
        if (this.reading.ready()) {
            bundle.putString("sky", this.reading.condition);
            if (this.reading.ready()) {
                bundle.putString("temp", this.reading.degrees);
            }
            bundle.putLong("at", bundle.getLong("scanAt"));
        }
        return bundle;
    }
}
