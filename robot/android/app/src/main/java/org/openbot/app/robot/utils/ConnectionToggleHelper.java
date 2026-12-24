package org.openbot.app.robot.utils;

import android.widget.CheckBox;
import androidx.lifecycle.LifecycleOwner;
import androidx.navigation.NavController;
import org.openbot.app.robot.R;
import org.openbot.app.robot.main.MainViewModel;
import org.openbot.app.robot.vehicle.Vehicle;

/** Binds USB / BLE / TCP connection indicator checkboxes on control fragments. */
public final class ConnectionToggleHelper {

  private ConnectionToggleHelper() {}

  public static void bind(
      LifecycleOwner owner,
      Vehicle vehicle,
      MainViewModel viewModel,
      CheckBox usbToggle,
      CheckBox bleToggle,
      NavController navController) {
    if (vehicle == null || usbToggle == null || bleToggle == null) {
      return;
    }
    String connectionType = vehicle.getConnectionType();
    if (Constants.CONNECTION_USB.equals(connectionType)) {
      usbToggle.setVisibility(android.view.View.VISIBLE);
      usbToggle.setButtonDrawable(
          androidx.core.content.ContextCompat.getDrawable(usbToggle.getContext(), R.drawable.usb_toggle));
      bleToggle.setVisibility(android.view.View.GONE);
      if (viewModel != null && owner != null) {
        viewModel
            .getUsbStatus()
            .observe(
                owner,
                status -> {
                  if (status != null) {
                    usbToggle.setChecked(status);
                  }
                });
      }
      usbToggle.setChecked(vehicle.isUsbConnected());
      usbToggle.setOnClickListener(
          v -> {
            usbToggle.setChecked(vehicle.isUsbConnected());
            if (navController != null) {
              navController.navigate(R.id.open_usb_fragment);
            }
          });
    } else if (Constants.CONNECTION_BLUETOOTH.equals(connectionType)) {
      bleToggle.setVisibility(android.view.View.VISIBLE);
      usbToggle.setVisibility(android.view.View.GONE);
      usbToggle.setOnClickListener(null);
      bleToggle.setChecked(vehicle.bleConnected());
      bleToggle.setOnClickListener(
          v -> {
            bleToggle.setChecked(vehicle.bleConnected());
            if (navController != null) {
              navController.navigate(R.id.open_bluetooth_fragment);
            }
          });
    } else if (Constants.CONNECTION_TCP_BRIDGE.equals(connectionType)) {
      usbToggle.setVisibility(android.view.View.VISIBLE);
      usbToggle.setButtonDrawable(
          androidx.core.content.ContextCompat.getDrawable(usbToggle.getContext(), R.drawable.tcp_toggle));
      bleToggle.setVisibility(android.view.View.GONE);
      if (viewModel != null && owner != null) {
        viewModel
            .getTcpStatus()
            .observe(
                owner,
                status -> {
                  if (status != null) {
                    usbToggle.setChecked(status);
                  }
                });
      }
      usbToggle.setChecked(vehicle.isTcpConnected());
      usbToggle.setOnClickListener(
          v -> {
            usbToggle.setChecked(vehicle.isTcpConnected());
            if (navController != null) {
              navController.navigate(R.id.settingsFragment);
            }
          });
    }
  }
}