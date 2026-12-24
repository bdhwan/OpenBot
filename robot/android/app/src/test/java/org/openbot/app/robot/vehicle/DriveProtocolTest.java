package org.openbot.app.robot.vehicle;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DriveProtocolTest {

  @Test
  public void clampUnit_limitsRange() {
    assertEquals(-1.0f, DriveProtocol.clampUnit(-2.0f), 0.0001f);
    assertEquals(1.0f, DriveProtocol.clampUnit(2.0f), 0.0001f);
    assertEquals(0.25f, DriveProtocol.clampUnit(0.25f), 0.0001f);
  }

  @Test
  public void differentialToMecanum_forwardAndTurn() {
    float[] forward = DriveProtocol.differentialToMecanum(1.0f, 1.0f, false);
    assertArrayEquals(new float[] {1.0f, 0.0f, 0.0f}, forward, 0.0001f);

    float[] turnRight = DriveProtocol.differentialToMecanum(-1.0f, 1.0f, false);
    assertArrayEquals(new float[] {0.0f, 0.0f, 1.0f}, turnRight, 0.0001f);
  }

  @Test
  public void differentialToMecanum_yawInvertFlipsWz() {
    float[] normal = DriveProtocol.differentialToMecanum(-1.0f, 1.0f, false);
    float[] inverted = DriveProtocol.differentialToMecanum(-1.0f, 1.0f, true);
    assertEquals(-normal[2], inverted[2], 0.0001f);
  }

  @Test
  public void motorIntsToMecanum_normalizes255() {
    float[] cmd = DriveProtocol.motorIntsToMecanum(255, 255, false);
    assertArrayEquals(new float[] {1.0f, 0.0f, 0.0f}, cmd, 0.0001f);
  }

  @Test
  public void formatDriveCommand_asciiProtocol() {
    assertEquals("V 0.500 0.000 -0.250\n", DriveProtocol.formatDriveCommand(0.5f, 0f, -0.25f));
    assertEquals(DriveProtocol.STOP_COMMAND, "S\n");
    assertEquals(DriveProtocol.STATUS_COMMAND, "?\n");
  }

  @Test
  public void formatDriveFromMotors_matchesMotorMapping() {
    String line = DriveProtocol.formatDriveFromMotors(128, 128, false);
    assertEquals("V 0.502 0.000 0.000\n", line);
  }

  @Test
  public void isStopCommand() {
    assertTrue(DriveProtocol.isStopCommand(0, 0));
    assertFalse(DriveProtocol.isStopCommand(1, 0));
  }
}