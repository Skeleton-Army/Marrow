package com.skeletonarmy.marrow.internal;

import android.os.Environment;
import androidx.annotation.NonNull;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import com.qualcomm.robotcore.util.RobotLog;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.io.FileUtils;

/**
 * Handles JSON files I/O.
 *
 * <p><b>Internal API - Not Documented:</b> This class is public for
 * internal framework use. No formal documentation is provided
 * beyond these Javadoc comments. Contact the team in case you need support.
 *
 * <p><b>Warning:</b> Subject to change without notice.
 */
public class JsonHandler {
    public static final File MARROW_FOLDER = new File(Environment.getExternalStorageDirectory(), "FIRST/marrow");
    private final ObjectMapper mapper;
    private final String fileName;

    public JsonHandler(String fileName) {
        this.mapper = new ObjectMapper();
        this.fileName = fileName;

        // Pretty print for human-readable JSON
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        // Ignore unknown fields to prevent crashes when loading objects with extra or read-only properties
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        // Allow Jackson to serialize the type into the JSON
        PolymorphicTypeValidator ptv = BasicPolymorphicTypeValidator.builder()
                .allowIfBaseType(Object.class)
                .build();

        mapper.activateDefaultTyping(ptv, ObjectMapper.DefaultTyping.NON_FINAL);
    }

    private File getFile() {
        return new File(new File(Environment.getExternalStorageDirectory(), "FIRST/marrow"), fileName);
    }

    /**
     * Save data to the Json file
     *
     * @param data the data to save
     * @return if save was successful
     */
    public boolean save(Map<String, Object> data) {
        File file = getFile();
        File parent = Objects.requireNonNull(file.getParentFile());
        if (!parent.exists() && !parent.mkdirs()) {
            RobotLog.addGlobalWarningMessage(
                    "[Marrow] Error: Unable to create directory %s\n"
                            + "[Marrow] Error: please try to create the directory manually",
                    file.getParent());
            return false;
        }

        try {
            mapper.writeValue(file, data);
            return true;
        } catch (Exception e) {
            RobotLog.addGlobalWarningMessage(
                    "[Marrow] Error: Unable to save file %s | Exception: %s", file.getAbsolutePath(), e.getMessage());

            return false;
        }
    }

    @NonNull
    public Map<String, Object> load() {
        File file = getFile();
        if (!file.exists()) {
            return new HashMap<>();
        }

        try {
            Map<String, Object> raw = mapper.readValue(file, new TypeReference<Map<String, Object>>() {});
            if (raw == null) {
                return new HashMap<>();
            }

            return raw;
        } catch (IOException e) {
            RobotLog.addGlobalWarningMessage(
                    "[Marrow] Error: Unable to load file %s | Exception: %s", file.getAbsolutePath(), e.getMessage());

            return new HashMap<>();
        }
    }

    public boolean deleteFile() {
        return FileUtils.deleteQuietly(getFile());
    }

    public JsonNodeType getNodeType(String key) {
        File file = getFile();
        if (!file.exists()) {
            return JsonNodeType.MISSING;
        }

        try {
            JsonNode node = mapper.readTree(file).get(key.toLowerCase());
            if (node == null) {
                return JsonNodeType.MISSING;
            }

            return node.getNodeType();
        } catch (IOException e) {
            return JsonNodeType.MISSING;
        }
    }
}
