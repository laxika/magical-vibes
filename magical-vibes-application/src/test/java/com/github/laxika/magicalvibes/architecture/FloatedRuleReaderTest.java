package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.instruction.BranchInstruction;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.StoreInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.DirectMethodHandleDesc;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A static effect a resolution floats on a player ({@link GrantStaticEffectToPlayerEffect}) or on a permanent
 * ({@link ApplyRuleToPermanentEffect}) does something only if the rule it changes looks for floated copies beside the
 * battlefield's static abilities. One that nobody looks for does nothing, without an error. So each static effect a
 * card floats must have a reader: engine code that asks the floating effects for its class (or for an interface it
 * implements), directly or through a helper that takes the class or a test of the effect.
 *
 * <p>Reads the compiled classes with the JDK class-file API, since ArchUnit can't read this JDK's class files. Only the
 * cards whose classes name a wrapper are constructed.
 */
class FloatedRuleReaderTest {

    /** Floated effects found by something other than their class, with what finds them. */
    private static final Map<String, String> READ_ANOTHER_WAY = Map.of(
            "IncreaseSpellCostEffect", "CastingCostService's snapshot takes every float with a cost handler",
            "ReduceCastCostForMatchingSpellsEffect",
            "CastingCostService's snapshot takes every float with a cost handler",
            "TargetingRestrictionEffect", "floats as a GrantNonAbilityEffectEffect, which the layered pass applies");

    private static final String GAME_DATA = internalName(GameData.class);
    private static final String FLOATING = internalName(FloatingContinuousEffect.class);

    /** Marks a lambda's body, by its method's name, among the things handed to a method. */
    private static final String LAMBDA = "lambda body ";

    private record MethodKey(String owner, String name, String descriptor) {
    }

    /** What a method does that matters here: the classes it hands to each method, and how it reads floats itself. */
    private record MethodFacts(Map<MethodKey, Set<String>> classesHandedTo, Set<String> typesChecked,
                               boolean readsFloats) {
    }

    @Test
    @DisplayName("Every static effect a card floats on a player or a permanent is looked for among the floating effects")
    void everyFloatedRuleHasAReader() {
        Map<MethodKey, MethodFacts> methods = new HashMap<>();
        outputs(false).forEach(output -> eachClass(output, model -> collectFacts(model, methods)));
        Map<String, Set<String>> readers = readersByEffect(methods);

        Map<String, Set<String>> cardsByEffect = new TreeMap<>();
        outputs(true).forEach(output -> eachClass(output, model -> {
            if (namesClass(model, internalName(GrantStaticEffectToPlayerEffect.class))
                    || namesClass(model, internalName(ApplyRuleToPermanentEffect.class))) {
                construct(model).ifPresent(card -> floatedBy(card).forEach(floated -> cardsByEffect
                        .computeIfAbsent(floated.getClass().getName(), name -> new TreeSet<>())
                        .add(card.getClass().getSimpleName())));
            }
        }));
        assertThat(cardsByEffect).as("cards that float a static effect are found").hasSizeGreaterThan(30);
        assertThat(cardsByEffect).as("rules floated on a permanent are among them")
                .containsKey(CantBeRegeneratedEffect.class.getName());
        assertThat(cardsByEffect.keySet().stream().map(name -> name.substring(name.lastIndexOf('.') + 1)))
                .as("exceptions that some card still floats").containsAll(READ_ANOTHER_WAY.keySet());

        Map<String, Set<String>> unread = new TreeMap<>();
        cardsByEffect.forEach((effect, cards) -> {
            String simpleName = effect.substring(effect.lastIndexOf('.') + 1);
            if (!READ_ANOTHER_WAY.containsKey(simpleName)
                    && typesOf(effect).stream().allMatch(type -> readers.getOrDefault(type, Set.of()).isEmpty())) {
                unread.put(simpleName, cards);
            }
        });
        assertThat(unread)
                .as("static effects floated by a card that no engine code looks for among the floating effects; teach "
                        + "the rule's reader to ask for them, with a test")
                .isEmpty();
    }

    /** For each effect class, by internal name, the methods that look for it among the floating effects. */
    private static Map<String, Set<String>> readersByEffect(Map<MethodKey, MethodFacts> methods) {
        Set<MethodKey> readers = new HashSet<>();
        methods.forEach((key, facts) -> {
            if (facts.readsFloats() && takesSelector(key)) {
                readers.add(key);
            }
        });
        boolean grew = true;
        while (grew) {
            grew = false;
            for (var method : methods.entrySet()) {
                if (takesSelector(method.getKey()) && !readers.contains(method.getKey())
                        && method.getValue().classesHandedTo().keySet().stream().anyMatch(readers::contains)) {
                    readers.add(method.getKey());
                    grew = true;
                }
            }
        }
        Map<String, Set<String>> checkedByLambda = new HashMap<>();
        methods.forEach((key, facts) -> {
            if (key.name().startsWith("lambda$")) {
                checkedByLambda.put(key.owner() + LAMBDA + key.name(), facts.typesChecked());
            }
        });
        Map<String, Set<String>> byEffect = new HashMap<>();
        methods.forEach((key, facts) -> {
            facts.classesHandedTo().forEach((called, handed) -> {
                if (readers.contains(called)) {
                    handed.stream()
                            .flatMap(type -> type.startsWith(LAMBDA)
                                    ? checkedByLambda.getOrDefault(key.owner() + type, Set.of()).stream()
                                    : Stream.of(type))
                            .forEach(type -> byEffect.computeIfAbsent(type, name -> new TreeSet<>()).add(key.name()));
                }
            });
            if (facts.readsFloats()) {
                facts.typesChecked().forEach(type ->
                        byEffect.computeIfAbsent(type, name -> new TreeSet<>()).add(key.name()));
            }
        });
        return byEffect;
    }

    /** Whether a method's caller says what to look for: it takes a class, or a test of the effect. */
    private static boolean takesSelector(MethodKey method) {
        String parameters = method.descriptor().substring(0, method.descriptor().indexOf(')'));
        return parameters.contains("Ljava/lang/Class;") || parameters.contains("Ljava/util/function/Predicate;");
    }

    private static void collectFacts(ClassModel model, Map<MethodKey, MethodFacts> methods) {
        String owner = model.thisClass().asInternalName();
        for (MethodModel method : model.methods()) {
            Map<MethodKey, Set<String>> handedTo = new HashMap<>();
            Set<String> checked = new HashSet<>();
            boolean[] readsFloats = {false};
            Set<String> pending = new HashSet<>();
            method.code().ifPresent(code -> {
                for (CodeElement element : code) {
                    if (element instanceof ConstantInstruction constant
                            && constant.constantValue() instanceof ClassDesc type && type.isClassOrInterface()) {
                        String descriptor = type.descriptorString();
                        pending.add(descriptor.substring(1, descriptor.length() - 1));
                    } else if (element instanceof InvokeDynamicInstruction lambda) {
                        lambda.bootstrapArgs().stream()
                                .filter(DirectMethodHandleDesc.class::isInstance)
                                .map(DirectMethodHandleDesc.class::cast)
                                .forEach(body -> pending.add(LAMBDA + body.methodName()));
                    } else if (element instanceof InvokeInstruction invoke) {
                        MethodKey called = new MethodKey(invoke.owner().asInternalName(), invoke.name().stringValue(),
                                invoke.type().stringValue());
                        handedTo.computeIfAbsent(called, key -> new HashSet<>()).addAll(pending);
                        readsFloats[0] |= called.owner().equals(FLOATING) && called.name().equals("effect");
                        pending.clear();
                    } else if (element instanceof FieldInstruction field
                            && field.owner().asInternalName().equals(GAME_DATA)
                            && field.name().stringValue().equals("floatingEffects")) {
                        readsFloats[0] = true;
                    } else if (element instanceof TypeCheckInstruction check) {
                        checked.add(check.type().asInternalName());
                    } else if (element instanceof StoreInstruction || element instanceof BranchInstruction) {
                        pending.clear();
                    }
                }
            });
            methods.put(new MethodKey(owner, method.methodName().stringValue(), method.methodType().stringValue()),
                    new MethodFacts(handedTo, checked, readsFloats[0]));
        }
    }

    /** The class {@code name} and the effect types it implements but {@link CardEffect} itself, by internal name. */
    private static Set<String> typesOf(String name) {
        Set<String> types = new HashSet<>();
        try {
            List<Class<?>> open = new ArrayList<>(List.of(Class.forName(name)));
            while (!open.isEmpty()) {
                Class<?> type = open.removeLast();
                if (CardEffect.class.isAssignableFrom(type) && type != CardEffect.class) {
                    types.add(internalName(type));
                    open.addAll(Arrays.asList(type.getInterfaces()));
                }
            }
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
        return types;
    }

    private static boolean namesClass(ClassModel model, String internalName) {
        for (var entry : model.constantPool()) {
            if (entry instanceof ClassEntry type && type.asInternalName().equals(internalName)) {
                return true;
            }
        }
        return false;
    }

    private static Optional<Card> construct(ClassModel model) {
        try {
            Class<?> type = Class.forName(model.thisClass().asInternalName().replace('/', '.'));
            if (!Card.class.isAssignableFrom(type) || Modifier.isAbstract(type.getModifiers())) {
                return Optional.empty();
            }
            return Optional.of((Card) type.getDeclaredConstructor().newInstance());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Can't construct " + model.thisClass().asInternalName(), e);
        }
    }

    /** The static effects floated anywhere in {@code card}: by its spell effects, abilities, modes and other faces. */
    private static List<CardEffect> floatedBy(Card card) {
        List<CardEffect> floated = new ArrayList<>();
        walk(card, floated, Collections.newSetFromMap(new IdentityHashMap<>()));
        return floated;
    }

    private static void walk(Object value, List<CardEffect> floated, Set<Object> seen) {
        if (value == null || value instanceof Enum<?> || !seen.add(value)) {
            return;
        }
        if (value instanceof GrantStaticEffectToPlayerEffect grant) {
            floated.add(grant.staticEffect());
        }
        if (value instanceof ApplyRuleToPermanentEffect apply) {
            floated.add(apply.rule());
        }
        if (value instanceof Collection<?> collection) {
            collection.forEach(element -> walk(element, floated, seen));
        } else if (value instanceof Map<?, ?> map) {
            map.forEach((key, element) -> {
                walk(key, floated, seen);
                walk(element, floated, seen);
            });
        } else if (value.getClass().getName().startsWith("com.github.laxika.")) {
            for (Class<?> type = value.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers()) && !field.getType().isPrimitive()) {
                        try {
                            field.setAccessible(true);
                            walk(field.get(value), floated, seen);
                        } catch (IllegalAccessException e) {
                            throw new AssertionError(e);
                        }
                    }
                }
            }
        }
    }

    /** The compiled main classes of the card modules, or of the project's other modules. */
    private static List<Path> outputs(boolean cards) {
        return Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .map(Path::of)
                .filter(entry -> {
                    String path = entry.toString().replace('\\', '/');
                    return path.contains("/magical-vibes-") && path.contains("/magical-vibes-card/") == cards
                            && !path.contains("test") && Files.exists(entry);
                })
                .toList();
    }

    private static void eachClass(Path output, Consumer<ClassModel> action) {
        try {
            if (Files.isDirectory(output)) {
                try (Stream<Path> files = Files.walk(output)) {
                    for (Path file : files.filter(file -> file.toString().endsWith(".class")).toList()) {
                        action.accept(ClassFile.of().parse(Files.readAllBytes(file)));
                    }
                }
                return;
            }
            try (JarFile jar = new JarFile(output.toFile())) {
                for (var entry : jar.stream().filter(entry -> entry.getName().endsWith(".class")).toList()) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        action.accept(ClassFile.of().parse(in.readAllBytes()));
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String internalName(Class<?> type) {
        return type.getName().replace('.', '/');
    }
}
