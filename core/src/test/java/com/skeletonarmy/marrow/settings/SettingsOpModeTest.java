package com.skeletonarmy.marrow.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.qualcomm.robotcore.hardware.Gamepad;
import com.skeletonarmy.marrow.internal.GamepadInput;
import com.skeletonarmy.marrow.prompts.BooleanPrompt;
import java.util.function.Consumer;
import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class SettingsOpModeTest extends SettingsTestSupport {
    private static final String RESET = "FACTORY RESET (CLEARS ALL SETTINGS)";
    private TestOpMode opMode;

    private static class TestOpMode extends SettingsOpMode {
        int definitions;

        @Override
        public void defineSettings() {
            definitions++;
            add("Enabled", "Enabled", new BooleanPrompt("Enable?", false));
            add("Other", "Other", new BooleanPrompt("Other?", false));
        }
    }

    @Before
    public void createOpMode() {
        opMode = new TestOpMode();
        opMode.telemetry = mock(Telemetry.class);
        opMode.gamepad1 = new Gamepad();
        opMode.gamepad2 = new Gamepad();
        // Start with a released frame so justPressed has a previous state.
        GamepadInput.update(opMode.gamepad1, opMode.gamepad2);
        opMode.init();
    }

    @Test
    public void initDefinesSettingsAndDisplaysInstructions() {
        assertEquals(1, opMode.definitions);
        verify(opMode.telemetry, atLeastOnce()).addLine("Press START to enter the menu.");
        verify(opMode.telemetry).update();
    }

    @Test
    public void rejectsEmptyKey() {
        assertThrows(IllegalArgumentException.class, () -> opMode.add("", "Empty", new BooleanPrompt("Empty?", false)));
    }

    @Test
    public void rejectsDuplicateKeyIgnoringCase() {
        assertThrows(
                IllegalArgumentException.class,
                () -> opMode.add("ENABLED", "Duplicate", new BooleanPrompt("Duplicate?", false)));
    }

    @Test
    public void menuDisplaysSavedAndMissingValues() {
        Settings.set("enabled", true);
        opMode.loop();
        verify(opMode.telemetry, atLeastOnce()).addLine("Enabled: true <");
        verify(opMode.telemetry, atLeastOnce()).addLine("Other: N/A");
        verify(opMode.telemetry, atLeastOnce()).addLine(RESET);
    }

    @Test
    public void menuWrapsUpAndDown() {
        press(g -> g.dpad_up = true);
        verify(opMode.telemetry, atLeastOnce()).addLine(RESET + " <");
        clearInvocations(opMode.telemetry);
        press(g -> g.dpad_down = true);
        verify(opMode.telemetry, atLeastOnce()).addLine("Enabled: N/A <");
    }

    @Test
    public void holdingDownMovesOnlyOnce() {
        opMode.gamepad1.dpad_down = true;
        opMode.loop();
        opMode.loop();
        clearInvocations(opMode.telemetry);
        opMode.loop();
        verify(opMode.telemetry, atLeastOnce()).addLine("Other: N/A <");
    }

    @Test
    public void selectingSettingAndConfirmingPersistsValue() throws Exception {
        press(g -> g.a = true); // Open prompt.
        press(g -> g.dpad_right = true); // Select YES.
        press(g -> g.a = true); // Answer; released frame completes Prompter.
        assertEquals(Boolean.TRUE, Settings.getRaw("enabled", null));
        assertTrue(settingsFile.isFile());
        resetMemory();
        assertEquals(Boolean.TRUE, Settings.getRaw("ENABLED", null));
        createOpMode();
        opMode.loop();
        verify(opMode.telemetry, atLeastOnce()).addLine("Enabled: true <");
    }

    @Test
    public void confirmingDefaultFalseOverwritesSavedTrue() throws Exception {
        Settings.set("enabled", true);
        Settings.set("other", true);
        press(g -> g.a = true);
        press(g -> g.a = true); // Confirm the prompt's default NO.
        opMode.stop();
        resetMemory();
        assertEquals(Boolean.FALSE, Settings.getRaw("enabled", null));
        assertEquals(Boolean.TRUE, Settings.getRaw("other", null));
        createOpMode();
        opMode.loop();
        verify(opMode.telemetry, atLeastOnce()).addLine("Enabled: false <");
    }

    @Test
    public void editingTwoSettingsPreservesBothAcrossRestart() throws Exception {
        press(g -> g.a = true);
        press(g -> g.dpad_right = true);
        press(g -> g.a = true);
        press(g -> g.dpad_down = true);
        press(g -> g.a = true);
        press(g -> g.a = true); // Save false, not a missing value.
        opMode.stop();
        resetMemory();
        assertEquals(Boolean.TRUE, Settings.getRaw("enabled", null));
        assertEquals(Boolean.FALSE, Settings.getRaw("other", null));
        createOpMode();
        opMode.loop();
        verify(opMode.telemetry, atLeastOnce()).addLine("Enabled: true <");
        verify(opMode.telemetry, atLeastOnce()).addLine("Other: false");
    }

    @Test
    public void stoppingWithUnconfirmedPromptDoesNotSaveAnswer() throws Exception {
        Settings.set("enabled", false);
        press(g -> g.a = true);
        press(g -> g.dpad_right = true);
        opMode.stop();
        resetMemory();
        assertEquals(Boolean.FALSE, Settings.getRaw("enabled", null));
    }

    @Test
    public void cancelPromptLeavesSettingUnchanged() throws Exception {
        Settings.set("enabled", false);
        press(g -> g.a = true);
        press(g -> g.dpad_right = true);
        press(g -> g.b = true);
        assertFalse(Settings.get("enabled", Boolean.class, true));
        opMode.stop();
        resetMemory();
        assertEquals(Boolean.FALSE, Settings.getRaw("enabled", null));
        opMode.loop();
        verify(opMode.telemetry, atLeastOnce()).addLine("Enabled: false <");
    }

    @Test
    public void factoryResetDefaultsToNo() throws Exception {
        Settings.set("enabled", true);
        press(g -> g.dpad_up = true);
        press(g -> g.a = true);
        press(g -> g.a = true);
        assertTrue(Settings.get("enabled", Boolean.class, false));
        opMode.stop();
        resetMemory();
        assertEquals(Boolean.TRUE, Settings.getRaw("enabled", null));
    }

    @Test
    public void confirmedFactoryResetClearsAllSettings() throws Exception {
        Settings.set("enabled", true);
        Settings.set("unlisted", 1);
        Settings.set("session", 2, false);
        press(g -> g.dpad_up = true);
        press(g -> g.a = true);
        press(g -> g.dpad_right = true);
        press(g -> g.a = true);
        assertNull(Settings.getRaw("enabled", null));
        assertNull(Settings.getRaw("session", null));
        resetMemory();
        assertNull(Settings.getRaw("unlisted", null));
        opMode.loop();
    }

    @Test
    public void stopSavesPersistentSettingsButNotSessionData() throws Exception {
        Settings.set("session", 2, false);
        assertFalse(settingsFile.exists());
        opMode.stop();
        assertTrue(settingsFile.isFile());
        resetMemory();
        assertNull(Settings.getRaw("session", null));
    }

    private void press(Consumer<Gamepad> action) {
        action.accept(opMode.gamepad1);
        opMode.loop();
        opMode.gamepad1.a = false;
        opMode.gamepad1.b = false;
        opMode.gamepad1.dpad_up = false;
        opMode.gamepad1.dpad_down = false;
        opMode.gamepad1.dpad_right = false;
        opMode.loop();
    }
}
