package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.DamageModification;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingPreventionRider;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Finds the {@link PreventDamageEffect}s (CR 615.1) or the {@link RedirectDamageEffect}s (CR 614.9) that apply to damage
 * as it would be dealt: the static abilities and the ones a resolved spell or ability put in force as floating effects.
 */
@Component
@RequiredArgsConstructor
public class DamageModifications {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final DamageMatcher damageMatcher;

    /**
     * One effect that applies to a damage event.
     *
     * @param instance     the effect's key among the applicable ones: the object with it and its place there
     * @param sourceName   the object with the effect, as the option that orders it names it: a face-down permanent only
     *                     to the players who may look at it (CR 708.5)
     * @param effect       the effect
     * @param holder       the object with it and its controller, "you"
     * @param floating     the floating effect it is, or {@code null} for a static ability
     * @param amount       how much of this damage it says it prevents or redirects, at least 1
     */
    public record Applicable<E extends DamageModification>(String instance, GameText sourceName, E effect,
                                                           DamageMatcher.Holder holder,
                                                           FloatingContinuousEffect floating, int amount) {

        UUID controllerId() {
            return holder.controllerId();
        }

        /**
         * Whether this and {@code other} are interchangeable: whichever is used first, the same damage is left to prevent
         * or redirect and the same becomes of what they took. How much each still can take makes no difference.
         */
        boolean interchangeableWith(Applicable<E> other) {
            boolean sameAmount = effect.amount().equals(other.effect.amount())
                    || effect.amount() instanceof PreventedAmount.Next
                    && other.effect.amount() instanceof PreventedAmount.Next;
            return sameAmount && effect.damage().equals(other.effect.damage()) && sameDuration(other)
                    && doesTheSame(effect, other.effect)
                    && (Objects.equals(controllerId(), other.controllerId())
                    || rider(effect) == null && effect.damage().namesOnlyObjects());
        }

        /** Both resolved effects lasting as long, or both abilities that don't name the object they are of. */
        private boolean sameDuration(Applicable<E> other) {
            if (floating != null && other.floating != null) {
                return floating.duration() == other.floating.duration();
            }
            return floating == null && other.floating == null && rider(effect) != null
                    && rider(effect).effects().stream().allMatch(DamageModifications::isTheControllers);
        }
    }

    private static PreventionRider rider(DamageModification effect) {
        return effect instanceof PreventDamageEffect prevention ? prevention.rider() : null;
    }

    private static boolean doesTheSame(DamageModification effect, DamageModification other) {
        if (effect instanceof RedirectDamageEffect redirection && other instanceof RedirectDamageEffect otherRedirection) {
            return Objects.equals(redirection.toPermanent(), otherRedirection.toPermanent())
                    && Objects.equals(redirection.toPlayer(), otherRedirection.toPlayer());
        }
        return doesTheSame(rider(effect), rider(other));
    }

    /** Whether it doesn't matter which object {@code effect} is of, only who controls it. */
    private static boolean isTheControllers(CardEffect effect) {
        return effect instanceof GainLifeEffect || effect instanceof MillEffect || effect instanceof CreateTokenEffect
                || effect instanceof DrawCardEffect
                || effect instanceof PutCountersEffect counters
                && counters.subject() instanceof PermanentSubject.Triggering;
    }

    /** Whether two preventions do the same for what they prevent, but for which of two like objects does it. */
    private static boolean doesTheSame(PreventionRider rider, PreventionRider other) {
        if (rider == null || other == null) {
            return rider == other;
        }
        return rider.inForceAs(null, rider.targetId()).equals(other.inForceAs(null, other.targetId()))
                && (rider.card() == null ? other.card() == null
                : other.card() != null && rider.card().getName().equals(other.card().getName()));
    }

    /**
     * An effect in force: a battlefield permanent's active static ability (its own, or one another object grants it), an
     * emblem's, a face-up plane's, whose controller is the planar controller, or a floating one.
     */
    private record InForce<E extends DamageModification>(E effect, DamageMatcher.Holder holder, String id,
                                                         UUID objectId, GameText name,
                                                         FloatingContinuousEffect floating) {
    }

    /** The effects of {@code type} about {@code damage}, {@code amount} of it, whether or not it can be prevented. */
    public <E extends DamageModification> List<Applicable<E>> applicable(GameData gameData, Class<E> type,
                                                                         DamageMatcher.Damage damage, int amount) {
        List<Applicable<E>> found = new ArrayList<>();
        Map<String, Integer> places = new HashMap<>();
        for (InForce<E> inForce : inForce(gameData, type)) {
            int place = places.merge(inForce.id(), 1, Integer::sum);
            if (damage.permanent() != null && inForce.objectId() != null && gameData.ignoresEffectOf(inForce.objectId(),
                    IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, damage.permanentControllerId())
                    || !damageMatcher.matches(gameData, inForce.holder(), inForce.effect().damage(), damage)) {
                continue;
            }
            int affected = Math.min(amount, affected(gameData, inForce, inForce.effect().amount(), amount));
            if (affected > 0) {
                found.add(new Applicable<>(inForce.id() + "#" + place, inForce.name(), inForce.effect(),
                        inForce.holder(), inForce.floating(), affected));
            }
        }
        return found;
    }

    /**
     * {@code applicable} without the "next time" effects not used yet when one of them already took this instance of
     * damage: it takes the rest too, which uses up no other one (CR 615.8).
     */
    static <E extends DamageModification> List<Applicable<E>> withoutOthersOfThisTime(GameData gameData,
                                                                                      List<Applicable<E>> applicable) {
        if (applicable.stream().noneMatch(found -> isUsedInOpenEvent(gameData, found)
                && found.effect().amount() instanceof PreventedAmount.NextTime(PreventedAmount.All ignored))) {
            return applicable;
        }
        return applicable.stream().filter(found -> !(found.effect().amount() instanceof PreventedAmount.NextTime)
                || isUsedInOpenEvent(gameData, found)).toList();
    }

    private static boolean isUsedInOpenEvent(GameData gameData, Applicable<?> effect) {
        return effect.floating() != null && gameData.nextDamageShieldsUsedInOpenEvent.stream()
                .anyMatch(used -> used.id().equals(effect.floating().id()));
    }

    /**
     * Uses up what {@code applied} took: {@code taken} of the next so much damage (CR 615.7), or the next time damage
     * would be dealt (CR 615.8). That is all the damage dealt at once that it is about, from {@code damage}'s source
     * alone unless it is about any source, so it still applies to the rest of that in the open damage event.
     */
    void use(GameData gameData, Applicable<?> applied, DamageMatcher.Damage damage, int taken) {
        FloatingContinuousEffect floating = applied.floating();
        DamageModification effect = applied.effect();
        if (taken <= 0 || !effect.isUsedUp() || isUsedInOpenEvent(gameData, applied)) {
            return;
        }
        if (effect.amount() instanceof PreventedAmount.Next && taken < effect.left()) {
            gameData.reduceShield(floating, effect.reducedBy(taken));
            return;
        }
        gameData.endFloatingEffect(floating);
        if (effect.amount() instanceof PreventedAmount.NextTime
                && PreventionRiders.isDamageEventOpen(gameData, damage.combat())) {
            DamageMatch match = effect.damage();
            gameData.nextDamageShieldsUsedInOpenEvent.add(match.sourceId() != null || match.coversAnySource() ? floating
                    : floating.withEffect(effect.inForceAs(match.withDealerNamed(sourceId(damage)))));
        }
    }

    private static UUID sourceId(DamageMatcher.Damage damage) {
        StackEntry entry = damage.entry();
        return damage.explicitSource() != null ? damage.explicitSource().getId()
                : entry.getSourcePermanentId() != null ? entry.getSourcePermanentId()
                : entry.getEffectiveDamageSourceCard().getId();
    }

    /** What {@code prevention} still does for {@code amount} of {@code damage} it was about (CR 615.5). */
    PendingPreventionRider rider(GameData gameData, Applicable<PreventDamageEffect> prevention,
                                 DamageMatcher.Damage damage, int amount) {
        PreventionRider rider = prevention.effect().rider();
        Permanent source = damage.explicitSource();
        UUID triggeringPermanentId;
        UUID triggeringPlayerId;
        if (rider.each() == PreventionRider.Each.RECIPIENT) {
            triggeringPermanentId = damage.permanent() == null ? null : damage.permanent().getId();
            triggeringPlayerId = damage.permanent() == null ? damage.playerId() : damage.permanentControllerId();
        } else {
            triggeringPermanentId = source != null ? source.getId()
                    : damage.entry() == null ? null : damage.entry().getSourcePermanentId();
            triggeringPlayerId = damage.sourceControllerId();
        }
        boolean counts = rider.sources() == null
                || damageMatcher.isFrom(gameData, prevention.holder(), rider.sources(), damage);
        return new PendingPreventionRider(
                prevention.floating() != null ? prevention.floating().id() : prevention.instance(),
                rider.card() != null ? rider : rider.inForceAs(prevention.holder().card(), null), counts ? amount : 0,
                prevention.controllerId(), prevention.holder().permanentId(), triggeringPermanentId,
                triggeringPlayerId);
    }

    private int affected(GameData gameData, InForce<?> inForce, PreventedAmount how, int amount) {
        return switch (how) {
            case PreventedAmount.All ignored -> amount;
            case PreventedAmount.NextTime next -> affected(gameData, inForce, next.ofIt(), amount);
            case PreventedAmount.Next ignored -> inForce.effect().left();
            case PreventedAmount.Of of -> evaluate(gameData, inForce, of.amount());
            case PreventedAmount.OfTheWhole of -> evaluate(gameData, inForce, of.amount());
            case PreventedAmount.AllBut allBut -> amount - allBut.left();
            case PreventedAmount.HalfRoundedUp ignored -> amount - amount / 2;
            case PreventedAmount.HalfRoundedDown ignored -> amount / 2;
            case PreventedAmount.AllOfAtMost atMost -> amount <= atMost.limit() ? amount : 0;
        };
    }

    private int evaluate(GameData gameData, InForce<?> inForce, DynamicAmount amount) {
        return amountEvaluationService.evaluate(gameData, amount,
                AmountContext.forStaticEffect(inForce.holder().permanent(), inForce.holder().controllerId()));
    }

    private <E extends DamageModification> List<InForce<E>> inForce(GameData gameData, Class<E> type) {
        List<InForce<E>> found = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<E> active : gameQueryService.activeStaticEffects(gameData, type)) {
            // "Loses 'prevent all damage that would be dealt to this creature'" (Glittering Lion, CR 613.1f).
            if (!gameData.removesOwnStaticAbility(active.source().getId(), type)) {
                found.add(ofPermanent(gameData, active));
            }
        }
        // A quoted ability another object grants (Caduceus's equipped creature has "Prevent all damage that would be
        // dealt to this creature") is the recipient's own: "this creature" is the permanent that has it.
        for (GameQueryService.ActiveStaticEffect<E> granted : gameQueryService.grantedStaticEffects(gameData, type)) {
            found.add(ofPermanent(gameData, granted));
        }
        for (int i = 0; i < gameData.emblems.size(); i++) {
            Emblem emblem = gameData.emblems.get(i);
            addOf(type, emblem.staticEffects(), new DamageMatcher.Holder(null, null, emblem.sourceCard(),
                    emblem.controllerId()), "emblem" + i, null, emblem.source(), found);
        }
        if (gameData.planechase != null && gameData.planechase.controllerId != null) {
            for (PlanarObject plane : gameData.planechase.faceUp) {
                Card card = plane.getCard();
                addOf(type, card.getStaticEffects(), new DamageMatcher.Holder(null, null, card,
                                gameData.planechase.controllerId), plane.getId().toString(), plane.getId(),
                        GameText.of(GameText.ObjectRef.visible(card)), found);
            }
        }
        for (FloatingContinuousEffect used : List.copyOf(gameData.nextDamageShieldsUsedInOpenEvent)) {
            if (type.isInstance(used.effect())) {
                found.add(ofFloating(gameData, type, used));
            }
        }
        for (FloatingContinuousEffect floating : gameData.shieldEffects(type)) {
            found.add(ofFloating(gameData, type, floating));
        }
        return found;
    }

    /** A resolved effect: "you" is its controller, and "this creature" the permanent it came from by its id. */
    private <E extends DamageModification> InForce<E> ofFloating(GameData gameData, Class<E> type,
                                                                 FloatingContinuousEffect floating) {
        return new InForce<>(type.cast(floating.effect()),
                new DamageMatcher.Holder(gameQueryService.findPermanentById(gameData, floating.sourcePermanentId()),
                        floating.sourcePermanentId(), null, floating.controllerId()),
                floating.id().toString(), null, GameText.plain(floating.sourceCardName()), floating);
    }

    private static <E extends DamageModification> InForce<E> ofPermanent(
            GameData gameData, GameQueryService.ActiveStaticEffect<E> active) {
        UUID id = active.source().getId();
        return new InForce<>(active.effect(),
                new DamageMatcher.Holder(active.source(), id, active.source().getCard(), active.controllerId()),
                id.toString(), id, GameText.of(FaceDownVisibility.ref(gameData, active.source())), null);
    }

    private static <E extends DamageModification> void addOf(Class<E> type, List<CardEffect> effects,
                                                             DamageMatcher.Holder holder, String id, UUID objectId,
                                                             GameText name, List<InForce<E>> found) {
        for (CardEffect effect : effects) {
            if (type.isInstance(effect)) {
                found.add(new InForce<>(type.cast(effect), holder, id, objectId, name, null));
            }
        }
    }
}
