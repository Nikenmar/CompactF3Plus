package net.nikenmar.compactf3plus.checks;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Fails unless every mixin target exists, exactly, in one Minecraft version.
 * <p>
 * A mixin names its target method by string, so the compiler never sees it, and a renamed
 * or re-typed method only shows up as a crash at startup. Here each {@code @Inject}
 * method (which must be given as name plus full descriptor) and each {@code @Accessor}
 * field is looked up in the version's own classes.
 */
public abstract class MixinTargets extends DefaultTask {

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getMixinClasses();

    /** Where the Minecraft classes of the version being checked come from. */
    @Classpath
    public abstract ConfigurableFileCollection getMinecraft();

    @Input
    public abstract Property<String> getWhat();

    @TaskAction
    public void check() {
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (ClassNode mixin : mixinClasses()) {
            AnnotationNode mixinAnnotation = find(mixin.visibleAnnotations, mixin.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
            if (mixinAnnotation == null)
                continue;
            for (Object targetType : (List<?>) value(mixinAnnotation, "value")) {
                String target = ((Type) targetType).getInternalName();
                ClassNode targetClass = load(target);
                if (targetClass == null) {
                    problems.add(mixin.name + ": target class " + target + " not found");
                    continue;
                }
                for (MethodNode method : mixin.methods) {
                    AnnotationNode inject = find(method.visibleAnnotations, method.invisibleAnnotations,
                            "Lorg/spongepowered/asm/mixin/injection/Inject;");
                    if (inject != null) {
                        List<?> selectors = (List<?>) value(inject, "method");
                        // The gizmo hook explicitly allows exactly one of two versioned descriptors.
                        boolean alternatives = selectors.size() > 1 && Integer.valueOf(1).equals(value(inject, "require"))
                                && Integer.valueOf(1).equals(value(inject, "allow"));
                        int matches = 0;
                        for (Object selector : selectors) {
                            String problem = checkMethod(targetClass, (String) selector);
                            if (problem == null)
                                matches++;
                            else if (!alternatives || !selector.toString().contains("("))
                                problems.add(mixin.name + "." + method.name + ": " + problem);
                        }
                        if (alternatives && matches != 1)
                            problems.add(mixin.name + "." + method.name + ": expected one match for " + selectors
                                    + ", found " + matches);
                        checked += matches;
                    }
                    AnnotationNode accessor = find(method.visibleAnnotations, method.invisibleAnnotations,
                            "Lorg/spongepowered/asm/mixin/gen/Accessor;");
                    if (accessor != null) {
                        checked++;
                        String field = (String) value(accessor, "value");
                        String type = Type.getReturnType(method.desc).getDescriptor();
                        boolean found = targetClass.fields.stream()
                                .anyMatch((FieldNode f) -> f.name.equals(field) && f.desc.equals(type));
                        if (!found)
                            problems.add(mixin.name + "." + method.name + ": no field " + field + " " + type + " in " + target);
                    }
                }
            }
        }
        // A check that looked at nothing must not pass.
        if (checked == 0)
            problems.add("no mixin targets found to check in " + getMixinClasses().get());
        if (!problems.isEmpty())
            throw new GradleException(getWhat().get() + ": mixin targets missing:\n  " + String.join("\n  ", problems));
        getLogger().lifecycle("{}: {} mixin targets found", getWhat().get(), checked);
    }

    // "name(desc)ret" must match one method exactly. A bare name is refused: it would not
    // say which overload, and could silently start matching a different one.
    private static String checkMethod(ClassNode target, String selector) {
        int paren = selector.indexOf('(');
        if (paren < 0)
            return "selector \"" + selector + "\" has no descriptor; give the full one";
        String name = selector.substring(0, paren);
        String desc = selector.substring(paren);
        for (MethodNode m : target.methods) {
            if (m.name.equals(name) && m.desc.equals(desc))
                return null;
        }
        return "no method " + selector + " in " + target.name;
    }

    private List<ClassNode> mixinClasses() {
        Path root = getMixinClasses().get().getAsFile().toPath();
        List<ClassNode> nodes = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList())
                nodes.add(node(Files.readAllBytes(file)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return nodes;
    }

    private ClassNode load(String internalName) {
        String entryName = internalName + ".class";
        for (File file : getMinecraft()) {
            try {
                if (file.isDirectory()) {
                    Path path = file.toPath().resolve(entryName);
                    if (Files.exists(path))
                        return node(Files.readAllBytes(path));
                } else if (file.getName().endsWith(".jar")) {
                    try (ZipFile zip = new ZipFile(file)) {
                        ZipEntry entry = zip.getEntry(entryName);
                        if (entry != null) {
                            try (InputStream in = zip.getInputStream(entry)) {
                                return node(in.readAllBytes());
                            }
                        }
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return null;
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }

    // Mixin keeps @Mixin out of the runtime-visible annotations but not @Inject or @Accessor.
    private static AnnotationNode find(List<AnnotationNode> visible, List<AnnotationNode> invisible, String desc) {
        for (List<AnnotationNode> annotations : java.util.Arrays.asList(visible, invisible)) {
            if (annotations == null)
                continue;
            for (AnnotationNode a : annotations) {
                if (a.desc.equals(desc))
                    return a;
            }
        }
        return null;
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values == null)
            return null;
        for (int i = 0; i < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i)))
                return annotation.values.get(i + 1);
        }
        return null;
    }
}
