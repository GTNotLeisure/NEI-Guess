package com.asdflj.nech.utils.matching;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.vfyjxf.phonin.PhoneticSpec;
import dev.vfyjxf.phonin.dict.CharEntry;
import dev.vfyjxf.phonin.dict.CharTable;
import dev.vfyjxf.phonin.dict.Reading;
import dev.vfyjxf.phonin.util.Resources;

public class MandarinDictionary {

    private static final int EXPECTED_CHARACTERS = 45000;
    private static final int EXPECTED_READINGS = 2048;

    private MandarinDictionary() {}

    public static CharTable load() {
        PhoneticSpec spec = PhoneticSpec.MANDARIN;
        CharTable.Builder table = CharTable.builder(EXPECTED_CHARACTERS);
        Map<String, Reading> readings = new HashMap<>(EXPECTED_READINGS);
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(
                Resources.open(MandarinDictionary.class, spec.defaultCharResource()),
                StandardCharsets.UTF_8))) {
            List<Reading> sounds = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                // Only the character and normalized readings are needed from the PhonIn TSV.
                int character = line.indexOf('\t') + 1;
                int display = line.indexOf('\t', character) + 1;
                int start = line.indexOf('\t', display) + 1;
                int end = line.indexOf('\t', start);
                sounds.clear();
                while (start < end) {
                    int stop = start;
                    while (stop < end && line.charAt(stop) != ',') stop++;
                    sounds.add(readings.computeIfAbsent(line.substring(start, stop), key -> Reading.of(spec, key)));
                    start = stop + 1;
                }
                table.put(new CharEntry(line.codePointAt(character), sounds));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        // Apply element overrides before the table is hashed and frozen.
        element(table, '鿏', "mai4");
        element(table, '鿔', "ge1");
        element(table, '鿭', "ni3");
        element(table, '鿬', "tian2");
        element(table, '鿫', "ao4");
        element(table, '\ue900', "lu2");
        element(table, '\ue901', "du4");
        element(table, '\ue902', "xi3");
        element(table, '\ue903', "bo1");
        element(table, '\ue904', "hei1");
        element(table, '\ue906', "da2");
        element(table, '\ue907', "lun2");
        element(table, '\ue910', "fu1");
        element(table, '\ue912', "li4");
        return table.build();
    }

    private static void element(CharTable.Builder table, char glyph, String sound) {
        table.put(new CharEntry(glyph, List.of(Reading.of(PhoneticSpec.MANDARIN, sound))));
    }
}
