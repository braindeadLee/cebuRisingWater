package com.risingwaters.view.dialogue;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;

/** Reads named dialogue sections used by the tutorial and the first three missions. */
public final class DialogueScript {
    private final ObjectMap<String, Array<String>> sections = new ObjectMap<>();

    public DialogueScript(String source) {
        String currentSection = null;
        for (String rawLine : source.split("\\r?\\n")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                currentSection = line.substring(1, line.length() - 1).trim();
                if (currentSection.isEmpty()) throw new IllegalArgumentException("Dialogue section name is empty");
                if (!sections.containsKey(currentSection)) sections.put(currentSection, new Array<String>());
                continue;
            }
            if (currentSection == null || line.indexOf('|') <= 0) {
                throw new IllegalArgumentException("Dialogue lines must follow a [section] header and use SPEAKER|text: " + line);
            }
            sections.get(currentSection).add(line);
        }
    }

    public String[] getSection(String sectionName) {
        Array<String> lines = sections.get(sectionName);
        return lines == null ? new String[0] : lines.toArray(String.class);
    }
}
