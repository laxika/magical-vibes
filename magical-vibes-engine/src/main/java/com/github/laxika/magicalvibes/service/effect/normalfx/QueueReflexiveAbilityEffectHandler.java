package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves a continuation by making its effect a reflexive triggered ability (CR 603.12), which the stack door puts on
 * the stack: its targets are chosen as it goes there (CR 603.3d). The ability carries what the earlier steps of the
 * resolution that made it did, and is made about what they named: the permanent that acts
 * ({@link QueueReflexiveAbilityEffect#actingPermanent()}) and "that player"
 * ({@link QueueReflexiveAbilityEffect#thatPlayer()}), both found as it is made.
 */
@Component
@RequiredArgsConstructor
public class QueueReflexiveAbilityEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return QueueReflexiveAbilityEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        resolve(gameData, entry, (QueueReflexiveAbilityEffect) effect, record -> { });
    }

    /**
     * Puts the reflexive ability on the stack with what the preceding action of the resolution determined about it
     * set on its record by {@code recordSetup} ("that player", "the tapped creature"), before the ability takes its
     * route: its target is chosen against the record, and the entry that reaches the stack carries it.
     */
    public void resolve(GameData gameData, StackEntry entry, QueueReflexiveAbilityEffect queueEffect,
                        Consumer<StackEntry> recordSetup) {
        if (queueEffect.eachAbout() != null) {
            resolveEach(gameData, entry, queueEffect, recordSetup);
            return;
        }
        if (queueEffect.whenEnters() != null && !queueEffect.aboutPickedPermanent()
                && !entryCausesTriggers(gameData, entry, subjectResolutionService.permanents(gameData, entry,
                queueEffect, queueEffect.whenEnters()))) {
            return;
        }
        // What the ability records is the same whichever route it takes: the resolving entry's X, event, source and
        // "that player". "That much" and "that many" are the event value, read as such, never the ability's X.
        StackEntry record;
        if (queueEffect.aboutPickedPermanent()) {
            // The permanent the ability's effect acts for ("when a creature is put onto the battlefield this way, it
            // deals damage ...") is the ability's source permanent, as it is now: the next permanent an earlier step
            // of this resolution picked, taken off the entry's picks so the next such step is about the one after.
            List<UUID> picks = entry.getResolutionResults().pickedIds();
            if (picks.isEmpty()) {
                return;
            }
            UUID pickedPermanentId = picks.getFirst();
            entry.recordPicks(picks.subList(1, picks.size()));
            Permanent reflexiveSource = gameQueryService.findPermanentById(gameData, pickedPermanentId);
            if (queueEffect.whenEnters() != null && !entryCausesTriggers(gameData, entry,
                    reflexiveSource == null ? List.of() : List.of(reflexiveSource))) {
                return;
            }
            record = ReflexiveAbilitySupport.record(gameData, entry, List.of(queueEffect.effect()),
                    FaceDownVisibility.ref(gameData, entry).renderPublic() + "'s reflexive ability", pickedPermanentId);
            record.setSourcePermanentSnapshot(reflexiveSource == null ? null : new Permanent(reflexiveSource));
        } else if (queueEffect.actingPermanent() != null) {
            // "That creature deals damage equal to its power": the permanent an earlier step named is the ability's
            // source permanent, the object that does it (CR 608.2h), found as the ability is made.
            Permanent acting = subjectResolutionService.permanent(gameData, entry, queueEffect,
                    queueEffect.actingPermanent());
            if (acting == null) {
                return;
            }
            record = ReflexiveAbilitySupport.record(gameData, entry, List.of(queueEffect.effect()),
                    FaceDownVisibility.ref(gameData, entry).renderPublic() + "'s reflexive ability", acting.getId());
            record.setSourcePermanentSnapshot(new Permanent(acting));
        } else {
            record = ReflexiveAbilitySupport.record(gameData, entry, List.of(queueEffect.effect()));
        }
        // "When you do, ... that creature's power": the ability reads what the earlier steps of this resolution did.
        record.carryResolutionResultsFrom(entry);
        recordRevealedCards(gameData, record);
        if (entry.getSacrificedPermanentSnapshot() != null) {
            // "When you sacrifice [a permanent] this way, … that Aura": the permanent the resolution's sacrifice took.
            record.setSacrificedPermanentSnapshot(entry.getSacrificedPermanentSnapshot());
            record.setSacrificedPower(entry.getSacrificedPower());
            record.setSacrificedColorCount(entry.getSacrificedColorCount());
            record.setSacrificedToughness(entry.getSacrificedToughness());
        }
        // Not a chapter ability, so it doesn't keep a Saga that has finished its chapters (CR 704.5s).
        record.setReflexiveTrigger(true);
        if (queueEffect.eventValue() != null) {
            // "That much" fixed as the ability is made, from what the earlier steps of this resolution did.
            record.setEventValue(Math.max(0, amountEvaluationService.evaluate(gameData, queueEffect.eventValue(),
                    AmountContext.forStackEntry(entry, entry.getSourcePermanentSnapshot()))));
        }
        if (queueEffect.useEntryTargetAsTriggeringPermanent() && entry.getTargetId() != null) {
            record.setTriggeringPermanentId(entry.getTargetId());
        }
        if (queueEffect.declaredTarget() != null) {
            // About the target the carrying ability declared: "that permanent", acted on without targeting it.
            record.setTargetId(entry.getTargetId());
            record.setNonTargeting(true);
        }
        if (queueEffect.thatPlayer() != null) {
            // "That player": the player an earlier step of this resolution named, the ability's triggering player,
            // which its target restriction reads as it goes on the stack (CR 603.3d).
            UUID thatPlayerId = subjectResolutionService.player(gameData, entry, queueEffect,
                    queueEffect.thatPlayer());
            if (thatPlayerId == null) {
                return;
            }
            record.setTriggeringPlayerId(thatPlayerId);
        }
        recordSetup.accept(record);
        triggeredAbilityStackService.putMade(gameData, record);
    }

    /**
     * Records the cards the resolution's reveal step showed as they are while {@code record}'s ability is made, so the
     * ability still reads "the total mana value of the cards revealed this way" once a player has cast one of them in
     * response (CR 608.2h).
     */
    private void recordRevealedCards(GameData gameData, StackEntry record) {
        StepOutcome revealed = record.getResolutionResults().outcome(StepKind.REVEAL);
        if (revealed.movedCards().isEmpty() || !revealed.lastKnownCards().isEmpty()) {
            return;
        }
        List<LastKnownCardStats> shown = revealed.movedCards().stream()
                .map(moved -> gameQueryService.findCardById(gameData, moved.cardId()))
                .filter(Objects::nonNull)
                .map(card -> gameQueryService.asItIs(gameData, card))
                .toList();
        record.recordStep(StepKind.REVEAL, revealed.withLastKnownCards(shown));
    }

    /**
     * {@link QueueReflexiveAbilityEffect#whenEnters}: whether one of the {@code entered} permanents, each as it exists on
     * the battlefield, entered in a way that causes abilities to trigger: not stopped by a static ability that stops every
     * player's abilities triggering on its entering (Torpor Orb's and Hushbringer's rulings), nor, for an ability whose
     * source is still a permanent, by one that stops its controller's permanents' abilities (Elesh Norn, Mother of
     * Machines).
     */
    private boolean entryCausesTriggers(GameData gameData, StackEntry entry, List<Permanent> entered) {
        if (entered.isEmpty() || (gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                && gameQueryService.areOpponentPermanentETBTriggersSuppressed(gameData, entry.getControllerId()))) {
            return false;
        }
        return entered.stream().anyMatch(permanent ->
                !gameQueryService.areArtifactOrCreatureETBTriggersSuppressed(gameData, permanent.getCard()));
    }

    /**
     * {@link QueueReflexiveAbilityEffect#eachAbout}: one ability for each permanent it names, each one's own step of
     * the resolution in order (several become as many steps, each naming its permanent), so each goes on the stack and
     * chooses its target in turn. The ability is about its permanent, its triggering permanent, and the player the
     * resolution's CHOOSE step chose that permanent for, its triggering player (CR 603.3d).
     */
    private void resolveEach(GameData gameData, StackEntry entry, QueueReflexiveAbilityEffect queueEffect,
                             Consumer<StackEntry> recordSetup) {
        List<Permanent> about = subjectResolutionService.permanents(gameData, entry, queueEffect,
                queueEffect.eachAbout());
        if (about.size() > 1) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, about.stream()
                    .<CardEffect>map(permanent -> QueueReflexiveAbilityEffect.eachAbout(queueEffect.effect(),
                            new PermanentSubject.Named(permanent.getId())))
                    .toList());
            return;
        }
        if (about.isEmpty()) {
            return;
        }
        Permanent permanent = about.getFirst();
        UUID chosenForPlayer = entry.getResolutionResults().outcome(StepKind.CHOOSE).choices().stream()
                .filter(choice -> permanent.getId().equals(choice.objectId()) && choice.forId() != null
                        && gameData.playerIds.contains(choice.forId()))
                .map(StepOutcome.Choice::forId)
                .findFirst().orElse(null);
        QueueReflexiveAbilityEffect one = new QueueReflexiveAbilityEffect(queueEffect.effect(), false, false,
                queueEffect.eventValue(), null, queueEffect.actingPermanent(), null);
        resolve(gameData, entry, one, record -> {
            // "The tapped creature" read as it is, or as it last existed once it is gone (CR 608.2h).
            record.setTriggeringPermanentId(permanent.getId());
            record.setTriggeringPermanent(permanent);
            if (chosenForPlayer != null) {
                record.setTriggeringPlayerId(chosenForPlayer);
            }
            recordSetup.accept(record);
        });
    }
}
