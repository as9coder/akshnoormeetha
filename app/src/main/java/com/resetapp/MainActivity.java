package com.resetapp;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.UserManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQUEST_ENABLE_ADMIN = 1;
    private static final long RESTART_GRACE_MS = 30_000;

    private DevicePolicyManager policyManager;
    private ComponentName admin;

    private TextView permissionStatus;
    private Button permissionButton;
    private CheckBox eraseSd;
    private EditText eraseWord;
    private Button eraseButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        policyManager = getSystemService(DevicePolicyManager.class);
        admin = new ComponentName(this, ResetAdminReceiver.class);

        permissionStatus = findViewById(R.id.permission_status);
        permissionButton = findViewById(R.id.permission_button);
        eraseSd = findViewById(R.id.erase_sd);
        eraseWord = findViewById(R.id.erase_word);
        eraseButton = findViewById(R.id.erase_button);

        findViewById(R.id.fix_app_info).setOnClickListener(v -> openScreen(
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:com.android.settings"))));
        findViewById(R.id.fix_reset_screen).setOnClickListener(v -> openScreen(
                new Intent(Settings.ACTION_PRIVACY_SETTINGS)));

        permissionButton.setOnClickListener(v -> togglePermission());
        eraseButton.setOnClickListener(v -> confirmErase());
        eraseWord.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refresh();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The permission can change outside the app (system screen or adb).
        refresh();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ENABLE_ADMIN && !policyManager.isAdminActive(admin)) {
            toast(R.string.permission_failed);
        }
    }

    private void refresh() {
        showState(policyManager.isAdminActive(admin));
    }

    private void showState(boolean active) {
        permissionStatus.setText(active ? R.string.permission_on : R.string.permission_off);
        permissionButton.setText(active ? R.string.permission_disable : R.string.permission_enable);
        boolean typed = getString(R.string.erase_word)
                .equalsIgnoreCase(eraseWord.getText().toString().trim());
        eraseButton.setEnabled(active && typed);
    }

    private void togglePermission() {
        if (policyManager.isAdminActive(admin)) {
            policyManager.removeActiveAdmin(admin);
            // Removal finishes in the background, so isAdminActive() may still be true here.
            showState(false);
            return;
        }
        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        getString(R.string.admin_explanation));
        try {
            startActivityForResult(intent, REQUEST_ENABLE_ADMIN);
        } catch (ActivityNotFoundException | SecurityException e) {
            toast(R.string.permission_failed);
        }
    }

    private void confirmErase() {
        // Never let an automated UI test wipe a device.
        if (ActivityManager.isUserAMonkey()) {
            return;
        }
        boolean includeSd = eraseSd.isChecked();
        String message = getString(includeSd ? R.string.confirm_body_sd : R.string.confirm_body);
        if (!getSystemService(UserManager.class).isSystemUser()) {
            message += "\n\n" + getString(R.string.confirm_secondary);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_title)
                .setMessage(message)
                .setNegativeButton(R.string.confirm_no, null)
                .setPositiveButton(R.string.confirm_yes, (dialog, which) -> erase(includeSd))
                .show();
    }

    private void erase(boolean includeSd) {
        int flags = includeSd ? DevicePolicyManager.WIPE_EXTERNAL_STORAGE : 0;
        eraseButton.setEnabled(false);
        toast(R.string.erasing);
        // Erasing an SD card can block for a while, so keep it off the UI thread.
        new Thread(() -> {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                        && policyManager.isDeviceOwnerApp(getPackageName())) {
                    policyManager.wipeDevice(flags);
                } else {
                    policyManager.wipeData(flags);
                }
                // Android only logs it if the reset cannot be handed to recovery; nothing is
                // thrown. If we are still running after a grace period, the reset failed.
                eraseButton.postDelayed(
                        () -> showEraseFailure(getString(R.string.erase_failed_no_restart)),
                        RESTART_GRACE_MS);
            } catch (RuntimeException e) {
                String reason = e.getMessage() != null
                        ? e.getMessage() : e.getClass().getSimpleName();
                runOnUiThread(() -> showEraseFailure(reason));
            }
        }, "erase").start();
    }

    private void showEraseFailure(String reason) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        refresh();
        new AlertDialog.Builder(this)
                .setTitle(R.string.erase_failed_title)
                .setMessage(getString(R.string.erase_failed_body, reason))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void openScreen(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            toast(R.string.screen_unavailable);
        }
    }

    private void toast(int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
