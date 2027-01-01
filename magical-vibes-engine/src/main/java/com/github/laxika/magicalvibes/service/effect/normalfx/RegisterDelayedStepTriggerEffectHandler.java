package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.CardsStillInZone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Registers the delayed triggered ability with what the step it is about did, as that is now: each card bound to its
 * stay (CR 603.7c; an exiled, sought or conjured card, or one a return step put into a hand), so the ability's effects read that step as the steps of the resolution that made it do. One about
 * permanents is registered about them (a target of the resolving spell or ability among them), one about a card in a graveyard about that card in that stay, one about no step
 * and no permanent about nothing. Each keeps the number the resolution noted, if it noted one.
 */
@Component
@RequiredArgsConstructor
public class RegisterDelayedStepTriggerEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterDelayedStepTriggerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var register = (RegisterDelayedStepTriggerEffect) effect;
        UUID playerId = register.player() == null ? null
                : subjectResolutionService.player(gameData, entry, effect, register.player());
        if (register.player() != null && playerId == null) {
            return;
        }
        if (register.card() != null) {
            registerAboutCard(gameData, entry, register, playerId);
            return;
        }
        if (register.permanent() != null) {
            List<UUID> about = subjectResolutionService.permanentIds(gameData, entry, effect, register.permanent());
            if (about.isEmpty()) {
                return;
            }
            // One ability about every permanent named ("sacrifice them"), the first its triggering permanent.
            UUID permanentId = about.getFirst();
            DelayedReferents referents = DelayedReferents.permanents(List.copyOf(about));
            register(gameData, entry, TemporaryGlobalTriggeredAbility.atNextStep(
                    entry.getControllerId(), entry.getCard(),
                    delayedAbility(register, null),
                    entry.getSourcePermanentId(), permanentId, playerId,
                    register.afterThisTurn() ? referents.afterTurn(gameData.turnNumber) : referents));
            return;
        }
        if (register.orStep() != null || register.thisTurn()) {
            TriggeredAbility ability = delayedAbility(register, null);
            register(gameData, entry, register.thisTurn()
                    ? TemporaryGlobalTriggeredAbility.nextThisTurn(entry.getControllerId(), entry.getCard(), ability,
                    entry.getSourcePermanentId())
                    : TemporaryGlobalTriggeredAbility.atNextStep(entry.getControllerId(), entry.getCard(), ability,
                    entry.getSourcePermanentId(), null, playerId, DelayedReferents.NONE));
            return;
        }
        if (register.about() == null) {
            register(gameData, entry, TemporaryGlobalTriggeredAbility.atNextStep(
                    entry.getControllerId(), entry.getCard(),
                    delayedAbility(register, null),
                    entry.getSourcePermanentId(), null, playerId,
                    register.afterThisTurn() ? DelayedReferents.NONE.afterTurn(gameData.turnNumber)
                            : DelayedReferents.NONE));
            return;
        }
        StepOutcome returned = entry.getResolutionResults().outcome(StepKind.RETURN);
        boolean intoHand = register.about() == StepKind.RETURN
                && returned.movedCards().stream().anyMatch(moved -> moved.zone() == Zone.HAND);
        StepOutcome bound = switch (register.about()) {
            case EXILE -> exiled(gameData, entry.getResolutionResults().outcome(StepKind.EXILE));
            case SEEK, CONJURE -> sought(gameData, entry.getResolutionResults().outcome(register.about()));
            case RETURN -> intoHand ? putIntoHand(gameData, returned) : putOntoBattlefield(gameData, returned);
            default -> StepOutcome.ofObjects(entry.getCreatedPermanentIds(), List.of());
        };
        if (bound.objectIds().isEmpty() && !register.alsoIfNothingHappened()) {
            return;
        }
        Condition stillThere = null;
        if (register.ifAnyStillExiled()) {
            Zone stayedIn = register.about() == StepKind.SEEK ? Zone.HAND : Zone.EXILE;
            stillThere = new CardsStillInZone(stayedIn, stays(bound, stayedIn));
        }
        TriggeredAbility ability = delayedAbility(register, stillThere);
        ResolutionResults results = ResolutionResults.EMPTY.withOutcome(register.about(), bound);
        if (register.about() == StepKind.RETURN) {
            results = withSourceInItsExile(gameData, entry, register, results, subjectResolutionService);
        }
        boolean cards = register.about() == StepKind.EXILE || register.about() == StepKind.SEEK
                || register.about() == StepKind.CONJURE || intoHand;
        DelayedReferents referents = (cards
                ? DelayedReferents.cards(bound.movedCards().stream().map(MovedCard::cardId).distinct().toList())
                : DelayedReferents.permanents(bound.objectIds()))
                .withStepResults(results);
        // "Exile it": an ability about one permanent records it as that permanent.
        UUID permanentId = !cards && bound.objectIds().size() == 1 ? bound.objectIds().getFirst() : null;
        if (register.afterThisTurn()) {
            referents = referents.afterTurn(gameData.turnNumber);
        }
        if (register.whileAnyStillExiled()) {
            // "For as long as any of those cards remain exiled": every such step, until none is in that exile.
            register(gameData, entry, TemporaryGlobalTriggeredAbility.atEveryStep(
                    entry.getControllerId(), entry.getCard(),
                    ability, entry.getSourcePermanentId(), null, referents,
                    new CardsStillInZone(Zone.EXILE, stays(bound, Zone.EXILE))));
            return;
        }
        register(gameData, entry, TemporaryGlobalTriggeredAbility.atNextStep(
                entry.getControllerId(), entry.getCard(),
                ability, entry.getSourcePermanentId(), permanentId, playerId, referents));
    }

    /**
     * The ability {@code register} makes: its steps, its effects, and its intervening "if" (CR 603.4), which is what it
     * says itself and {@code stillThere} ("if any of those cards remain exiled"), {@code null} for none, both.
     */
    private static TriggeredAbility delayedAbility(RegisterDelayedStepTriggerEffect register, Condition stillThere) {
        List<TriggerCondition> steps = new ArrayList<>(List.of(new TriggerCondition(register.step())));
        if (register.orStep() != null) {
            steps.add(new TriggerCondition(register.orStep()));
        }
        Condition said = register.interveningIf();
        Condition interveningIf = said == null ? stillThere
                : stillThere == null ? said : new AllConditions(List.of(stillThere, said));
        List<CardEffect> effects = register.effects();
        TriggerOptions options = TriggerOptions.DEFAULT;
        if (interveningIf != null) {
            options = options.withInterveningIf(interveningIf);
            if (effects.size() > 1) {
                // The "if" is checked once as the ability resolves (CR 603.4), not again after each of its steps.
                effects = List.of(new SequenceEffect(effects));
            }
        }
        return new TriggeredAbility(steps, options, effects.stream().map(EffectRegistration::new).toList());
    }

    /** The stay in {@code zone} of each card {@code bound} moved there. */
    private static Map<UUID, Long> stays(StepOutcome bound, Zone zone) {
        return bound.movedCards().stream()
                .filter(moved -> moved.zone() == zone)
                .collect(Collectors.toMap(MovedCard::cardId, MovedCard::entryVersion, (first, second) -> first));
    }

    /**
     * {@code results} with the ability's own card as its exile step, where its cost exiled it: "return this card to the
     * battlefield" doesn't return it once it has left that exile (CR 603.7c, 400.7).
     */
    static ResolutionResults withSourceInItsExile(GameData gameData, StackEntry entry, CardEffect register,
                                                  ResolutionResults results,
                                                  SubjectResolutionService subjectResolutionService) {
        List<MovedCard> exiled = subjectResolutionService
                .locatedCards(gameData, entry, register, Subjects.sourceCard()).stream()
                .filter(located -> located.zone() == Zone.EXILE)
                .map(located -> gameData.boundToStay(
                        new MovedCard(located.card().getId(), located.card().getId(), Zone.EXILE, null)))
                .toList();
        return exiled.isEmpty() ? results : results.withOutcome(StepKind.EXILE, StepOutcome.ofObjects(
                exiled.stream().map(MovedCard::cardId).toList(), List.of(), exiled));
    }

    /**
     * The ability about the card its subject names in a graveyard, bound to that stay (CR 603.7c, 400.7): the delayed
     * entry records it as its triggering card in that stay. With no such card it is made only when it does more, and
     * then about this card in the stay its entry expected, so it still returns no card that left and came back. It
     * waits for the step of the player {@code playerId} ("their next upkeep"), or of no player in particular. One about
     * a put step as well ("return this card to the battlefield attached to that creature") carries the permanents that
     * step put that are still there, and is not made when there are none.
     */
    private void registerAboutCard(GameData gameData, StackEntry entry, RegisterDelayedStepTriggerEffect register,
                                   UUID playerId) {
        // Every card a melded or merged permanent became (CR 713.8c, 731.3c), else the one card.
        List<UUID> cardIds = subjectResolutionService.locatedCards(gameData, entry, register, register.card()).stream()
                .filter(located -> located.zone() == Zone.GRAVEYARD)
                .map(located -> located.card().getId())
                .toList();
        DelayedReferents referents;
        if (!cardIds.isEmpty()) {
            referents = DelayedReferents.graveyardCards(gameData, cardIds);
        } else if (!register.alsoIfNothingHappened()) {
            return;
        } else if (register.card() instanceof CardSubject.SourceCard) {
            referents = DelayedReferents.graveyardCard(entry.getSourceObjectCardId(),
                    entry.sourceCardGraveyardEntryVersion());
        } else {
            // "That card" of an entry with no triggering card in its graveyard stay names none.
            referents = DelayedReferents.NONE;
        }
        if (register.about() == StepKind.RETURN) {
            StepOutcome put = putOntoBattlefield(gameData, entry.getResolutionResults().outcome(StepKind.RETURN));
            if (put.objectIds().isEmpty() && !register.alsoIfNothingHappened()) {
                return;
            }
            referents = referents.withStepResults(ResolutionResults.EMPTY.withOutcome(StepKind.RETURN, put));
        }
        register(gameData, entry, TemporaryGlobalTriggeredAbility.atNextStep(
                entry.getControllerId(), entry.getCard(),
                delayedAbility(register, null),
                entry.getSourcePermanentId(), null, playerId, referents));
    }

    /**
     * Creates {@code delayed}, keeping the number this resolution noted, if any ("where X is the noted number"), and how
     * often its source had transformed by now (CR 701.27g).
     */
    private static void register(GameData gameData, StackEntry entry, TemporaryGlobalTriggeredAbility delayed) {
        DelayedReferents referents = delayed.referents().madeNowBy(gameData, entry.getSourcePermanentId());
        gameData.addDelayedAbility(delayed.withReferents(referents)
                .keepingNotedAmount(entry.getResolutionResults()));
    }

    /** The permanents the step made that are still there; one that left is a new object (CR 400.7). */
    private static StepOutcome putOntoBattlefield(GameData gameData, StepOutcome outcome) {
        List<UUID> there = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (outcome.objectIds().contains(permanent.getId())) {
                there.add(permanent.getId());
            }
        });
        return StepOutcome.ofObjects(there, outcome.playerIds());
    }

    /**
     * The cards the return step put into a hand, each bound to that hand stay, so one that left the hand since is a new
     * object the ability doesn't affect (CR 603.7c, 400.7).
     */
    private static StepOutcome putIntoHand(GameData gameData, StepOutcome outcome) {
        List<MovedCard> cards = outcome.movedCards().stream()
                .filter(moved -> moved.zone() == Zone.HAND)
                .map(gameData::boundToStay)
                .toList();
        return StepOutcome.ofObjects(cards.stream().map(MovedCard::objectId).distinct().toList(),
                outcome.playerIds(), cards);
    }

    /** The cards a seek or conjure step moved, each bound to the stay of the zone it went to (CR 603.7c). */
    private static StepOutcome sought(GameData gameData, StepOutcome outcome) {
        return StepOutcome.ofObjects(outcome.objectIds(), outcome.playerIds(),
                outcome.movedCards().stream().map(gameData::boundToStay).toList());
    }

    static StepOutcome exiled(GameData gameData, StepOutcome outcome) {
        List<MovedCard> cards = new ArrayList<>();
        for (UUID objectId : outcome.objectIds()) {
            List<MovedCard> moved = outcome.movedCards().stream()
                    .filter(card -> card.objectId().equals(objectId)).distinct().toList();
            if (moved.isEmpty()) {
                // A card exiled from another zone keeps its id; a token leaves none.
                moved = List.of(new MovedCard(objectId, objectId, Zone.EXILE, null));
            }
            moved.forEach(card -> cards.add(gameData.boundToStay(card)));
        }
        return new StepOutcome(outcome.amount(), outcome.objectIds(), outcome.playerIds(), cards, List.of(),
                outcome.lastKnownPermanents(), outcome.fromHand());
    }
}
