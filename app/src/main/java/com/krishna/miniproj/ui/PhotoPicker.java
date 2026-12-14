package com.krishna.miniproj.ui;

import android.content.Intent;
import android.net.Uri;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.util.function.Consumer;

/**
 * Registers an OpenDocument launcher on an activity so dialogs can attach
 * item or receipt photos with persisted read permissions.
 */
public final class PhotoPicker {

    public interface Host {
        void pickPhoto(Consumer<String> onPicked);
    }

    private Consumer<String> pendingCallback;
    private final ActivityResultLauncher<String[]> launcher;

    public PhotoPicker(AppCompatActivity activity) {
        this.launcher = activity.registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    Consumer<String> callback = pendingCallback;
                    pendingCallback = null;
                    if (uri == null || callback == null) {
                        return;
                    }
                    try {
                        activity.getContentResolver().takePersistableUriPermission(
                                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                        // Some providers grant temporary read access without persistable flags.
                    }
                    callback.accept(uri.toString());
                });
    }

    public void launch(Consumer<String> onPicked) {
        pendingCallback = onPicked;
        launcher.launch(new String[]{"image/*"});
    }
}
