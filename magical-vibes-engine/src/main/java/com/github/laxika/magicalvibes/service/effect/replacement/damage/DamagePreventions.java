package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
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
 * Finds the {@link PreventDamageEffect}s that apply to damage as it would be dealt (CR 615.1): the static abilities and
 * the ones a resolved spell or ability put in force as floating effects.
 */
@Component
@RequiredArgsConstructor
public class DamagePreventions {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final DamageMatcher damageMatcher;

    /**
     * One prevention that applies to a damage event.
     *
     * @param instance     the effect's key among the applicable ones: the object with it and its place there
     * @param sourceName   the object with the effect, as the option that orders it names it: a face-down permanent only
     *                     to the players who may look at it (CR 708.5)
     * @param effect       the effect
     * @param holder       the object with it and its controller, "you"
     * @param floating     the floating effect it is, or {@code null} for a static ability
     * @param prevented    how much of this damage it says it prevents, at least 1
     */
    public record Applicable(String instance, GameText sourceName, PreventDamageEffect effect,
                             DamageMatcher.Holder holder, FloatingContinuousEffect floating, int prevented) {

        UUID controllerId() {
            return holder.controllerId();
        }

        /**
         * Whether this and {@code other} are interchangeable shields: whichever is used first, the same damage is left
         * to prevent and the same is done for what they prevented. How much each can still prevent makes no difference.
         */
        boolean interchangeableWith(Applicable other) {
            if (!sameDuration(other) || !doesTheSame(effect.rider(), other.effect.rider())
                    || !effect.damage().equals(other.effect.damage())) {
                return false;
            }
            boolean sameAmount = effect.amount().equals(other.effect.amount())
                    || effect.amount() instanceof PreventedAmount.Next
                    && other.effect.amount() instanceof PreventedAmount.Next;
            return sameAmount && (Objects.equals(controllerId(), other.controllerId())
                    || effect.rider() == null && effect.damage().namesOnlyObjects());
        }

        /** Both resolved effects lasting as long, or both abilities that don't name the object they are of. */
        private boolean sameDuration(Applicable other) {
            if (floating != null && other.floating != null) {
                return floating.duration() == other.floating.duration();
            }
            return floating == null && other.floating == null && effect.rider() != null
                    && effect.rider().effects().stream().allMatch(DamagePreventions::isTheControllers);
        }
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
    private record InForce(PreventDamageEffect effect, DamageMatcher.Holder holder, String id,
                           UUID objectId, GameText name, FloatingContinuousEffect floating) {
    }

    /** The effects about {@code damage}, {@code amount} of it, whether or not it can be prevented. */
    public List<Applicable> applicable(GameData gameData, DamageMatcher.Damage damage, int amount) {
        List<Applicable> found = new ArrayList<>();
        Map<String, Integer> places = new HashMap<>();
        for (InForce inForce : inForce(gameData)) {
            int place = places.merge(inForce.id(), 1, Integer::sum);
            if (damage.permanent() != null && inForce.objectId() != null && gameData.ignoresEffectOf(inForce.objectId(),
                    IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, damage.permanentControllerId())
                    || !damageMatcher.matches(gameData, inForce.holder(), inForce.effect().damage(), damage)) {
                continue;
            }
            int prevented = Math.min(amount, prevented(gameData, inForce, amount));
            if (prevented > 0) {
                found.add(new Applicable(inForce.id() + "#" + place, inForce.name(), inForce.effect(),
                        inForce.holder(), inForce.floating(), prevented));
            }
        }
        // The rest of an instance of damage a "next time" prevention already prevented uses up no other one (CR 615.8).
        if (found.stream().anyMatch(prevention -> isUsedInOpenEvent(gameData, prevention)
                && prevention.effect().amount() instanceof PreventedAmount.NextTime(PreventedAmount.All ignored))) {
            found.removeIf(prevention -> prevention.effect().amount() instanceof PreventedAmount.NextTime
                    && !isUsedInOpenEvent(gameData, prevention));
        }
        return found;
    }

    private static boolean isUsedInOpenEvent(GameData gameData, Applicable prevention) {
        return prevention.floating() != null && gameData.nextDamageShieldsUsedInOpenEvent.stream()
                .anyMatch(used -> used.id().equals(prevention.floating().id()));
    }

    /**
     * Uses up what {@code prevention} prevented: {@code prevented} of the next so much damage (CR 615.7), or the next
     * time {@code damage}'s source would deal damage (CR 615.8), which is all the damage it deals at once, so the
     * prevention still applies to the rest of that in the open damage event.
     */
    void use(GameData gameData, Applicable prevention, DamageMatcher.Damage damage, int prevented) {
        FloatingContinuousEffect floating = prevention.floating();
        if (prevented <= 0 || !prevention.effect().isUsedUp() || isUsedInOpenEvent(gameData, prevention)) {
            return;
        }
        PreventDamageEffect effect = prevention.effect();
        if (effect.amount() instanceof PreventedAmount.Next && prevented < effect.left()) {
            gameData.reduceShield(floating, effect.reducedBy(prevented));
            return;
        }
        gameData.endFloatingEffect(floating);
        if (effect.amount() instanceof PreventedAmount.NextTime
                && PreventionRiders.isDamageEventOpen(gameData, damage.combat())) {
            gameData.nextDamageShieldsUsedInOpenEvent.add(effect.damage().sourceId() != null ? floating
                    : floating.withEffect(effect.inForceAs(effect.damage().withDealerNamed(sourceId(damage)))));
        }
    }

    private static UUID sourceId(DamageMatcher.Damage damage) {
        StackEntry entry = damage.entry();
        return damage.explicitSource() != null ? damage.explicitSource().getId()
                : entry.getSourcePermanentId() != null ? entry.getSourcePermanentId()
                : entry.getEffectiveDamageSourceCard().getId();
    }

    /** What {@code prevention} still does for {@code amount} of {@code damage} it was about (CR 615.5). */
    PendingPreventionRider rider(GameData gameData, Applicable prevention, DamageMatcher.Damage damage, int amount) {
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

    private int prevented(GameData gameData, InForce inForce, int amount) {
        return prevented(gameData, inForce, inForce.effect().amount(), amount);
    }

    private int prevented(GameData gameData, InForce inForce, PreventedAmount how, int amount) {
        return switch (how) {
            case PreventedAmount.All ignored -> amount;
            case PreventedAmount.NextTime next -> prevented(gameData, inForce, next.ofIt(), amount);
            case PreventedAmount.Next ignored -> inForce.effect().left();
            case PreventedAmount.Of of -> evaluate(gameData, inForce, of.amount());
            case PreventedAmount.OfTheWhole of -> evaluate(gameData, inForce, of.amount());
            case PreventedAmount.AllBut allBut -> amount - allBut.left();
            case PreventedAmount.HalfRoundedUp ignored -> amount - amount / 2;
            case PreventedAmount.HalfRoundedDown ignored -> amount / 2;
            case PreventedAmount.AllOfAtMost atMost -> amount <= atMost.limit() ? amount : 0;
        };
    }

    private int evaluate(GameData gameData, InForce inForce, DynamicAmount amount) {
        return amountEvaluationService.evaluate(gameData, amount,
                AmountContext.forStaticEffect(inForce.holder().permanent(), inForce.holder().controllerId()));
    }

    private List<InForce> inForce(GameData gameData) {
        List<InForce> found = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<PreventDamageEffect> active
                : gameQueryService.activeStaticEffects(gameData, PreventDamageEffect.class)) {
            // "Loses 'prevent all damage that would be dealt to this creature'" (Glittering Lion, CR 613.1f).
            if (!gameData.removesOwnStaticAbility(active.source().getId(), PreventDamageEffect.class)) {
                found.add(ofPermanent(gameData, active));
            }
        }
        // A quoted ability another object grants (Caduceus's equipped creature has "Prevent all damage that would be
        // dealt to this creature") is the recipient's own: "this creature" is the permanent that has it.
        for (GameQueryService.ActiveStaticEffect<PreventDamageEffect> granted
                : gameQueryService.grantedStaticEffects(gameData, PreventDamageEffect.class)) {
            found.add(ofPermanent(gameData, granted));
        }
        for (int i = 0; i < gameData.emblems.size(); i++) {
            Emblem emblem = gameData.emblems.get(i);
            addOf(emblem.staticEffects(), new DamageMatcher.Holder(null, null, emblem.sourceCard(), emblem.controllerId()),
                    "emblem" + i, null, emblem.source(), found);
        }
        if (gameData.planechase != null && gameData.planechase.controllerId != null) {
            for (PlanarObject plane : gameData.planechase.faceUp) {
                Card card = plane.getCard();
                addOf(card.getStaticEffects(), new DamageMatcher.Holder(null, null, card, gameData.planechase.controllerId),
                        plane.getId().toString(), plane.getId(), GameText.of(GameText.ObjectRef.visible(card)), found);
            }
        }
        for (FloatingContinuousEffect used : List.copyOf(gameData.nextDamageShieldsUsedInOpenEvent)) {
            if (used.effect() instanceof PreventDamageEffect) {
                found.add(ofFloating(gameData, used));
            }
        }
        for (FloatingContinuousEffect floating : gameData.shieldEffects(PreventDamageEffect.class)) {
            found.add(ofFloating(gameData, floating));
        }
        return found;
    }

    /** A resolved effect: "you" is its controller, and "this creature" the permanent it came from by its id. */
    private InForce ofFloating(GameData gameData, FloatingContinuousEffect floating) {
        return new InForce((PreventDamageEffect) floating.effect(),
                new DamageMatcher.Holder(gameQueryService.findPermanentById(gameData, floating.sourcePermanentId()),
                        floating.sourcePermanentId(), null, floating.controllerId()),
                floating.id().toString(), null, GameText.plain(floating.sourceCardName()), floating);
    }

    private static InForce ofPermanent(GameData gameData,
                                       GameQueryService.ActiveStaticEffect<PreventDamageEffect> active) {
        UUID id = active.source().getId();
        return new InForce(active.effect(),
                new DamageMatcher.Holder(active.source(), id, active.source().getCard(), active.controllerId()),
                id.toString(), id, GameText.of(FaceDownVisibility.ref(gameData, active.source())), null);
    }

    private static void addOf(List<CardEffect> effects, DamageMatcher.Holder holder, String id, UUID objectId,
                              GameText name, List<InForce> found) {
        for (CardEffect effect : effects) {
            if (effect instanceof PreventDamageEffect prevention) {
                found.add(new InForce(prevention, holder, id, objectId, name, null));
            }
        }
    }
}
