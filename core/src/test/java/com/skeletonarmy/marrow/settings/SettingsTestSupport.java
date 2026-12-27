package com.skeletonarmy.marrow.settings;

import android.os.Environment;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Map;
import org.junit.After;
import org.junit.Before;

/** Isolates the static cache and the settings file in Robolectric's virtual external storage. */
public abstract class SettingsTestSupport {
    protected File settingsFile;

    @Before
    public void isolateSettings() throws Exception {
        settingsFile = new File(Environment.getExternalStorageDirectory(), "FIRST/marrow/settings.json");
        resetMemory();
        deleteSettingsFile();
    }

    @After
    public void cleanSettings() throws Exception {
        resetMemory();
        deleteSettingsFile();
    }

    protected void resetMemory() throws ReflectiveOperationException {
        for (String name : new String[] {"savedData", "sessionData"}) {
            Field field = Settings.class.getDeclaredField(name);
            field.setAccessible(true);
            ((Map<?, ?>) field.get(null)).clear();
        }
        Field loaded = Settings.class.getDeclaredField("loaded");
        loaded.setAccessible(true);
        loaded.setBoolean(null, false);
    }

    private void deleteSettingsFile() throws IOException {
        if (settingsFile != null) Files.deleteIfExists(settingsFile.toPath());
    }
}
