package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.InCopies.Treatment;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Copies the state of a game: the whole game for an AI simulation or the start-of-turn snapshot, or one permanent or
 * stack entry as it is now. One copier makes one copy, in which an object reached twice is still one object.
 *
 * <p>Nothing here names a field: a new field is copied by default. What a value is copied as follows from its type:
 * <ul>
 *     <li>plain values, functions, {@link Card}s and what cards are defined with ({@link #DEFINITIONS}) never change
 *     and are shared. An effect made during the game that holds state says so with {@link InCopies}; the others are
 *     compared by identity with those of a card, so they must stay the same objects;</li>
 *     <li>a record is shared, unless it holds something that is copied: then it is made again around the copies;</li>
 *     <li>a collection or map is copied with its elements, as the same kind of collection. One that can't change is
 *     shared if its elements are;</li>
 *     <li>any other class says what it is with {@link InCopies}. One that doesn't is refused as the plans are made
 *     ({@link #prepare}), so before any copy.</li>
 * </ul>
 * {@link InCopies} on a field overrides its type.
 * <p>How to copy a class is worked out once, from its fields, and kept as method handles. An object is made with the
 * constructor that takes its class's final fields, in their order, other than collections and copied objects: those are
 * filled as the constructor made them, so a collection that belongs to its owner stays the kind the owner needs. Such a
 * collection is its owner's alone: nothing else may hold it.
 */
public final class StateCopier {

    /** Packages of the parts cards are defined with, which never change once made. */
    private static final Set<String> DEFINITIONS =
            Set.of("effect", "filter", "condition", "amount", "text", "trigger");

    private static final String MODEL = StateCopier.class.getPackageName();
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();

    private static final Map<Class<?>, Copying> COPYINGS = new HashMap<>();
    /** How the objects met behind a sealed type are copied, by their own class. */
    private static final ClassValue<Copying> BY_CLASS = new ClassValue<>() {
        @Override
        protected Copying computeValue(Class<?> type) {
            Copying copying = workedOut(() -> copyingOf(type, type.getName()));
            return copying == null ? (value, copier) -> value : copying;
        }
    };

    /** Holds how a game is copied, which is worked out as it is first asked for. */
    private static final class Plans {
        private static final ObjectCopying GAME = workedOut(() -> objectCopyingOf(GameData.class));
    }

    /** What each object copied so far became. */
    private final IdentityHashMap<Object, Object> copies;

    private StateCopier(int expectedObjects) {
        copies = new IdentityHashMap<>(expectedObjects);
    }

    /** Works out how to copy a game and all it can hold, which otherwise the first copy does. */
    public static void prepare() {
        Objects.requireNonNull(Plans.GAME);
    }

    /** Works out how to copy a {@code type}, which otherwise the first copy of one does. */
    public static void prepare(Class<?> type) {
        BY_CLASS.get(type);
    }

    /** A copier for one whole game. */
    static StateCopier forGame() {
        return new StateCopier(512);
    }

    /** A copy of {@code original} as it is now, or {@code original} itself if nothing in it changes. */
    @SuppressWarnings("unchecked")
    public static <T> T copyOf(T original) {
        return (T) BY_CLASS.get(original.getClass()).copy(original, new StateCopier(8));
    }

    /** Fills {@code copy} with copies of what {@code original} holds as a {@code type}, which copies have their own of. */
    public static <T> void fill(Class<T> type, T original, T copy) {
        new StateCopier(8).fill((ObjectCopying) BY_CLASS.get(type), original, copy);
    }

    /** Fills {@code copy}, newly made, with copies of everything {@code original} holds. */
    void fillGame(GameData original, GameData copy) {
        fill(Plans.GAME, original, copy);
    }

    /** This copier's one copy of {@code original}. */
    Permanent copy(Permanent original) {
        return (Permanent) BY_CLASS.get(Permanent.class).copy(original, this);
    }

    private void fill(ObjectCopying copying, Object original, Object copy) {
        copies.put(original, copy);
        copying.fill(original, copy, this);
    }

    /** Copies the values of one type. Without one ({@code null}), they are shared. */
    @FunctionalInterface
    private interface Copying {
        /** What a copy has in place of {@code value}, which is never {@code null}. */
        Object copy(Object value, StateCopier copier);
    }

    private static Object copyOrNull(Object value, Copying copying, StateCopier copier) {
        return value == null || copying == null ? value : copying.copy(value, copier);
    }

    /** Copies the objects of one class field by field. */
    private static final class ObjectCopying implements Filling {

        private final Class<?> type;
        /** The final fields only a constructor can set. */
        private final List<Part> making = new ArrayList<>();
        /** Makes an object from the values of {@link #making}; {@code null} if its owners make every one. */
        private MethodHandle maker;
        /** Whether a copy makes such objects, rather than only filling those that their owners made. */
        private boolean madeAnew;
        /** Assigns every field that is shared: {@code (copy, original)}. */
        private MethodHandle sharedFields;
        private Part[] copied;
        private Part[] filled;

        private record Part(Field field, MethodHandle get, MethodHandle set, Copying copying) {
            private Object of(Object owner) {
                try {
                    return get.invokeExact(owner);
                } catch (Throwable e) {
                    throw new IllegalStateException("Couldn't read " + field, e);
                }
            }
        }

        private ObjectCopying(Class<?> type) {
            this.type = type;
        }

        private void workOut() {
            List<Field> shared = new ArrayList<>();
            List<Part> copiedFields = new ArrayList<>();
            List<Part> filledFields = new ArrayList<>();
            for (Field field : fieldsOf(type)) {
                Treatment treatment = treatmentOf(field);
                if (treatment == Treatment.LEFT_OUT) {
                    continue;
                }
                Copying copying = treatment == Treatment.SHARED ? null
                        : isOwnedObject(field) ? objectCopyingOf(field.getType()) : copyingOf(field, treatment);
                if (!Modifier.isFinal(field.getModifiers())) {
                    if (copying == null) {
                        shared.add(field);
                    } else {
                        copiedFields.add(new Part(field, getter(field), setter(field), copying));
                    }
                } else if (copying instanceof Filling) {
                    filledFields.add(new Part(field, getter(field), null, copying));
                } else {
                    making.add(new Part(field, getter(field), null, copying));
                }
            }
            copied = copiedFields.toArray(Part[]::new);
            filled = filledFields.toArray(Part[]::new);
            sharedFields = shared.isEmpty() ? null : assignments(shared)
                    .asType(MethodType.methodType(void.class, Object.class, Object.class));
        }

        private void findMaker() {
            if (madeAnew && maker == null) {
                Class<?>[] types = making.stream().map(part -> part.field().getType()).toArray(Class<?>[]::new);
                try {
                    Constructor<?> constructor = type.getDeclaredConstructor(types);
                    constructor.setAccessible(true);
                    maker = LOOKUP.unreflectConstructor(constructor).asSpreader(Object[].class, types.length)
                            .asType(MethodType.methodType(Object.class, Object[].class));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(type.getName() + " needs a constructor that takes its final fields "
                            + making.stream().map(part -> part.field().getName()).toList() + " to be copied", e);
                }
            }
        }

        @Override
        public Object copy(Object original, StateCopier copier) {
            if (original.getClass() != type) {
                return BY_CLASS.get(original.getClass()).copy(original, copier);
            }
            Object known = copier.copies.get(original);
            if (known != null) {
                return known;
            }
            Object copy = make(original, copier);
            copier.copies.put(original, copy);
            fill(original, copy, copier);
            return copy;
        }

        private Object make(Object original, StateCopier copier) {
            Object[] arguments = new Object[making.size()];
            for (int i = 0; i < arguments.length; i++) {
                Part part = making.get(i);
                arguments[i] = copyOrNull(part.of(original), part.copying(), copier);
            }
            try {
                return (Object) maker.invokeExact(arguments);
            } catch (Throwable e) {
                throw new IllegalStateException("Couldn't make a " + type.getName(), e);
            }
        }

        private void fill(Object original, Object copy, StateCopier copier) {
            try {
                if (sharedFields != null) {
                    sharedFields.invokeExact(copy, original);
                }
                for (Part part : copied) {
                    Object value = part.get().invokeExact(original);
                    part.set().invokeExact(copy, value == null ? null : part.copying().copy(value, copier));
                }
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException("Couldn't copy a " + type.getName(), e);
            }
            for (Part part : filled) {
                ((Filling) part.copying()).fillPart(part.of(original), part.of(copy), copier);
            }
        }

        @Override
        public void fillPart(Object original, Object copy, StateCopier copier) {
            copier.copies.put(original, copy);
            fill(original, copy, copier);
        }

        /** One handle that assigns all of {@code fields}, so that they cost one call. */
        private MethodHandle assignments(List<Field> fields) {
            if (fields.size() == 1) {
                Field field = fields.getFirst();
                return MethodHandles.filterArguments(handle(field, LOOKUP::unreflectSetter), 1,
                                handle(field, LOOKUP::unreflectGetter))
                        .asType(MethodType.methodType(void.class, type, type));
            }
            int half = fields.size() / 2;
            return MethodHandles.foldArguments(assignments(fields.subList(half, fields.size())),
                    assignments(fields.subList(0, half)));
        }
    }

    /** A copying that can also fill what its owner's constructor made. */
    private interface Filling extends Copying {
        void fillPart(Object original, Object copy, StateCopier copier);
    }

    /** Copies records: shared if every component is, otherwise made again. */
    private static final class RecordCopying implements Copying {

        private final Class<?> type;
        private MethodHandle maker;
        private MethodHandle[] components;
        private Copying[] copyings;

        private RecordCopying(Class<?> type) {
            this.type = type;
        }

        private void workOut() {
            RecordComponent[] declared = type.getRecordComponents();
            Class<?>[] types = new Class<?>[declared.length];
            components = new MethodHandle[declared.length];
            copyings = new Copying[declared.length];
            try {
                for (int i = 0; i < declared.length; i++) {
                    Field field = type.getDeclaredField(declared[i].getName());
                    types[i] = declared[i].getType();
                    components[i] = getter(field);
                    Treatment treatment = treatmentOf(field);
                    copyings[i] = treatment == Treatment.SHARED ? null : copyingOf(field, treatment);
                }
                Constructor<?> constructor = type.getDeclaredConstructor(types);
                constructor.setAccessible(true);
                maker = LOOKUP.unreflectConstructor(constructor).asSpreader(Object[].class, types.length)
                        .asType(MethodType.methodType(Object.class, Object[].class));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Couldn't read the record " + type.getName(), e);
            }
        }

        @Override
        public Object copy(Object original, StateCopier copier) {
            Object known = copier.copies.get(original);
            if (known != null) {
                return known;
            }
            Object[] values = new Object[components.length];
            boolean changed = false;
            try {
                for (int i = 0; i < values.length; i++) {
                    Object value = components[i].invokeExact(original);
                    values[i] = copyOrNull(value, copyings[i], copier);
                    changed |= values[i] != value;
                }
                if (!changed) {
                    return original;
                }
                Object copy = maker.invokeExact(values);
                copier.copies.put(original, copy);
                return copy;
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new IllegalStateException("Couldn't copy a " + type.getName(), e);
            }
        }
    }

    /**
     * How collections or maps of one class are copied: {@code unchanging} ones are shared unless an element changes,
     * the others are copied into what {@code empty} makes, behind {@code wrapper}.
     */
    private record Kind<T>(boolean unchanging, UnaryOperator<T> empty, UnaryOperator<T> wrapper) {
        private static <T> Kind<T> of(UnaryOperator<T> empty) {
            return new Kind<>(false, empty, UnaryOperator.identity());
        }
    }

    /** Copies collections of elements that are copied with {@code elements}, or shared if that is {@code null}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private record CollectionCopying(Copying elements) implements Filling {

        private static final Class<?> SYNCHRONIZED_LIST = Collections.synchronizedList(new ArrayList<>()).getClass();
        private static final Class<?> SYNCHRONIZED_SET = Collections.synchronizedSet(new HashSet<>()).getClass();
        private static final Class<?> UNMODIFIABLE_LIST = Collections.unmodifiableList(new ArrayList<>()).getClass();
        private static final Class<?> UNMODIFIABLE_SET = Collections.unmodifiableSet(new HashSet<>()).getClass();

        private static final ClassValue<Kind<Collection>> KINDS = new ClassValue<>() {
            @Override
            protected Kind<Collection> computeValue(Class<?> type) {
                boolean list = List.class.isAssignableFrom(type);
                boolean set = Set.class.isAssignableFrom(type);
                UnaryOperator<Collection> plain = list ? from -> new ArrayList(from.size())
                        : set ? from -> new LinkedHashSet() : from -> new ArrayDeque();
                if (isUnchanging(type)) {
                    return new Kind<>(true, plain, list ? made -> Collections.unmodifiableList((List) made)
                            : made -> Collections.unmodifiableSet((Set) made));
                }
                if (type == UNMODIFIABLE_LIST) {
                    return new Kind<>(false, plain, made -> Collections.unmodifiableList((List) made));
                }
                if (type == UNMODIFIABLE_SET) {
                    return new Kind<>(false, plain, made -> Collections.unmodifiableSet((Set) made));
                }
                if (type == SYNCHRONIZED_LIST) {
                    return new Kind<>(false, plain, made -> Collections.synchronizedList((List) made));
                }
                if (type == SYNCHRONIZED_SET) {
                    return new Kind<>(false, plain, made -> Collections.synchronizedSet((Set) made));
                }
                if (type == CopyOnWriteArrayList.class) {
                    return Kind.of(from -> new CopyOnWriteArrayList());
                }
                if (EnumSet.class.isAssignableFrom(type)) {
                    return Kind.of(from -> {
                        EnumSet same = ((EnumSet) from).clone();
                        same.clear();
                        return same;
                    });
                }
                if (type == ConcurrentHashMap.KeySetView.class) {
                    return Kind.of(from -> ConcurrentHashMap.newKeySet());
                }
                if (type == HashSet.class) {
                    return Kind.of(from -> new HashSet());
                }
                if (SortedSet.class.isAssignableFrom(type)) {
                    return Kind.of(from -> new TreeSet(((SortedSet) from).comparator()));
                }
                return Kind.of(plain);
            }
        };

        @Override
        public Object copy(Object value, StateCopier copier) {
            Collection original = (Collection) value;
            Kind<Collection> kind = KINDS.get(value.getClass());
            if (kind.unchanging() && (elements == null || original.isEmpty())) {
                return value;
            }
            Object known = copier.copies.get(original);
            if (known != null) {
                return known;
            }
            if (kind.unchanging() && !changesIn(original, copier)) {
                return value;
            }
            Collection filled = kind.empty().apply(original);
            Collection copy = kind.wrapper().apply(filled);
            copier.copies.put(original, copy);
            fillWith(original, filled, copier);
            return copy;
        }

        @Override
        public void fillPart(Object original, Object copy, StateCopier copier) {
            Collection filled = (Collection) copy;
            if (!filled.isEmpty()) {
                filled.clear();
            }
            fillWith((Collection) original, filled, copier);
        }

        private boolean changesIn(Collection original, StateCopier copier) {
            for (Object element : original) {
                if (copyOrNull(element, elements, copier) != element) {
                    return true;
                }
            }
            return false;
        }

        private void fillWith(Collection original, Collection copy, StateCopier copier) {
            if (original.isEmpty()) {
                return;
            }
            if (elements == null) {
                copy.addAll(original);
                return;
            }
            for (Object element : original) {
                copy.add(copyOrNull(element, elements, copier));
            }
        }
    }

    /** Copies maps whose keys and values are copied with {@code keys} and {@code values}, or shared if {@code null}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private record MapCopying(Copying keys, Copying values) implements Filling {

        private static final Class<?> SYNCHRONIZED_MAP = Collections.synchronizedMap(new HashMap<>()).getClass();
        private static final Class<?> UNMODIFIABLE_MAP = Collections.unmodifiableMap(new HashMap<>()).getClass();

        private static final ClassValue<Kind<Map>> KINDS = new ClassValue<>() {
            @Override
            protected Kind<Map> computeValue(Class<?> type) {
                UnaryOperator<Map> plain = from -> new LinkedHashMap();
                if (isUnchanging(type)) {
                    return new Kind<>(true, plain, Collections::unmodifiableMap);
                }
                if (type == UNMODIFIABLE_MAP) {
                    return new Kind<>(false, plain, Collections::unmodifiableMap);
                }
                if (type == SYNCHRONIZED_MAP) {
                    return new Kind<>(false, plain, Collections::synchronizedMap);
                }
                if (type == EnumMap.class) {
                    return Kind.of(from -> {
                        EnumMap same = ((EnumMap) from).clone();
                        same.clear();
                        return same;
                    });
                }
                if (type == IdentityHashMap.class) {
                    return Kind.of(from -> new IdentityHashMap());
                }
                if (ConcurrentHashMap.class.isAssignableFrom(type)) {
                    return Kind.of(from -> new ConcurrentHashMap());
                }
                if (type == HashMap.class) {
                    return Kind.of(from -> new HashMap());
                }
                if (SortedMap.class.isAssignableFrom(type)) {
                    return Kind.of(from -> new TreeMap(((SortedMap) from).comparator()));
                }
                return Kind.of(plain);
            }
        };

        @Override
        public Object copy(Object value, StateCopier copier) {
            Map<Object, Object> original = (Map<Object, Object>) value;
            Kind<Map> kind = KINDS.get(value.getClass());
            if (kind.unchanging() && (keys == null && values == null || original.isEmpty())) {
                return value;
            }
            Object known = copier.copies.get(original);
            if (known != null) {
                return known;
            }
            if (kind.unchanging() && !changesIn(original, copier)) {
                return value;
            }
            Map filled = kind.empty().apply(original);
            Map copy = kind.wrapper().apply(filled);
            copier.copies.put(original, copy);
            fillWith(original, filled, copier);
            return copy;
        }

        @Override
        public void fillPart(Object original, Object copy, StateCopier copier) {
            Map filled = (Map) copy;
            if (!filled.isEmpty()) {
                filled.clear();
            }
            fillWith((Map) original, filled, copier);
        }

        private boolean changesIn(Map<Object, Object> original, StateCopier copier) {
            for (Map.Entry<Object, Object> entry : original.entrySet()) {
                if (copyOrNull(entry.getKey(), keys, copier) != entry.getKey()
                        || copyOrNull(entry.getValue(), values, copier) != entry.getValue()) {
                    return true;
                }
            }
            return false;
        }

        private void fillWith(Map<Object, Object> original, Map copy, StateCopier copier) {
            if (original.isEmpty()) {
                return;
            }
            if (keys == null && values == null) {
                copy.putAll(original);
                return;
            }
            for (Map.Entry<Object, Object> entry : original.entrySet()) {
                copy.put(copyOrNull(entry.getKey(), keys, copier), copyOrNull(entry.getValue(), values, copier));
            }
        }
    }

    /** Whether {@code type} is one of the JDK's own unmodifiable collections, as {@code List.of} makes them. */
    private static boolean isUnchanging(Class<?> type) {
        String name = type.getName();
        return name.startsWith("java.util.ImmutableCollections") || name.startsWith("java.util.Collections$Empty")
                || name.startsWith("java.util.Collections$Singleton");
    }

    private static Copying copyingOf(Field field, Treatment treatment) {
        String where = field.getDeclaringClass().getSimpleName() + "." + field.getName();
        if (treatment == Treatment.ELEMENTS_SHARED) {
            return Map.class.isAssignableFrom(field.getType()) ? new MapCopying(null, null) : new CollectionCopying(null);
        }
        return copyingOf(field.getGenericType(), where);
    }

    /** How values of {@code type} are copied, or {@code null} if they are shared; {@code where} names their field. */
    private static synchronized Copying copyingOf(Type type, String where) {
        Class<?> raw = rawTypeOf(type);
        if (Collection.class.isAssignableFrom(raw)) {
            return new CollectionCopying(copyingOf(argumentOf(type, 0, where), where));
        }
        if (Map.class.isAssignableFrom(raw)) {
            return new MapCopying(copyingOf(argumentOf(type, 0, where), where),
                    copyingOf(argumentOf(type, 1, where), where));
        }
        if (raw == Optional.class) {
            Copying content = copyingOf(argumentOf(type, 0, where), where);
            return content == null ? null
                    : (value, copier) -> ((Optional<?>) value).map(held -> content.copy(held, copier));
        }
        if (!holdsState(raw, new HashSet<>(), where)) {
            return null;
        }
        if (raw.isSealed() || raw.isInterface()) {
            if (raw.isSealed()) {
                for (Class<?> permitted : raw.getPermittedSubclasses()) {
                    copyingOf(permitted, where);
                }
            }
            return (value, copier) -> BY_CLASS.get(value.getClass()).copy(value, copier);
        }
        if (raw.isRecord()) {
            Copying known = COPYINGS.get(raw);
            if (known == null) {
                RecordCopying copying = new RecordCopying(raw);
                COPYINGS.put(raw, copying);
                copying.workOut();
                known = copying;
            }
            return known;
        }
        ObjectCopying copying = objectCopyingOf(raw);
        copying.madeAnew = true;
        return copying;
    }

    /** Whether {@code field} always holds the one object its owner's constructor made for it. */
    private static boolean isOwnedObject(Field field) {
        InCopies said = saidOf(field.getType());
        return Modifier.isFinal(field.getModifiers()) && said != null && said.value() == Treatment.COPIED;
    }

    /** What {@code working} works out, with every class it met ready to be copied. */
    private static <T> T workedOut(Supplier<T> working) {
        synchronized (StateCopier.class) {
            Set<Class<?>> known = Set.copyOf(COPYINGS.keySet());
            try {
                T copying = working.get();
                for (Copying met : COPYINGS.values()) {
                    if (met instanceof ObjectCopying object) {
                        object.findMaker();
                    }
                }
                return copying;
            } catch (IllegalStateException e) {
                COPYINGS.keySet().retainAll(known);
                throw e;
            }
        }
    }

    private static synchronized ObjectCopying objectCopyingOf(Class<?> type) {
        ObjectCopying known = (ObjectCopying) COPYINGS.get(type);
        if (known == null) {
            known = new ObjectCopying(type);
            COPYINGS.put(type, known);
            known.workOut();
        }
        return known;
    }

    /** Whether a value of {@code type} can hold anything a copy needs its own of. */
    private static boolean holdsState(Class<?> type, Set<Class<?>> seen, String where) {
        InCopies said = saidOf(type);
        if (said != null) {
            return said.value() == Treatment.COPIED;
        }
        if (CardEffect.class.isAssignableFrom(type) && type.isInterface()) {
            return true;
        }
        if (neverChanges(type) || !seen.add(type)) {
            return false;
        }
        boolean holds = false;
        if (type.isSealed()) {
            for (Class<?> permitted : type.getPermittedSubclasses()) {
                holds |= holdsState(permitted, seen, type.getSimpleName());
            }
            return holds;
        }
        if (type.isRecord()) {
            for (Field component : fieldsOf(type)) {
                Treatment treatment = treatmentOf(component);
                holds |= treatment == Treatment.ELEMENTS_SHARED || treatment != Treatment.SHARED
                        && holdsState(component.getGenericType(), seen, type.getSimpleName() + "." + component.getName());
            }
            return holds;
        }
        throw new IllegalStateException(type.getName() + ", met at " + where + ", doesn't say what copies of a game do "
                + "with it: annotate it with @InCopies");
    }

    private static boolean holdsState(Type type, Set<Class<?>> seen, String where) {
        Class<?> raw = rawTypeOf(type);
        if (Collection.class.isAssignableFrom(raw) || Map.class.isAssignableFrom(raw)) {
            return true;
        }
        return holdsState(raw == Optional.class ? rawTypeOf(argumentOf(type, 0, where)) : raw, seen, where);
    }

    private static boolean neverChanges(Class<?> type) {
        String home = type.getPackageName();
        return CardEffect.class.isAssignableFrom(type) || type.isPrimitive() || Enum.class.isAssignableFrom(type)
                || type == String.class || type == UUID.class || type == Class.class || type == Boolean.class
                || type == Character.class || Number.class.isAssignableFrom(type) && home.equals("java.lang")
                || home.equals("java.util.function") || type.isHidden()
                || home.startsWith(MODEL + ".") && DEFINITIONS.contains(home.substring(MODEL.length() + 1));
    }

    /** What {@code type} or a class it extends says about its copies, or {@code null}. */
    private static InCopies saidOf(Class<?> type) {
        for (Class<?> declaring = type; declaring != null; declaring = declaring.getSuperclass()) {
            InCopies said = declaring.getDeclaredAnnotation(InCopies.class);
            if (said != null) {
                return said;
            }
        }
        return null;
    }

    private static Treatment treatmentOf(Field field) {
        InCopies said = field.getDeclaredAnnotation(InCopies.class);
        return said == null ? Treatment.COPIED : said.value();
    }

    private static List<Field> fieldsOf(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> declaring = type; declaring != null; declaring = declaring.getSuperclass()) {
            for (Field field : declaring.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                    fields.add(field);
                }
            }
        }
        return fields;
    }

    private static Class<?> rawTypeOf(Type type) {
        return switch (type) {
            case Class<?> plain -> plain;
            case ParameterizedType generic -> (Class<?>) generic.getRawType();
            case WildcardType wildcard -> rawTypeOf(wildcard.getUpperBounds()[0]);
            case TypeVariable<?> variable -> rawTypeOf(variable.getBounds()[0]);
            default -> throw new IllegalStateException("No copy is made of a " + type);
        };
    }

    private static Type argumentOf(Type type, int index, String where) {
        if (type instanceof ParameterizedType generic) {
            return generic.getActualTypeArguments()[index];
        }
        throw new IllegalStateException(where + " is a " + type + ", which doesn't say what it holds");
    }

    private interface Access {
        MethodHandle of(Field field) throws IllegalAccessException;
    }

    private static MethodHandle handle(Field field, Access access) {
        try {
            field.setAccessible(true);
            return access.of(field);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Couldn't reach " + field, e);
        }
    }

    private static MethodHandle getter(Field field) {
        return handle(field, LOOKUP::unreflectGetter).asType(MethodType.methodType(Object.class, Object.class));
    }

    private static MethodHandle setter(Field field) {
        return handle(field, LOOKUP::unreflectSetter)
                .asType(MethodType.methodType(void.class, Object.class, Object.class));
    }
}
