package com.skeletonarmy.marrow.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class SettingsTest extends SettingsTestSupport {
    private enum Mode {
        FIRST,
        SECOND
    }

    @Test
    public void missingKeyReturnsDefault() {
        assertEquals("fallback", Settings.get("missing", String.class, "fallback"));
        assertNull(Settings.getRaw("missing", null));
        assertFalse(settingsFile.exists());
    }

    @Test
    public void keysAreCaseInsensitiveAndCanBeOverwritten() {
        Settings.set("Speed", 10);
        assertEquals(Integer.valueOf(10), Settings.get("SPEED", Integer.class, 0));
        Settings.set("speed", 20);
        assertEquals(Integer.valueOf(20), Settings.get("Speed", Integer.class, 0));
    }

    @Test
    public void persistentValuesSurviveReload() throws Exception {
        Settings.set("speed", 10);
        Settings.set("enabled", true);
        Settings.set("gain", 1.25);
        Settings.set("name", "robot");
        assertTrue(settingsFile.isFile());

        resetMemory();

        assertEquals(Integer.valueOf(10), Settings.get("speed", Integer.class, 0));
        assertTrue(Settings.get("enabled", Boolean.class, false));
        assertEquals(1.25, Settings.get("gain", Double.class, 0.0), 0.0);
        assertEquals("robot", Settings.get("name", String.class, ""));
    }

    @Test
    public void enumsAreStoredByNameAndRestored() throws Exception {
        Settings.set("mode", Mode.SECOND);
        assertEquals("SECOND", Settings.get("mode", String.class, ""));
        assertEquals(Mode.SECOND, Settings.get("mode", Mode.class, Mode.FIRST));

        resetMemory();

        assertEquals(Mode.SECOND, Settings.get("mode", Mode.class, Mode.FIRST));
    }

    @Test
    public void invalidEnumNameReturnsDefault() {
        Settings.set("mode", "unknown");
        assertEquals(Mode.FIRST, Settings.get("mode", Mode.class, Mode.FIRST));
    }

    @Test
    public void nullValueReturnsDefault() {
        Settings.set("name", null);
        assertEquals("fallback", Settings.get("name", String.class, "fallback"));
    }

    @Test
    public void sessionOnlyValuesAreNotWrittenToDiskEvenAfterSave() throws Exception {
        Settings.set("temporary", 42, false);
        assertEquals(Integer.valueOf(42), Settings.get("temporary", Integer.class, 0));
        assertFalse(settingsFile.exists());
        Settings.save();
        assertTrue(settingsFile.isFile());

        resetMemory();

        assertEquals(Integer.valueOf(0), Settings.get("temporary", Integer.class, 0));
    }

    @Test
    public void sessionValueOverridesPersistentValueWithoutReplacingIt() throws Exception {
        Settings.set("speed", 10);
        Settings.set("SPEED", 20, false);
        assertEquals(Integer.valueOf(20), Settings.get("speed", Integer.class, 0));
        Settings.save();

        resetMemory();

        assertEquals(Integer.valueOf(10), Settings.get("speed", Integer.class, 0));
    }

    @Test
    public void persistentWritePreservesPreviouslySavedKeys() throws Exception {
        Settings.set("first", 1);
        resetMemory();
        Settings.set("second", 2);
        resetMemory();

        assertEquals(Integer.valueOf(1), Settings.get("first", Integer.class, 0));
        assertEquals(Integer.valueOf(2), Settings.get("second", Integer.class, 0));
    }

    @Test
    public void clearRemovesPersistentAndSessionValues() throws Exception {
        Settings.set("persistent", 1);
        Settings.set("session", 2, false);
        Settings.clear();
        assertNull(Settings.getRaw("persistent", null));
        assertNull(Settings.getRaw("session", null));

        resetMemory();

        assertNull(Settings.getRaw("persistent", null));
        assertNull(Settings.getRaw("session", null));
    }

    @Test
    public void incompatibleTypeReturnsDefault() {
        Settings.set("speed", "fast");
        int speed = Settings.get("speed", Integer.class, 0);
        assertEquals(0, speed);
    }

    @Test
    @SuppressWarnings("deprecation")
    public void deprecatedGetInfersTypeAndConvertsNumbers() {
        Settings.set("speed", 10L);
        Settings.set("whole", 2.0);
        Settings.set("fraction", 1.5);
        Settings.set("count", 7);
        Settings.set("name", "robot");
        Settings.set("enabled", true);

        assertEquals(Integer.valueOf(10), Settings.get("speed", 0));
        assertEquals(Integer.valueOf(2), Settings.get("whole", 0));
        assertEquals(Integer.valueOf(0), Settings.get("fraction", 0));
        assertEquals(Long.valueOf(7L), Settings.get("count", 0L));
        assertEquals(7.0, Settings.get("count", 0.0), 0.0);
        assertEquals(7.0f, Settings.get("count", 0.0f), 0.0f);
        assertEquals("robot", Settings.get("name", ""));
        assertTrue(Settings.get("enabled", false));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void deprecatedGetReturnsDefaultOnMismatch() {
        Settings.set("speed", "fast");
        int speed = Settings.get("speed", 0);
        assertEquals(0, speed);
    }

    @Test
    @SuppressWarnings("deprecation")
    public void deprecatedGetResolvesEnumsIncludingConstantSubclasses() {
        Settings.set("mode", Mode.SECOND);
        assertEquals(Mode.SECOND, Settings.get("mode", Mode.FIRST));

        Settings.set("mode", "INVALID");
        assertEquals(Mode.FIRST, Settings.get("mode", Mode.FIRST));

        Settings.set("fancy", FancyMode.BETA);
        assertEquals(FancyMode.BETA, Settings.get("fancy", FancyMode.ALPHA));
    }

    @Test
    public void getRawReturnsStoredValueWithoutRuntimeTypeCheck() {
        Settings.set("speed", "fast");
        Settings.set("count", 42);
        Settings.set("count", 99, false);

        assertNull(Settings.getRaw("missing", null));
        assertEquals("fast", Settings.getRaw("speed", null));
        Object rawMismatch = Settings.getRaw("speed", 0);
        assertEquals("fast", rawMismatch);
        assertEquals(Integer.valueOf(99), Settings.getRaw("count", null));
    }

    @Test
    public void getRawResolvesStandardEnumsAndFallsBackOnInvalidOrSubclassEnums() {
        Settings.set("mode", Mode.SECOND);
        assertEquals(Mode.SECOND, Settings.getRaw("mode", Mode.FIRST));

        Settings.set("mode", "INVALID");
        assertEquals(Mode.FIRST, Settings.getRaw("mode", Mode.FIRST));

        // getRaw uses defaultValue.getClass() instead of getDeclaringClass(),
        // so constant-specific enum subclasses fall back to defaultValue.
        Settings.set("fancy", FancyMode.BETA);
        assertEquals(FancyMode.ALPHA, Settings.getRaw("fancy", FancyMode.ALPHA));
    }

    private enum FancyMode {
        ALPHA {},
        BETA {}
    }
}
