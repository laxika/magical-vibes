package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ResolvePendingExileReturnEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetPlayerCommandersToCommandZoneEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The permanent moves the delayed triggered abilities that wait for a step will make when it begins ("exile them at
 * the beginning of the next end step", "destroy it at end of combat"): one for each permanent such an ability is about,
 * read from its verb (an exile, sacrifice, destroy, return to hand or to the command zone of
 * {@code Subjects.triggeringAll()}) and its step.
 */
public final class DelayedPermanentMoves {

    private DelayedPermanentMoves() {
    }

    /** Every permanent move a waiting delayed ability will make, in the order the abilities were made. */
    public static List<DelayedPermanentAction> waiting(GameData gameData) {
        List<DelayedPermanentAction> moves = new ArrayList<>();
        for (TemporaryGlobalTriggeredAbility delayed : gameData.temporaryGlobalTriggeredAbilities) {
            DelayedPermanentActionKind kind = kind(delayed);
            if (kind == null) {
                continue;
            }
            List<CardEffect> effects = effects(delayed);
            boolean cannotBeRegenerated = effects.getFirst() instanceof DestroyTargetPermanentEffect destroy
                    && destroy.cannotBeRegenerated();
            boolean currentControllerSacrifices = effects.getFirst() instanceof SacrificeSelfEffect sacrifice
                    && sacrifice.sacrificer() instanceof PlayerSubject.ControllerOf;
            boolean returnsSource = effects.getFirst() instanceof SacrificeSelfEffect && effects.size() > 1;
            for (UUID permanentId : delayed.referents().permanentIds()) {
                moves.add(new DelayedPermanentAction(permanentId, kind, cannotBeRegenerated, returnsSource,
                        currentControllerSacrifices));
            }
        }
        return moves;
    }

    /** The waiting permanent moves of {@code kind}. */
    public static List<DelayedPermanentAction> waiting(GameData gameData, DelayedPermanentActionKind kind) {
        return waiting(gameData).stream().filter(action -> action.kind() == kind).toList();
    }

    /**
     * A return of exiled cards a waiting delayed ability will make: {@code cards}, the exiled cards it is about that are
     * still in exile, the first of them {@link #card()}.
     */
    public record WaitingExileReturn(TemporaryGlobalTriggeredAbility ability, List<Card> cards) {

        /** The first card it returns. */
        public Card card() {
            return cards.getFirst();
        }

        /** The put that returns the cards; {@code null} for an older engine-built exile return. */
        public PutCardsOntoBattlefieldEffect put() {
            return effects(ability).stream()
                    .filter(PutCardsOntoBattlefieldEffect.class::isInstance)
                    .map(PutCardsOntoBattlefieldEffect.class::cast)
                    .findFirst().orElse(null);
        }
    }

    /**
     * The returns of exiled cards the waiting delayed abilities will make, in the order the abilities were made: each
     * ability that puts the exiled cards it is about onto the battlefield ({@code PutCardsOntoBattlefieldEffect} over
     * {@code Subjects.cardsThisWay(StepKind.EXILE)}) or resolves an older engine-built exile return, about at least one
     * card still in exile.
     */
    public static List<WaitingExileReturn> waitingExileReturns(GameData gameData) {
        List<WaitingExileReturn> returns = new ArrayList<>();
        for (TemporaryGlobalTriggeredAbility delayed : gameData.temporaryGlobalTriggeredAbilities) {
            List<CardEffect> effects = effects(delayed);
            List<Card> cards = new ArrayList<>();
            if (effects.stream().anyMatch(effect -> effect instanceof PutCardsOntoBattlefieldEffect put
                    && put.cards() instanceof CardSubject.CardsThisWay way && way.kind() == StepKind.EXILE)) {
                delayed.referents().cardIds().stream()
                        .map(gameData::findExiledCard)
                        .filter(Objects::nonNull)
                        .forEach(exiled -> cards.add(exiled.card()));
            }
            for (CardEffect effect : effects) {
                if (effect instanceof ResolvePendingExileReturnEffect resolve) {
                    cards.add(resolve.pending().card());
                    cards.addAll(resolve.pending().additionalCards());
                }
            }
            if (!cards.isEmpty()) {
                returns.add(new WaitingExileReturn(delayed, List.copyOf(cards)));
            }
        }
        return returns;
    }

    /** The waiting delayed abilities that make at least one permanent move. */
    public static List<TemporaryGlobalTriggeredAbility> abilities(GameData gameData) {
        return gameData.temporaryGlobalTriggeredAbilities.stream()
                .filter(delayed -> kind(delayed) != null)
                .toList();
    }

    private static List<CardEffect> effects(TemporaryGlobalTriggeredAbility delayed) {
        return delayed.ability().effects().stream().map(EffectRegistration::effect).toList();
    }

    /** The move {@code delayed} makes, read from its first verb and its step; {@code null} for none. */
    private static DelayedPermanentActionKind kind(TemporaryGlobalTriggeredAbility delayed) {
        if (delayed.ability().conditions().size() != 1
                || !(delayed.ability().conditions().getFirst().trigger() instanceof StepTrigger step)) {
            return null;
        }
        List<CardEffect> effects = effects(delayed);
        if (effects.isEmpty()) {
            return null;
        }
        DelayedPermanentActionKind.Op op = switch (effects.getFirst()) {
            case ExileTargetPermanentEffect exile when aboutAll(exile.subject()) ->
                    effects.size() > 1 && effects.get(1) instanceof AllowPlayCardsFromExileEffect permission
                            && permission.warped()
                            ? DelayedPermanentActionKind.Op.EXILE_WARPED : DelayedPermanentActionKind.Op.EXILE;
            case SacrificeSelfEffect sacrifice when aboutAll(sacrifice.subject()) ->
                    DelayedPermanentActionKind.Op.SACRIFICE;
            case DestroyTargetPermanentEffect destroy when aboutAll(destroy.subject()) ->
                    DelayedPermanentActionKind.Op.DESTROY;
            case ReturnToHandEffect bounce when aboutAll(bounce.subject()) ->
                    DelayedPermanentActionKind.Op.RETURN_TO_HAND;
            case ReturnTargetPlayerCommandersToCommandZoneEffect commandZone when aboutAll(commandZone.subject()) ->
                    DelayedPermanentActionKind.Op.RETURN_TO_COMMAND_ZONE;
            default -> null;
        };
        if (op == null) {
            return null;
        }
        for (DelayedPermanentActionKind kind : DelayedPermanentActionKind.values()) {
            if (kind.op() == op && kind.moment() == step.moment()) {
                return kind;
            }
        }
        return null;
    }

    private static boolean aboutAll(PermanentSubject subject) {
        return subject instanceof PermanentSubject.TriggeringAll;
    }
}
