package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PreventedAmount;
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
     * @param controllerId its controller
     * @param floating     the floating effect it is, or {@code null} for a static ability
     * @param prevented    how much of this damage it says it prevents, at least 1
     */
    public record Applicable(String instance, GameText sourceName, PreventDamageEffect effect, UUID controllerId,
                             FloatingContinuousEffect floating, int prevented) {

        /** Whether this and {@code other} are interchangeable shields: using either leaves the same game. */
        boolean interchangeableWith(Applicable other) {
            return floating != null && other.floating != null && effect.equals(other.effect)
                    && Objects.equals(controllerId, other.controllerId)
                    && floating.duration() == other.floating.duration();
        }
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
                        inForce.holder().controllerId(), inForce.floating(), prevented));
            }
        }
        return found;
    }

    private int prevented(GameData gameData, InForce inForce, int amount) {
        return switch (inForce.effect().amount()) {
            case PreventedAmount.All ignored -> amount;
            case PreventedAmount.NextTime ignored -> amount;
            case PreventedAmount.Next ignored -> throw new IllegalStateException(
                    "\"The next N damage\" is a shield once resolved: " + inForce.effect());
            case PreventedAmount.Of of -> amountEvaluationService.evaluate(gameData, of.amount(),
                    AmountContext.forStaticEffect(inForce.holder().permanent(), inForce.holder().controllerId()));
            case PreventedAmount.AllBut allBut -> amount - allBut.left();
            case PreventedAmount.HalfRoundedUp ignored -> amount - amount / 2;
            case PreventedAmount.AllOfAtMost atMost -> amount <= atMost.limit() ? amount : 0;
        };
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
