package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.service.effect.normalfx.ConjureCardsEffectHandler;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pins what {@code ConjureCardsEffect.atRandomWithManaValue} picks from: a random creature can have enters effects or
 * a toughness that interfere with a test, so a test pins each type and mana value to the printings it wants and
 * restores the engine's picks afterwards ({@link #restore()}, e.g. in an {@code @AfterEach}).
 */
public final class ConjureCandidates {

    private final Map<Object, List<CardPrinting>> candidates;
    private final Map<Object, List<CardPrinting>> previous = new HashMap<>();

    @SuppressWarnings("unchecked")
    private ConjureCandidates() {
        var handler = GameTestEngineContext.get().getBean(ConjureCardsEffectHandler.class);
        try {
            Field field = ConjureCardsEffectHandler.class.getDeclaredField("printingsByTypeAndManaValue");
            field.setAccessible(true);
            candidates = (Map<Object, List<CardPrinting>>) field.get(handler);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ConjureCardsEffectHandler no longer caches its random picks", e);
        }
    }

    /** A new set of pins, none made yet. */
    public static ConjureCandidates pinning() {
        return new ConjureCandidates();
    }

    /** Makes a random {@code type} card with mana value {@code manaValue} always {@code printing}. */
    public ConjureCandidates pin(CardType type, int manaValue, CardPrinting printing) {
        Object key = key(type, manaValue);
        List<CardPrinting> before = candidates.put(key, List.of(printing));
        previous.putIfAbsent(key, before);
        return this;
    }

    /** Puts back the picks every pin replaced. */
    public void restore() {
        previous.forEach((key, before) -> {
            if (before == null) {
                candidates.remove(key);
            } else {
                candidates.put(key, before);
            }
        });
        previous.clear();
    }

    private static Object key(CardType type, int manaValue) {
        try {
            Class<?> keyType = Class.forName(ConjureCardsEffectHandler.class.getName() + "$TypeAndManaValue");
            Constructor<?> constructor = keyType.getDeclaredConstructor(CardType.class, int.class);
            constructor.setAccessible(true);
            return constructor.newInstance(type, manaValue);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ConjureCardsEffectHandler no longer keys its picks by type and mana value",
                    e);
        }
    }
}
