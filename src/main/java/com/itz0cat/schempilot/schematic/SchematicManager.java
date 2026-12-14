package com.itz0cat.schempilot.schematic;

import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public class SchematicManager {
    private final Path schematicsDir;
    private final List<SchematicData> loadedSchematics = new ArrayList<>();
    private SchematicData selectedSchematic;

    public SchematicManager(Path gameDir) {
        this.schematicsDir = gameDir.resolve("schematics");
    }

    public Path getSchematicsDir() {
        return schematicsDir;
    }

    public List<Path> listAvailableFiles() {
        if (!Files.isDirectory(schematicsDir)) {
            return Collections.emptyList();
        }
        try (Stream<Path> stream = Files.list(schematicsDir)) {
            return stream
                .filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".litematic"))
                .sorted()
                .toList();
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    public SchematicData loadFile(Path file, BlockPos origin) throws IOException {
        SchematicData data = LitematicParser.parse(file, origin);
        loadedSchematics.add(data);
        return data;
    }

    public void unloadAll() {
        loadedSchematics.clear();
        selectedSchematic = null;
    }

    public List<SchematicData> getLoadedSchematics() {
        return Collections.unmodifiableList(loadedSchematics);
    }

    public SchematicData getSelectedSchematic() {
        return selectedSchematic;
    }

    public void setSelectedSchematic(SchematicData selectedSchematic) {
        this.selectedSchematic = selectedSchematic;
    }

    public void selectSingleFrom(List<SchematicData> candidates, int oneBasedIndex) {
        if (oneBasedIndex < 1 || oneBasedIndex > candidates.size()) {
            return;
        }
        this.selectedSchematic = candidates.get(oneBasedIndex - 1);
    }
}
