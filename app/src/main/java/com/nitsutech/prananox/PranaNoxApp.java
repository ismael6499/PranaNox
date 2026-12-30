package com.nitsutech.prananox;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.nitsutech.prananox.data.PranaRepository;

public class PranaNoxApp extends Application {
    public static final String CHANNEL_SESSION = "prananox_session";

    @Override
    public void onCreate() {
        super.onCreate();
        applySavedLanguage();
        createNotificationChannels();
    }

    public void applySavedLanguage() {
        PranaRepository repo = PranaRepository.getInstance(this);
        String lang = repo.getLanguageMode();
        if ("en".equals(lang)) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"));
        } else if ("es".equals(lang)) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es"));
        } else {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList());
        }
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_SESSION,
                    getString(R.string.notif_channel_session),
                    NotificationManager.IMPORTANCE_LOW
            );
            ch.setDescription(getString(R.string.notif_channel_session_desc));
            ch.setShowBadge(false);
            ch.setSound(null, null);
            ch.enableVibration(false);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(ch);
            }
        }
    }
}
