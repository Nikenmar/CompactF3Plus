package net.nikenmar.compactf3plus.checks;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Fails unless two compilations of the same sources produced byte-identical classes.
 * <p>
 * The release jar carries one copy of the shared code, compiled against one Minecraft
 * version. Compiling the same sources against another supported version and getting the
 * very same bytes proves the copy is right for that version too: every method it calls
 * exists there with the same signature, the same overloads are chosen, the same abstract
 * methods are implemented, and no inlined constant (key codes, mouse buttons) differs.
 */
public abstract class SameBytecode extends DefaultTask {

    /** Classes as shipped: one or more class directories. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getShipped();

    /** The same sources compiled against the version being checked. */
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getRecompiled();

    /** Shown in the failure, e.g. "common on Minecraft 26.1.1". */
    @Input
    public abstract Property<String> getWhat();

    @TaskAction
    public void check() {
        TreeMap<String, Path> shipped = new TreeMap<>();
        for (File dir : getShipped()) {
            if (!dir.isDirectory())
                continue;
            Path root = dir.toPath();
            for (String name : classes(root)) {
                if (shipped.put(name, root.resolve(name)) != null)
                    throw new GradleException(name + " is shipped twice");
            }
        }
        Path recompiled = getRecompiled().get().getAsFile().toPath();
        TreeSet<String> names = new TreeSet<>(shipped.keySet());
        names.addAll(classes(recompiled));
        List<String> problems = new ArrayList<>();
        for (String name : names) {
            Path a = shipped.get(name);
            Path b = recompiled.resolve(name);
            if (a == null)
                problems.add(name + ": only in the recompiled classes");
            else if (!Files.exists(b))
                problems.add(name + ": only in the shipped classes");
            else if (!Arrays.equals(read(a), read(b)))
                problems.add(name + ": bytecode differs");
        }
        if (!problems.isEmpty()) {
            throw new GradleException(getWhat().get() + " does not compile to the shipped bytecode. "
                    + "Move what differs into the compat layer:\n  " + String.join("\n  ", problems));
        }
        getLogger().lifecycle("{}: {} classes identical", getWhat().get(), names.size());
    }

    private static List<String> classes(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(p -> p.toString().endsWith(".class"))
                    .map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] read(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
