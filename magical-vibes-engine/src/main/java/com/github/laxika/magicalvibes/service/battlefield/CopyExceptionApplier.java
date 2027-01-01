package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.SourceMatchesPermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Applies the exceptions to a copy ("except it's a 4/4 black Zombie", {@link CopyExceptions}) to a card that has just been
 * given the copied values, so that they are part of its copiable values (CR 707.9a, 707.9b).
 */
public final class CopyExceptionApplier {

    private CopyExceptionApplier() {
    }

    /**
     * Applies {@code exceptions} to {@code copy}.
     *
     * @param copy the card with the copied values, changed in place
     * @param own  the card the copier was before, whose values an exception may keep (CR 707.9c)
     */
    public static void apply(Card copy, Card own, CopyExceptions exceptions) {
        if (exceptions.name() != null) {
            copy.setName(exceptions.name());
        }
        if (exceptions.noManaCost()) {
            copy.setManaCost("");
        }
        if (exceptions.startingLoyalty() != null) {
            copy.setLoyalty(exceptions.startingLoyalty());
        }
        applyPowerToughness(copy, own, exceptions);
        applyColors(copy, own, exceptions);
        applySupertypes(copy, exceptions);
        applyTypes(copy, exceptions);
        if (!exceptions.withoutEffects().isEmpty()) {
            copy.removeEffectsIf(copied -> exceptions.withoutEffects().contains(copied.getClass()));
        }
        exceptions.withoutKeywords().forEach(copy::removeKeyword);
        addKeywords(copy, exceptions.addedKeywords());
        for (Ability ability : exceptions.addedAbilities()) {
            if (ability instanceof ActivatedAbility activated) {
                copy.addActivatedAbility(activated);
            } else {
                copy.addAbility(ability);
            }
        }
    }

    private static void applyPowerToughness(Card copy, Card own, CopyExceptions exceptions) {
        if (exceptions.power() == null && !exceptions.keepsPowerToughness()) {
            return;
        }
        copy.setPower(exceptions.keepsPowerToughness() ? own.getPower() : exceptions.fixedPower());
        copy.setToughness(exceptions.keepsPowerToughness() ? own.getToughness() : exceptions.fixedToughness());
        // An ability that defines its power and toughness isn't copied (CR 707.9d).
        copy.removeAbilityEffectsIf((ability, effect) -> !(ability instanceof ActivatedAbility)
                && effect.isPowerToughnessDefining());
    }

    private static void applyColors(Card copy, Card own, CopyExceptions exceptions) {
        if (exceptions.keepsColor()) {
            copy.setColor(own.getColor());
            copy.setColors(own.getColors());
        } else if (exceptions.colors() != null) {
            setColors(copy, exceptions.colors());
        }
        if (exceptions.keepsColor() || exceptions.colors() != null) {
            // An ability that defines its color isn't copied (CR 707.9d).
            copy.removeKeyword(Keyword.DEVOID);
            removeStaticEffects(copy, CopyExceptionApplier::definesOwnColor);
        }
        if (!exceptions.addedColors().isEmpty()) {
            Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
            colors.addAll(copy.getColors());
            if (copy.getColor() != null) {
                colors.add(copy.getColor());
            }
            colors.addAll(exceptions.addedColors());
            setColors(copy, List.copyOf(colors));
        }
    }

    private static void setColors(Card copy, List<CardColor> colors) {
        copy.setColors(colors);
        copy.setColor(colors.size() == 1 ? colors.getFirst() : null);
    }

    private static void applySupertypes(Card copy, CopyExceptions exceptions) {
        if (exceptions.addedSupertypes().isEmpty() && exceptions.removedSupertypes().isEmpty()) {
            return;
        }
        Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
        supertypes.addAll(copy.getSupertypes());
        supertypes.removeAll(exceptions.removedSupertypes());
        supertypes.addAll(exceptions.addedSupertypes());
        copy.setSupertypes(supertypes);
    }

    /**
     * The card types the copy is given replace the copied ones, and a subtype of none of its card types goes with the
     * type it lost (CR 205.1a). Creature types it is given replace only its creature types. A subtype it has in addition
     * is one it can have (CR 205.3d): a copy of a land becomes no Zombie.
     */
    private static void applyTypes(Card copy, CopyExceptions exceptions) {
        Set<CardType> types = EnumSet.noneOf(CardType.class);
        if (exceptions.cardTypes().isEmpty()) {
            types.addAll(copy.getAdditionalTypes());
            types.addAll(exceptions.addedCardTypes());
        } else {
            types.addAll(exceptions.cardTypes());
            copy.setType(types.iterator().next());
        }
        types.remove(copy.getType());
        copy.setAdditionalTypes(types);

        List<CardSubtype> subtypes = new ArrayList<>(copy.getSubtypes());
        if (!exceptions.cardTypes().isEmpty()) {
            subtypes.removeIf(subtype -> !canHave(copy, subtype));
        }
        if (!exceptions.creatureTypes().isEmpty()) {
            subtypes.removeIf(CardSubtype::isCreatureType);
            subtypes.addAll(exceptions.creatureTypes());
            // Changeling or "this is every creature type" isn't copied (CR 707.9d).
            copy.removeKeyword(Keyword.CHANGELING);
            removeStaticEffects(copy, PermanentCopierService::definesOwnCreatureTypes);
        }
        for (CardSubtype added : exceptions.addedSubtypes()) {
            if (canHave(copy, added) && !subtypes.contains(added)) {
                subtypes.add(added);
            }
        }
        copy.setSubtypes(subtypes);
    }

    private static boolean canHave(Card copy, CardSubtype subtype) {
        return subtype.isSubtypeOf(copy.getType())
                || copy.getAdditionalTypes().stream().anyMatch(subtype::isSubtypeOf);
    }

    private static void addKeywords(Card copy, Set<Keyword> added) {
        if (added.isEmpty()) {
            return;
        }
        if (added.contains(Keyword.DETHRONE) && copy.getKeywords().contains(Keyword.DETHRONE)) {
            // A second dethrone (CR 702.105b): "whenever this creature attacks the player with the most life or
            // tied for most life" is the trigger event, while the copy still has dethrone.
            copy.addTrigger(Triggers.attacks(),
                    TriggerOptions.DEFAULT.withEventCondition(new SourceMatchesPermanentPredicate(
                            new PermanentAllOfPredicate(List.of(
                                    new PermanentAttacksPlayerWithMostLifePredicate(),
                                    new PermanentHasKeywordPredicate(Keyword.DETHRONE))))),
                    PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
        }
        Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
        keywords.addAll(copy.getKeywords());
        keywords.addAll(added);
        copy.setKeywords(keywords);
    }

    private static void removeStaticEffects(Card copy, Predicate<CardEffect> removed) {
        copy.removeAbilityEffectsIf((ability, effect) -> ability instanceof StaticAbility && removed.test(effect));
    }

    /** "This is [color]" or "this is all colors": a static ability of a card that defines its own color (CR 604.3a). */
    private static boolean definesOwnColor(CardEffect effect) {
        return effect instanceof GrantColorEffect grant && grant.subject() instanceof PermanentSubject.Source
                && grant.filter() == null && !grant.ofChosenColor();
    }
}
