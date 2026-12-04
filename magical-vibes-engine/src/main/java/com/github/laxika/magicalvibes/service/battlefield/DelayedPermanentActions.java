package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetPlayerCommandersToCommandZoneEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Creates the delayed triggered ability an engine mechanic makes to move a permanent when a step begins ("exile them at
 * the beginning of the next end step" of tokens, warp, blitz, unearth, "sacrifice it at end of combat"; CR 603.7a): an
 * ordinary delayed triggered ability about the permanent, whose effect is the verb of the move over
 * {@code Subjects.triggeringAll()}, so it does nothing to a permanent that left the battlefield by then (CR 603.7c).
 * Everything one resolution of one source schedules for the same step and move is one delayed ability about all of
 * those permanents, moved as one event; another resolution of the same source creates another one.
 */
public final class DelayedPermanentActions {

    private DelayedPermanentActions() {
    }

    /**
     * Schedules {@code action} as {@code entry}'s delayed ability, controlled by its controller, with its source
     * (CR 603.7d, 603.7e), triggering at {@code player}'s step: {@link ActivePlayer#ANY} for "the next", {@link
     * ActivePlayer#YOU} for "your next".
     */
    public static void schedule(GameData gameData, StackEntry entry, DelayedPermanentAction action,
                                ActivePlayer player) {
        schedule(gameData, entry.getControllerId(), entry.getCard(), entry.getSourcePermanentId(), action, player);
    }

    /**
     * Schedules {@code action} as a delayed ability of {@code permanent}'s own, for a permanent that was put onto the
     * battlefield with the delayed move built in ("sacrifice it at the beginning of the next end step" of a token
     * Choreographed Sparks made): its source is the permanent, controlled by {@code controllerId}.
     */
    public static void scheduleOwn(GameData gameData, UUID controllerId, Permanent permanent,
                                   DelayedPermanentAction action, ActivePlayer player) {
        schedule(gameData, controllerId, permanent.getCard(), permanent.getId(), action, player);
    }

    /**
     * Schedules {@code action} for {@code permanent}: as the delayed ability of the spell or ability resolving now, or
     * whose resolution waits for the choice that is completing, when there is one (CR 603.7d), else as
     * {@code permanent}'s own, controlled by {@code controllerId}.
     */
    public static void scheduleForResolution(GameData gameData, UUID controllerId, Permanent permanent,
                                             DelayedPermanentAction action, ActivePlayer player) {
        StackEntry resolving = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
        if (resolving != null && resolving.getCard() != null) {
            schedule(gameData, resolving, action, player);
        } else {
            scheduleOwn(gameData, controllerId, permanent, action, player);
        }
    }

    /**
     * Schedules {@code action} as the delayed ability of the source {@code sourceCard} and {@code sourcePermanentId}
     * (or none), controlled by {@code controllerId}, triggering at {@code player}'s step.
     */
    public static void schedule(GameData gameData, UUID controllerId, Card sourceCard, UUID sourcePermanentId,
                                DelayedPermanentAction action, ActivePlayer player) {
        long resolution = gameData.resolutionOrdinal;
        StepTrigger step = new StepTrigger(action.kind().moment(), player);
        TriggeredAbility ability = new TriggeredAbility(step, effects(action));
        List<TemporaryGlobalTriggeredAbility> abilities = gameData.temporaryGlobalTriggeredAbilities;
        synchronized (abilities) {
            for (int i = 0; i < abilities.size(); i++) {
                TemporaryGlobalTriggeredAbility existing = abilities.get(i);
                if (!sharesResolution(existing, controllerId, sourceCard, sourcePermanentId, ability, resolution)) {
                    continue;
                }
                if (!existing.referents().permanentIds().contains(action.permanentId())) {
                    List<UUID> permanentIds = new ArrayList<>(existing.referents().permanentIds());
                    permanentIds.add(action.permanentId());
                    abilities.set(i, existing.withReferents(existing.referents().withPermanentIds(permanentIds)));
                }
                return;
            }
            DelayedReferents referents = DelayedReferents.permanents(List.of(action.permanentId())).madeBy(resolution);
            if (action.returnsSourceIfSacrificed()) {
                referents = referents.withStepResults(sourceInItsExile(gameData, sourceCard));
            }
            abilities.add(TemporaryGlobalTriggeredAbility.atNextStep(controllerId, sourceCard, ability,
                    sourcePermanentId, action.permanentId(), null, referents));
        }
    }

    private static final ExileTargetPermanentEffect EXILE =
            new ExileTargetPermanentEffect(null, null, Subjects.triggeringAll(), false);
    private static final AllowPlayCardsFromExileEffect WARP_PERMISSION =
            AllowPlayCardsFromExileEffect.afterWarp(Subjects.cardsThisWay(StepKind.EXILE));
    private static final SacrificeSelfEffect SACRIFICE = new SacrificeSelfEffect(Subjects.triggeringAll());
    private static final SacrificeSelfEffect SACRIFICED_BY_CONTROLLER = new SacrificeSelfEffect(
            Subjects.triggeringAll(), Subjects.controllerOf(Subjects.triggeringAll()));
    private static final ConditionalEffect RETURN_SOURCE_IF_SACRIFICED = new ConditionalEffect(
            HappenedThisWay.sacrificed(),
            new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE), false, Subjects.you(), null));
    private static final DestroyTargetPermanentEffect DESTROY =
            new DestroyTargetPermanentEffect(Subjects.triggeringAll());
    private static final DestroyTargetPermanentEffect DESTROY_NO_REGENERATION =
            new DestroyTargetPermanentEffect(Subjects.triggeringAll(), true);
    private static final ReturnToHandEffect RETURN_TO_HAND = new ReturnToHandEffect(Subjects.triggeringAll());
    private static final ReturnTargetPlayerCommandersToCommandZoneEffect RETURN_TO_COMMAND_ZONE =
            ReturnTargetPlayerCommandersToCommandZoneEffect.of(Subjects.triggeringAll());

    /**
     * The ability's effects: the verb of the move, over every permanent the ability is about. Each is one shared
     * instance, so two abilities that make the same move have equal effects.
     */
    private static CardEffect[] effects(DelayedPermanentAction action) {
        return switch (action.kind().op()) {
            case EXILE -> new CardEffect[]{EXILE};
            // Warp: "exile the permanent this spell becomes at the beginning of the next end step. Its owner may cast
            // this card after the current turn has ended for as long as it remains exiled" (CR 702.185a).
            case EXILE_WARPED -> new CardEffect[]{EXILE, WARP_PERMISSION};
            case SACRIFICE -> {
                SacrificeSelfEffect sacrifice = action.currentControllerSacrifices()
                        ? SACRIFICED_BY_CONTROLLER : SACRIFICE;
                yield action.returnsSourceIfSacrificed()
                        ? new CardEffect[]{sacrifice, RETURN_SOURCE_IF_SACRIFICED} : new CardEffect[]{sacrifice};
            }
            case DESTROY -> new CardEffect[]{action.cannotBeRegenerated() ? DESTROY_NO_REGENERATION : DESTROY};
            case RETURN_TO_HAND -> new CardEffect[]{RETURN_TO_HAND};
            case RETURN_TO_COMMAND_ZONE -> new CardEffect[]{RETURN_TO_COMMAND_ZONE};
        };
    }

    /**
     * The source card in the exile it is in as the ability is made, as the exile step its effects read: "return this
     * card to the battlefield" doesn't return it once it has left that exile (CR 603.7c, 400.7). Nothing when it isn't
     * in exile.
     */
    private static ResolutionResults sourceInItsExile(GameData gameData, Card sourceCard) {
        if (gameData.findExiledCard(sourceCard.getId()) == null) {
            return ResolutionResults.EMPTY;
        }
        MovedCard exiled = gameData.boundToStay(
                new MovedCard(sourceCard.getId(), sourceCard.getId(), Zone.EXILE, null));
        return ResolutionResults.EMPTY.withOutcome(StepKind.EXILE,
                StepOutcome.ofObjects(List.of(sourceCard.getId()), List.of(), List.of(exiled)));
    }

    private static boolean sharesResolution(TemporaryGlobalTriggeredAbility existing, UUID controllerId,
                                            Card sourceCard, UUID sourcePermanentId, TriggeredAbility ability,
                                            long resolution) {
        return resolution != 0
                && existing.referents().madeByResolution() == resolution
                && existing.controllerId().equals(controllerId)
                && existing.sourceCard().getId().equals(sourceCard.getId())
                && Objects.equals(existing.sourcePermanentId(), sourcePermanentId)
                && existing.ability().equals(ability);
    }
}
