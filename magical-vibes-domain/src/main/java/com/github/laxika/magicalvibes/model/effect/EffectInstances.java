package com.github.laxika.magicalvibes.model.effect;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Makes new instances of effects. A card binds its effects to target groups by instance, so an object that is given the
 * same ability twice (CR 113.2c) needs each of the two to hold its own effects.
 */
public final class EffectInstances {

    private EffectInstances() {
    }

    /**
     * An effect equal to {@code effect} that shares no effect instance with it: the effects it wraps or lists are new
     * instances too. The parts that hold no effect are shared.
     */
    public static CardEffect newInstanceOf(CardEffect effect) {
        return effect instanceof Record record ? (CardEffect) remake(record, true) : effect;
    }

    private static Object remake(Object value) {
        if (value instanceof List<?> list) {
            List<Object> remade = new ArrayList<>(list.size());
            boolean changed = false;
            for (Object element : list) {
                Object other = remake(element);
                changed |= other != element;
                remade.add(other);
            }
            return changed ? Collections.unmodifiableList(remade) : list;
        }
        return value instanceof Record record ? remake(record, value instanceof CardEffect) : value;
    }

    /** {@code record} with new instances of the effects in it, made anew without any when {@code always}. */
    private static Record remake(Record record, boolean always) {
        RecordComponent[] components = record.getClass().getRecordComponents();
        Object[] values = new Object[components.length];
        boolean changed = always;
        for (int i = 0; i < components.length; i++) {
            Object value = read(components[i], record);
            values[i] = remake(value);
            changed |= values[i] != value;
        }
        return changed ? create(record, components, values) : record;
    }

    private static Object read(RecordComponent component, Record record) {
        try {
            Method accessor = component.getAccessor();
            accessor.setAccessible(true);
            return accessor.invoke(record);
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Can't read " + component, e);
        }
    }

    private static Record create(Record record, RecordComponent[] components, Object[] values) {
        try {
            Constructor<?> constructor = record.getClass().getDeclaredConstructor(
                    Stream.of(components).map(RecordComponent::getType).toArray(Class<?>[]::new));
            constructor.setAccessible(true);
            return (Record) constructor.newInstance(values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Can't make another " + record.getClass().getName(), e);
        }
    }
}
