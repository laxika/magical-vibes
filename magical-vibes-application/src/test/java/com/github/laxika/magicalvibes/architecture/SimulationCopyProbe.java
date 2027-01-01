package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.InCopies;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.SequencedCollection;
import java.util.SequencedMap;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Checks a copy of game state by its values: gives one field after another of an object a value no default has, copies
 * the object, and reports a field whose value the copy lacks or whose mutable value it shares with the original.
 *
 * <p>Values are made from the declared types, so a new field is covered without touching a test. Cards, effects,
 * predicates, enums and the like are immutable and may be shared; a collection, an array, a permanent, a stack entry
 * and any other object with fields that change may not. A record is only a holder: what it holds is compared.
 */
final class SimulationCopyProbe {

    private static final int POPULATED_DEPTH = 3;
    private static final int DEEPEST = 16;
    /** How many mixes of arguments a constructor that checks them is offered, and one inside such a mix. */
    private static final int ATTEMPTS = 4000;
    private static final int NESTED_ATTEMPTS = 6;

    /** Two values per type, so a field the copy leaves at its default differs from at least one of them. */
    private final int variant;
    private final Exceptions exceptions;
    private final Random random = new Random(92);
    private int counter;
    /** The record types being made, outermost first: a collection of one of them inside itself is left empty. */
    private final Set<Class<?>> making = new LinkedHashSet<>();
    /** Whether a constructor refused the plain values, so mixes are tried. */
    private boolean mixing;

    private SimulationCopyProbe(int variant, Exceptions exceptions) {
        this.variant = variant;
        this.exceptions = exceptions;
        this.counter = 10 + variant;
    }

    /** Makes the object whose field is tried. */
    interface Subject<T> {
        T create();
    }

    /** Copies it. */
    interface Copier<T> {
        T copy(T original);
    }

    /**
     * The fields a copy may treat differently wherever they are met: a {@code skipped} one isn't looked at, and a
     * {@code shared} one may hold the original's object (a {@code final} collection, which changes in place, the
     * original's elements).
     */
    record Exceptions(Predicate<Field> skipped, Predicate<Field> shared) {}

    /** The fields of {@code type} that {@code copier} loses or shares, each with what is wrong. */
    static <T> List<String> uncopiedFields(Class<T> type, Subject<T> subject, Copier<T> copier, Exceptions exceptions) {
        List<String> problems = new ArrayList<>();
        for (Field field : instanceFields(type)) {
            if (exceptions.skipped().test(field)) {
                continue;
            }
            for (int variant = 0; variant < 2; variant++) {
                String problem = new SimulationCopyProbe(variant, exceptions).tryField(field, subject.create(), copier);
                if (problem != null) {
                    problems.add(problem);
                    break;
                }
            }
        }
        return problems;
    }

    /** Gives {@code field} of {@code owner} a value no default has: one of two, by {@code variant}. */
    static void fill(Field field, Object owner, int variant) throws ReflectiveOperationException {
        field.setAccessible(true);
        new SimulationCopyProbe(variant, new Exceptions(ignored -> false, ignored -> false)).populate(field, owner, 0);
    }

    /** Where {@code field} of {@code first} differs from that of {@code second}, or {@code null} if nowhere. */
    static String fieldDifference(Field field, Object first, Object second, Exceptions exceptions)
            throws IllegalAccessException {
        field.setAccessible(true);
        return new SimulationCopyProbe(0, exceptions)
                .fieldDifference(field, first, second, field.getName(), new IdentityHashMap<>());
    }

    /** Where {@code game} differs from {@code copy}, made of it earlier, or {@code null} if nowhere. */
    static String difference(Object game, Object copy, Exceptions exceptions) {
        return new SimulationCopyProbe(0, exceptions).difference(game, copy, game.getClass().getSimpleName(),
                new IdentityHashMap<>());
    }

    private static List<Field> instanceFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> declaring = type; declaring != null && declaring != Object.class;
             declaring = declaring.getSuperclass()) {
            for (Field field : declaring.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
        }
        return fields;
    }

    private <T> String tryField(Field field, T original, Copier<T> copier) {
        try {
            populate(field, original, 0);
            T copy = copier.copy(original);
            return fieldDifference(field, original, copy, field.getName(), new IdentityHashMap<>());
        } catch (ReflectiveOperationException | RuntimeException e) {
            Throwable cause = e instanceof InvocationTargetException invoked ? invoked.getCause() : e;
            return field.getName() + ": could not be tried (" + cause + " at " + cause.getStackTrace()[0] + ")";
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void populate(Field field, Object owner, int depth) throws ReflectiveOperationException {
        Object current = field.get(owner);
        if (Modifier.isFinal(field.getModifiers()) && current != null && isUnmodifiable(current)) {
            field.set(owner, sample(field.getGenericType(), depth, false));
        } else if (Modifier.isFinal(field.getModifiers()) && current instanceof Collection collection) {
            collection.clear();
            collection.add(sample(argument(field.getGenericType(), 0), depth + 1, true));
        } else if (Modifier.isFinal(field.getModifiers()) && current instanceof Map map) {
            map.clear();
            map.put(sample(argument(field.getGenericType(), 0), depth + 1, true),
                    sample(argument(field.getGenericType(), 1), depth + 1, true));
        } else if (Modifier.isFinal(field.getModifiers()) && current != null && isStateful(current.getClass())) {
            populateAll(current, depth + 1);
        } else {
            field.set(owner, sample(field.getGenericType(), depth, true));
        }
    }

    private void populateAll(Object owner, int depth) throws ReflectiveOperationException {
        for (Field field : instanceFields(owner.getClass())) {
            if (depth <= POPULATED_DEPTH || field.getType().isPrimitive()) {
                populate(field, owner, depth);
            }
        }
    }

    /**
     * A value of {@code type}. {@code mutable} is whether a collection is one that can change: a field may be given such
     * a one, but what a record holds never changes once it is made.
     */
    private Object sample(Type type, int depth, boolean mutable) throws ReflectiveOperationException {
        Class<?> raw = raw(type);
        int number = counter += 2;
        if (raw == boolean.class || raw == Boolean.class) {
            return mixing ? random.nextBoolean() : variant == 0;
        }
        if (raw == int.class || raw == Integer.class) {
            return mixing ? 1 + random.nextInt(4) : number;
        }
        if (raw == long.class || raw == Long.class) {
            return (long) number;
        }
        if (raw == double.class || raw == Double.class) {
            return (double) number;
        }
        if (raw == String.class || raw == Object.class) {
            return "value " + number;
        }
        if (raw == UUID.class) {
            return UUID.randomUUID();
        }
        if (raw.isEnum()) {
            Object[] constants = raw.getEnumConstants();
            return constants[mixing ? random.nextInt(constants.length) : Math.min(variant, constants.length - 1)];
        }
        if (raw == Class.class) {
            return variant == 0 ? String.class : Integer.class;
        }
        if (raw == Optional.class) {
            return Optional.of(sample(argument(type, 0), depth + 1, mutable));
        }
        if (Collection.class.isAssignableFrom(raw)) {
            return collection(raw, sample(argument(type, 0), depth + 1, mutable), mutable);
        }
        if (Map.class.isAssignableFrom(raw)) {
            return map(raw, sample(argument(type, 0), depth + 1, mutable), sample(argument(type, 1), depth + 1, mutable),
                    mutable);
        }
        if (Card.class.isAssignableFrom(raw)) {
            Card card = new Card();
            card.setName("Card " + number);
            return card;
        }
        if (raw == GameData.class) {
            return new GameData(UUID.randomUUID(), "game " + number, UUID.randomUUID(), "player");
        }
        if (raw == Permanent.class) {
            Permanent permanent = new Permanent((Card) sample(Card.class, depth + 1, mutable));
            if (depth < POPULATED_DEPTH) {
                populateAll(permanent, depth + 1);
            }
            return permanent;
        }
        if (raw == StackEntry.class) {
            return new StackEntry(StackEntryType.SORCERY_SPELL, (Card) sample(Card.class, depth + 1, mutable),
                    UUID.randomUUID(), "entry " + number, List.of(), number);
        }
        if (raw == CopyExceptions.class) {
            // Values only, and several effects refuse most mixes of them.
            return CopyExceptions.NONE;
        }
        if (raw.isRecord()) {
            return record(raw, type, depth);
        }
        if (raw.isInterface() || Modifier.isAbstract(raw.getModifiers())) {
            return implementation(raw, depth);
        }
        return statefulObject(raw, depth);
    }

    private Object implementation(Class<?> raw, int depth) throws ReflectiveOperationException {
        if (!raw.isSealed()) {
            return Proxy.newProxyInstance(raw.getClassLoader(), new Class<?>[]{raw}, (proxy, method, arguments) ->
                    switch (method.getName()) {
                        case "equals" -> proxy == arguments[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "toString" -> "a " + raw.getSimpleName();
                        default -> method.isDefault() ? java.lang.reflect.InvocationHandler
                                .invokeDefault(proxy, method, arguments) : null;
                    });
        }
        ReflectiveOperationException last = null;
        List<Class<?>> choices = new ArrayList<>(List.of(raw.getPermittedSubclasses()));
        if (mixing) {
            Collections.shuffle(choices, random);
        }
        for (Class<?> permitted : choices) {
            try {
                return sample(permitted, depth + 1, false);
            } catch (ReflectiveOperationException e) {
                last = e;
            }
        }
        throw last;
    }

    private Object record(Class<?> raw, Type type, int depth) throws ReflectiveOperationException {
        RecordComponent[] components = raw.getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Type[] generics = new Type[components.length];
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            generics[i] = components[i].getGenericType() instanceof TypeVariable<?>
                    ? argument(type, 0) : components[i].getGenericType();
        }
        boolean outermost = making.add(raw);
        try {
            return construct(raw.getDeclaredConstructor(types), generics, depth, false);
        } finally {
            if (outermost) {
                making.remove(raw);
            }
        }
    }

    private Object statefulObject(Class<?> raw, int depth) throws ReflectiveOperationException {
        Constructor<?> shortest = null;
        for (Constructor<?> constructor : raw.getDeclaredConstructors()) {
            boolean copies = constructor.getParameterCount() == 1 && constructor.getParameterTypes()[0] == raw;
            if (!copies && (shortest == null || constructor.getParameterCount() < shortest.getParameterCount())) {
                shortest = constructor;
            }
        }
        if (shortest == null) {
            throw new InstantiationException("no constructor of " + raw);
        }
        Object made = construct(shortest, shortest.getGenericParameterTypes(), depth, true);
        if (isStateful(raw) && depth < POPULATED_DEPTH) {
            populateAll(made, depth + 1);
        }
        return made;
    }

    /** Calls {@code constructor} with sample arguments, and with other mixes of them while it refuses those. */
    private Object construct(Constructor<?> constructor, Type[] parameters, int depth, boolean mutable)
            throws ReflectiveOperationException {
        constructor.setAccessible(true);
        boolean mixingOutside = mixing;
        int attempts = mixingOutside ? NESTED_ATTEMPTS : ATTEMPTS;
        ReflectiveOperationException refusal = null;
        try {
            for (int attempt = 0; attempt < attempts; attempt++) {
                mixing = mixingOutside || attempt > 0;
                try {
                    Object[] arguments = new Object[parameters.length];
                    for (int i = 0; i < parameters.length; i++) {
                        boolean spareable = attempt > attempts / 2 || !holdsState(parameters[i]);
                        Class<?> raw = raw(parameters[i]);
                        boolean left = spareable && (depth > 2 * POPULATED_DEPTH && attempt == 0
                                || attempt > 0 && random.nextInt(3) == 0)
                                || depth > DEEPEST && (raw.isRecord() || raw.isSealed());
                        boolean nestsItsOwnKind = raw.isRecord() && holdsMany(raw, constructor.getDeclaringClass());
                        boolean endsRecursion = Collection.class.isAssignableFrom(raw)
                                && making.contains(raw(argument(parameters[i], 0)));
                        arguments[i] = endsRecursion || left && !raw.isPrimitive() && !nestsItsOwnKind
                                ? empty(raw) : sample(parameters[i], depth + 1, mutable);
                    }
                    return constructor.newInstance(arguments);
                } catch (ReflectiveOperationException e) {
                    refusal = e;
                }
            }
        } finally {
            mixing = mixingOutside;
        }
        throw refusal;
    }

    /** Whether {@code record} has a collection of {@code element}s, so an {@code element} holding one ends in an empty one. */
    private static boolean holdsMany(Class<?> record, Class<?> element) {
        return Arrays.stream(record.getRecordComponents()).anyMatch(component ->
                Collection.class.isAssignableFrom(component.getType())
                        && raw(argument(component.getGenericType(), 0)) == element);
    }

    private static boolean holdsState(Type type) {
        Class<?> raw = raw(type);
        return raw == Permanent.class || raw == StackEntry.class;
    }

    private static Object empty(Class<?> type) {
        return List.class.isAssignableFrom(type) ? List.of() : Set.class.isAssignableFrom(type) ? Set.of()
                : Map.class.isAssignableFrom(type) ? Map.of() : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object collection(Class<?> raw, Object element, boolean mutable) {
        if (!mutable) {
            return Set.class.isAssignableFrom(raw) ? Set.of(element) : List.of(element);
        }
        if (EnumSet.class.isAssignableFrom(raw)) {
            return EnumSet.of((Enum) element);
        }
        Collection made = Set.class.isAssignableFrom(raw) ? new LinkedHashSet<>()
                : List.class.isAssignableFrom(raw) || raw == Collection.class ? new ArrayList<>() : new ArrayDeque<>();
        made.add(element);
        return made;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object map(Class<?> raw, Object key, Object value, boolean mutable) {
        if (!mutable && raw == Map.class) {
            return Map.of(key, value);
        }
        Map made = raw == EnumMap.class ? new EnumMap<>((Class) ((Enum) key).getDeclaringClass())
                : raw == IdentityHashMap.class ? new IdentityHashMap<>()
                : raw == LinkedHashMap.class ? new LinkedHashMap<>() : new HashMap<>();
        made.put(key, value);
        return made;
    }

    private String fieldDifference(Field field, Object original, Object copy, String path,
                                   IdentityHashMap<Object, Object> seen) throws IllegalAccessException {
        Object originalValue = field.get(original);
        Object copiedValue = field.get(copy);
        if (exceptions.skipped().test(field) || !(Modifier.isFinal(field.getModifiers()) && !original.getClass().isRecord()
                && originalValue == copiedValue) && exceptions.shared().test(field)
                && Objects.equals(originalValue, copiedValue)) {
            return null;
        }
        return difference(originalValue, copiedValue, path, seen);
    }

    /** Where {@code copy} differs from {@code original} or shares a mutable part of it, or {@code null} if nowhere. */
    private String difference(Object original, Object copy, String path, IdentityHashMap<Object, Object> seen) {
        if (original == null || copy == null) {
            return original == copy ? null : path + ": " + describe(original) + " became " + describe(copy);
        }
        if (isImmutableValue(original)) {
            return original.equals(copy) ? null : path + ": " + describe(original) + " became " + describe(copy);
        }
        if (seen.containsKey(original)) {
            return seen.get(original) == copy ? null : path + ": the copy holds two copies of one object";
        }
        boolean holder = original.getClass().isRecord() || isUnmodifiable(original) || original instanceof Optional<?>;
        if (!holder) {
            seen.put(original, copy);
            if (original == copy) {
                return path + ": the copy shares the original's " + original.getClass().getSimpleName();
            }
        }
        if (isUnordered(original)) {
            // Its order says nothing, and equal ones may be iterated differently.
            if (original instanceof Set<?> values) {
                return values.equals(copy) ? null : path + ": " + describe(original) + " became " + describe(copy);
            }
            Map<?, ?> values = (Map<?, ?>) original;
            if (!(copy instanceof Map<?, ?> copied) || !values.keySet().equals(copied.keySet())) {
                return path + ".keys: " + describe(original) + " became " + describe(copy);
            }
            for (Map.Entry<?, ?> entry : values.entrySet()) {
                String difference = difference(entry.getValue(), copied.get(entry.getKey()),
                        path + "[" + entry.getKey() + "]", seen);
                if (difference != null) {
                    return difference;
                }
            }
            return null;
        }
        if (original instanceof Collection<?> values) {
            return copy instanceof Collection<?> copied
                    ? elements(values, copied, path + "[]", seen) : path + ": became " + describe(copy);
        }
        if (original instanceof Map<?, ?> values) {
            if (!(copy instanceof Map<?, ?> copied)) {
                return path + ": became " + describe(copy);
            }
            String keys = elements(values.keySet(), copied.keySet(), path + ".keys", seen);
            return keys != null ? keys : elements(values.values(), copied.values(), path + ".values", seen);
        }
        if (original instanceof Optional<?> value) {
            return difference(value.orElse(null), ((Optional<?>) copy).orElse(null), path, seen);
        }
        if (original.getClass().isArray()) {
            for (int i = 0; i < Array.getLength(original); i++) {
                String difference = difference(Array.get(original, i), Array.get(copy, i), path + "[" + i + "]", seen);
                if (difference != null) {
                    return difference;
                }
            }
            return null;
        }
        if (original.getClass() != copy.getClass()) {
            return path + ": " + describe(original) + " became " + describe(copy);
        }
        for (Field field : instanceFields(original.getClass())) {
            try {
                String difference = fieldDifference(field, original, copy, path + "." + field.getName(), seen);
                if (difference != null) {
                    return difference;
                }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return null;
    }

    /** Whether {@code value} is a hash set or map all of whose elements or keys are compared by {@code equals}. */
    private static boolean isUnordered(Object value) {
        Collection<?> elements = value instanceof Map<?, ?> map ? map.keySet()
                : value instanceof Set<?> set ? set : null;
        return elements != null && !(value instanceof SequencedCollection<?>) && !(value instanceof SequencedMap<?, ?>)
                && elements.stream().allMatch(element -> element != null && isImmutableValue(element));
    }

    private String elements(Collection<?> originals, Collection<?> copies, String path,
                                   IdentityHashMap<Object, Object> seen) {
        if (originals.size() != copies.size()) {
            return path + ": " + originals.size() + " elements became " + copies.size();
        }
        Iterator<?> copied = copies.iterator();
        for (Object original : originals) {
            String difference = difference(original, copied.next(), path, seen);
            if (difference != null) {
                return difference;
            }
        }
        return null;
    }

    /** Whether objects of {@code type} hold state of the game that changes, so a copy needs its own. */
    private static boolean isStateful(Class<?> type) {
        return !saysItIsShared(type) && type.getName().startsWith("com.github.laxika.magicalvibes.model.")
                && !type.isRecord() && !type.isEnum()
                && !Card.class.isAssignableFrom(type) && !type.isHidden()
                && instanceFields(type).stream().anyMatch(field -> !Modifier.isFinal(field.getModifiers())
                || Collection.class.isAssignableFrom(field.getType()) || Map.class.isAssignableFrom(field.getType()));
    }

    private static boolean saysItIsShared(Class<?> type) {
        InCopies said = type.getDeclaredAnnotation(InCopies.class);
        return said != null && said.value() == InCopies.Treatment.SHARED;
    }

    private static boolean isImmutableValue(Object value) {
        Class<?> type = value.getClass();
        return value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof UUID
                || value instanceof Enum<?> || value instanceof Class<?> || value instanceof Card
                || Proxy.isProxyClass(type) || type.isHidden()
                || !type.isRecord() && !type.isArray() && !(value instanceof Collection<?>)
                && !(value instanceof Map<?, ?>) && !(value instanceof Optional<?>) && !isStateful(type);
    }

    private static boolean isUnmodifiable(Object value) {
        String type = value.getClass().getName();
        return type.startsWith("java.util.ImmutableCollections") || type.startsWith("java.util.Collections$Unmodifiable")
                || type.startsWith("java.util.Collections$Empty");
    }

    private static String describe(Object value) {
        if (value == null) {
            return "null";
        }
        String text = String.valueOf(value);
        return text.length() > 60 ? text.substring(0, 60) + "…" : text;
    }

    private static Type argument(Type type, int index) {
        if (type instanceof ParameterizedType parameterized && index < parameterized.getActualTypeArguments().length) {
            return parameterized.getActualTypeArguments()[index];
        }
        if (type instanceof Class<?> plain && plain.getGenericSuperclass() instanceof ParameterizedType parent) {
            return argument(parent, index);
        }
        throw new IllegalArgumentException("No type argument " + index + " on " + type);
    }

    private static Class<?> raw(Type type) {
        return switch (type) {
            case Class<?> plain -> plain;
            case ParameterizedType parameterized -> (Class<?>) parameterized.getRawType();
            case WildcardType wildcard -> raw(wildcard.getUpperBounds()[0]);
            case TypeVariable<?> variable -> raw(variable.getBounds()[0]);
            default -> throw new IllegalArgumentException("Unsupported type " + type);
        };
    }
}
