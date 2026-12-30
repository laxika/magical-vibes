package com.github.laxika.magicalvibes.model.effect;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which types of static effect a list of static effects can answer for, so that a question about one type passes over
 * every object that has none of it without judging the object.
 *
 * @param own     the classes of the effects themselves, those inside a condition or a sequence instead of the wrapper
 * @param granted the types the effects can have permanents have ({@link CardEffect#grantedStaticEffectTypes()})
 * @param rareInputs what their conditions ask about that a layered board depends on only for them
 */
public record StaticEffectTypes(Set<Class<? extends CardEffect>> own, Set<Class<? extends CardEffect>> granted,
                                Set<RareBoardInput> rareInputs) {

    public static final StaticEffectTypes NONE = new StaticEffectTypes(Set.of(), Set.of(), Set.of());

    public StaticEffectTypes {
        own = Set.copyOf(own);
        granted = Set.copyOf(granted);
    }

    public static StaticEffectTypes of(List<? extends CardEffect> effects) {
        if (effects.isEmpty()) {
            return NONE;
        }
        Set<Class<? extends CardEffect>> own = new HashSet<>();
        Set<Class<? extends CardEffect>> granted = new HashSet<>();
        for (CardEffect effect : effects) {
            addOwn(effect, own);
            granted.addAll(effect.grantedStaticEffectTypes());
        }
        return new StaticEffectTypes(own, granted, RareBoardInput.readBy(effects));
    }

    /** Every type an object can answer for once it was given {@code effect}: its own, and what it grants in turn. */
    public static Set<Class<? extends CardEffect>> givenWith(CardEffect effect) {
        Set<Class<? extends CardEffect>> types = new HashSet<>(effect.grantedStaticEffectTypes());
        addOwn(effect, types);
        return types;
    }

    /** Whether an effect in the list can be of {@code type}. */
    public boolean mayHold(Class<? extends CardEffect> type) {
        for (Class<? extends CardEffect> held : own) {
            if (type.isAssignableFrom(held)) {
                return true;
            }
        }
        return false;
    }

    /** Whether an effect in the list can have a permanent have an effect of {@code type}. */
    public boolean mayGrant(Class<? extends CardEffect> type) {
        return mayGrant(granted, type);
    }

    /**
     * Whether {@code type} is among {@code granted}. A granted type may be a supertype of the effects really granted
     * ({@link ProtectionGrantingEffect}), so it also stands for each of its subtypes.
     */
    public static boolean mayGrant(Set<Class<? extends CardEffect>> granted, Class<? extends CardEffect> type) {
        for (Class<? extends CardEffect> grant : granted) {
            if (type.isAssignableFrom(grant) || grant.isAssignableFrom(type)) {
                return true;
            }
        }
        return false;
    }

    private static void addOwn(CardEffect effect, Set<Class<? extends CardEffect>> own) {
        if (effect instanceof ConditionalEffect conditional) {
            addOwn(conditional.wrapped(), own);
        } else if (effect instanceof EnchantedPermanentConditionalEffect conditional) {
            if (conditional.ifMatch() != null) addOwn(conditional.ifMatch(), own);
            if (conditional.ifNotMatch() != null) addOwn(conditional.ifNotMatch(), own);
        } else if (effect instanceof SequenceEffect sequence) {
            sequence.steps().forEach(step -> addOwn(step, own));
        } else {
            own.add(effect.getClass());
        }
    }
}
