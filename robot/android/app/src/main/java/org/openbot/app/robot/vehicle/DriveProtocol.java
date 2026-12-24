package org.openbot.app.robot.vehicle;

import java.util.Locale;

/** ASCII line protocol for {@code drive_server.py} on the Raspberry Pi bridge. */
public final class DriveProtocol {

  public static final String STOP_COMMAND = "S\n";
  public static final String STATUS_COMMAND = "?\n";

  private DriveProtocol() {}

  public static float clampUnit(float value) {
    return Math.max(-1.0f, Math.min(1.0f, value));
  }

  public static float[] differentialToMecanum(float left, float right, boolean yawInvert) {
    float vx = clampUnit((left + right) / 2.0f);
    float vy = 0.0f;
    float wz = clampUnit((right - left) / 2.0f);
    if (yawInvert) {
      wz = -wz;
    }
    return new float[] {vx, vy, wz};
  }

  public static float[] motorIntsToMecanum(int left, int right, boolean yawInvert) {
    return differentialToMecanum(left / 255.0f, right / 255.0f, yawInvert);
  }

  public static String formatDriveCommand(float vx, float vy, float wz) {
    return String.format(
        Locale.US,
        "V %s %s %s\n",
        formatComponent(clampUnit(vx)),
        formatComponent(clampUnit(vy)),
        formatComponent(clampUnit(wz)));
  }

  public static String formatDriveFromMotors(int left, int right, boolean yawInvert) {
    float[] cmd = motorIntsToMecanum(left, right, yawInvert);
    return formatDriveCommand(cmd[0], cmd[1], cmd[2]);
  }

  public static boolean isStopCommand(int left, int right) {
    return left == 0 && right == 0;
  }

  private static String formatComponent(float value) {
    return String.format(Locale.US, "%.3f", clampUnit(value));
  }
}