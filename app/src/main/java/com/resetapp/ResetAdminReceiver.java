package com.resetapp;

import android.app.admin.DeviceAdminReceiver;

/** Exists so Android can grant this app the "erase all data" device-admin policy. */
public class ResetAdminReceiver extends DeviceAdminReceiver {
}
