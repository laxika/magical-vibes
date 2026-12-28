package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.LifeGainReplacedWithNothingEffect;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.model.condition.PlayerMatches;
import com.github.laxika.magicalvibes.model.effect.ChangeSpeedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerWithoutMaxSpeedPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.model.event.VisualCueType;
import com.github.laxika.magicalvibes.model.replacement.LifeGainEvent;
import com.github.laxika.magicalvibes.service.event.VisualCueService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.LichDuelMasteryLifeLossReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.NefariousLichLifeGainReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.EnduringAngelLifeTotalReplacementEffect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Shared life/poison helpers used by every "normal" Life effect handler and by other services
 * (combat, damage, destruction, graveyard return, activated abilities, input handlers).
 *
 * <p>These helpers were extracted verbatim from the original {@code LifeResolutionService} monolith;
 * behavior (log strings, trigger order) is identical.
 */
@Slf4j
@Component
public class LifeSupport {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    @Lazy
    private final DrawService drawService;
    @Autowired
    @Lazy
    private AnimationSupport animationSupport;
    @Autowired
    @Lazy
    private ReplacementOrderService replacementOrderService;
    @Autowired
    private VisualCueService visualCueService;
    @Autowired
    @Lazy
    private DepartureService departureService;
    @Autowired
    @Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;
    @Autowired
    @Lazy
    private GameOutcomeService gameOutcomeService;

    public LifeSupport(GameQueryService gameQueryService,
                       GameLogService gameLogService,
                       @Lazy PermanentRemovalService permanentRemovalService,
                       @Lazy DrawService drawService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.permanentRemovalService = permanentRemovalService;
        this.drawService = drawService;
    }

    /**
     * Records that {@code playerId} lost {@code amount} life, damage included ("damage causes loss of life", read by
     * Wound Reflection at end of turn), lets speed's inherent ability trigger (CR 702.179d), and emits the loss for
     * the abilities that trigger on it.
     */
    public void lifeLost(GameData gameData, UUID playerId, int amount) {
        if (amount <= 0) {
            return;
        }
        increaseActivePlayerSpeedIfEligible(gameData, playerId);
        gameData.rulesEvents.occur(new LifeEvent.Lost(playerId, amount));
    }

    /**
     * Records the life {@code playerId} paid ({@code GameData.activationLifePaid} while an activation tracks it) and
     * emits the payment, an event of its own beside the loss of life it is (CR 119.4).
     */
    public void lifePaid(GameData gameData, UUID playerId, int amount) {
        if (amount <= 0) {
            return;
        }
        if (gameData.trackingActivationLifePaid) {
            gameData.activationLifePaid += amount;
        }
        gameData.rulesEvents.occur(new LifeEvent.Paid(playerId, amount));
    }

    /** The inherent speed ability's effect: "if your speed is less than 4, your speed increases by 1" (CR 702.179d). */
    private static final ConditionalEffect INCREASE_SPEED = new ConditionalEffect(
            new PlayerMatches(Subjects.you(), new PlayerWithoutMaxSpeedPredicate()),
            ChangeSpeedEffect.increase(Subjects.you(), 1));

    private void increaseActivePlayerSpeedIfEligible(GameData gameData, UUID losingPlayerId) {
        UUID activePlayerId = gameData.activePlayerId;
        if (activePlayerId == null || activePlayerId.equals(losingPlayerId)) {
            return;
        }
        int speed = gameData.playerSpeeds.getOrDefault(activePlayerId, 0);
        if (speed < 1 || speed >= 4 || !gameData.turnRecords.playersWhoseSpeedAbilityTriggered.add(activePlayerId)) {
            return;
        }
        // Speed's inherent ability, which has no source (CR 702.179d): "whenever one or more opponents lose life during
        // your turn, if your speed is less than 4, your speed increases by 1. This ability triggers only once each
        // turn." Its "if" is judged again as it resolves.
        triggeredAbilityStackService.putInherent(gameData, activePlayerId, "Increase speed",
                List.of(INCREASE_SPEED), TriggeredAbilityRequest.TriggerRecord.NONE);
    }

    public void applyGainLife(GameData gameData, UUID controllerId, int amount) {
        applyGainLife(gameData, controllerId, amount, null);
    }

    public void applyGainLife(GameData gameData, UUID controllerId, int amount, String source) {
        applyGainLife(gameData, controllerId, amount, source, null, null);
    }

    /**
     * Overload that carries the source card and stack entry type through to life-gain triggers.
     * Used by spell lifelink to let triggers distinguish spell-caused life gain from other sources.
     */
    public void applyGainLife(GameData gameData, UUID controllerId, int amount, String source,
                              Card sourceCard, StackEntryType sourceEntryType) {
        applyGainLife(gameData, controllerId, amount, source, sourceCard, sourceEntryType,
                resolveSpellOrAbilityControllerId(gameData));
    }

    /**
     * Applies life gain while preserving the controller of the spell or ability that caused it.
     * The explicit source controller is used by abilities resolved outside the normal stack loop.
     */
    public void applyGainLife(GameData gameData, UUID controllerId, int amount, String source,
                              Card sourceCard, StackEntryType sourceEntryType,
                              UUID sourceControllerId) {
        applyGainLife(gameData, controllerId, amount, source == null ? null : GameText.plain(source), sourceCard,
                sourceEntryType, sourceControllerId);
    }

    /**
     * As {@link #applyGainLife(GameData, UUID, int, String, Card, StackEntryType, UUID)}, with a source the log names
     * by reference, so a face-down source is named only to the players who may look at it (CR 708.5).
     */
    public void applyGainLife(GameData gameData, UUID controllerId, int amount, GameText source,
                              Card sourceCard, StackEntryType sourceEntryType,
                              UUID sourceControllerId) {
        if (!gameQueryService.canPlayerLifeChange(gameData, controllerId)) {
            String playerName = gameData.playerIdToName.get(controllerId);
            gameLogService.append(gameData, GameLog.text(playerName + "'s life total can't change."));
            return;
        }
        if (!gameQueryService.canPlayerGainLife(gameData, controllerId)) {
            String playerName = gameData.playerIdToName.get(controllerId);
            gameLogService.append(gameData, GameLog.text(playerName + " can't gain life."));
            return;
        }
        replaceAndGainLife(gameData, new LifeGainEvent(controllerId, amount, Set.of(), source, sourceCard,
                sourceEntryType, sourceControllerId, false, false));
    }

    /** Lets the life gain {@code event} happen as the replacement effects that apply to it leave it. */
    private void replaceAndGainLife(GameData gameData, LifeGainEvent event) {
        if (lifeGainReplacedWithNothing(gameData, event.playerId())) {
            String playerName = gameData.playerIdToName.get(event.playerId());
            gameLogService.append(gameData, GameLog.text(playerName + " gains no life."));
            return;
        }
        // Life-gain replacement effects (Heron of Hope, Boon Reflection, Rain of Gore, Tainted Remedy) replace
        // the event before it is applied, in the order the gaining player chooses when that order matters (CR 616.1).
        ReplacementOrderService.Outcome<LifeGainEvent> outcome = replacementOrderService.run(gameData, event);
        if (outcome instanceof ReplacementOrderService.Outcome.Completed<LifeGainEvent> completed) {
            completeGainLife(gameData, completed.event());
        }
    }

    /**
     * Whether an effect replaces life {@code playerId} would gain with no life (Flames of the Blood Hand): unlike
     * "can't gain life" it stops no exchange or other effect that would give them life (CR 614.1a).
     */
    private boolean lifeGainReplacedWithNothing(GameData gameData, UUID playerId) {
        return gameData.hasFloatingEffectOnPlayer(playerId, LifeGainReplacedWithNothingEffect.class);
    }

    /**
     * How much life {@code playerId} ends up with more when they would gain {@code amount} now, without changing the
     * game: none while they can't gain life, and the least of what their choices among the replacement effects that
     * apply leave. A gain replaced with cards or with a loss of life counts as none.
     */
    public int expectedLifeGain(GameData gameData, UUID playerId, int amount) {
        if (amount <= 0 || !gameQueryService.canPlayerLifeChange(gameData, playerId)
                || !gameQueryService.canPlayerGainLife(gameData, playerId)
                || lifeGainReplacedWithNothing(gameData, playerId)) {
            return 0;
        }
        LifeGainEvent event = new LifeGainEvent(playerId, amount, Set.of(), null, null, null,
                resolveSpellOrAbilityControllerId(gameData), false, false);
        return replacementOrderService.possibleOutcomes(gameData, event).stream()
                .mapToInt(outcome -> outcome.drawInstead() || outcome.loseInstead() ? 0 : outcome.amount())
                .min().orElse(0);
    }

    /** Gains the life of an event whose replacement effects have all been applied. */
    public void completeGainLife(GameData gameData, LifeGainEvent event) {
        UUID controllerId = event.playerId();
        int amount = event.amount();
        GameText source = event.source();
        Card sourceCard = event.sourceCard();
        StackEntryType sourceEntryType = event.sourceEntryType();
        if (event.drawInstead()) {
            drawService.resolveDrawCards(gameData, controllerId, amount);
            return;
        }
        if (event.loseInstead()) {
            applyLifeLoss(gameData, controllerId, amount,
                    source != null ? source : GameText.plain("replaced life gain"));
            return;
        }
        int currentLife = gameData.getLife(controllerId);
        amount = (int) Math.min((long) amount,
                Math.max(0L, (long) gameData.getMaximumLifeTotal(controllerId) - currentLife));
        if (amount <= 0) {
            return;
        }
        gameData.playerLifeTotals.put(controllerId, currentLife + amount);
        closeDeathReplacementRerunWindow(gameData);
        emitLifeCue(gameData, VisualCueType.LIFE_GAINED, controllerId, amount, sourceCard);

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, source != null
                ? GameLog.builder().text(playerName + " gains " + amount + " life from ").text(source).text(".").build()
                : GameLog.text(playerName + " gains " + amount + " life."));

        log.info("Game {} - {} gains {} life", gameData.id, playerName, amount);

        gameData.rulesEvents.occur(new LifeEvent.Gained(controllerId, amount, sourceCard, sourceEntryType));
    }

    /**
     * Sets a player's life total per CR 119.5: the change is applied as gaining or losing the necessary amount,
     * which the replacement effects that apply to it may modify. When their order matters the player chooses it
     * (CR 616.1), and a gain then happens only once they have.
     *
     * @return true unless the player can't gain or lose the life; the life total may be another one than
     *         {@code newLife}, or not have changed yet
     */
    public boolean applySetLifeTotal(GameData gameData, UUID playerId, int newLife) {
        if (!gameQueryService.canPlayerLifeChange(gameData, playerId)) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.text(playerName + "'s life total can't change."));
            return false;
        }

        int currentLife = gameData.getLife(playerId);
        newLife = gameData.capLifeTotal(playerId, newLife);
        if (newLife == currentLife) return true;

        if (newLife > currentLife) {
            if (!gameQueryService.canPlayerGainLife(gameData, playerId)) {
                String playerName = gameData.playerIdToName.get(playerId);
                gameLogService.append(gameData, GameLog.text(playerName + " can't gain life."));
                return false;
            }
            replaceAndGainLife(gameData, new LifeGainEvent(playerId, newLife - currentLife, Set.of(), null, null, null,
                    resolveSpellOrAbilityControllerId(gameData), false, false));
        } else {
            if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
                String playerName = gameData.playerIdToName.get(playerId);
                gameLogService.append(gameData, GameLog.text(playerName + "'s life total can't change."));
                return false;
            }
            if (replaceLifeLossWithShield(gameData, playerId)) {
                return true;
            }
            int lifeLoss = SaturatingMath.multiply(SaturatingMath.subtract(currentLife, newLife),
                    gameQueryService.opponentLifeLossMultiplier(gameData, playerId));
            if (replaceLethalLifeReduction(gameData, playerId, lifeLoss)) {
                return true;
            }
            gameData.playerLifeTotals.put(playerId, SaturatingMath.subtract(currentLife, lifeLoss));
            closeDeathReplacementRerunWindow(gameData);
            emitLifeCue(gameData, VisualCueType.LIFE_LOST, playerId, lifeLoss, null);
            lifeLost(gameData, playerId, lifeLoss);
        }
        return true;
    }

    public void applyLifeLoss(GameData gameData, UUID playerId, int amount, String sourceName) {
        applyLifeLoss(gameData, playerId, amount, GameText.plain(String.valueOf(sourceName)));
    }

    /**
     * {@code playerId} loses {@code amount} life from {@code source}, which the log names by reference, so a face-down
     * source is named only to the players who may look at it (CR 708.5).
     */
    public void applyLifeLoss(GameData gameData, UUID playerId, int amount, GameText source) {
        if (amount <= 0) return;
        if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.text(playerName + "'s life total can't change."));
            return;
        }
        if (replaceLifeLossWithShield(gameData, playerId)) {
            return;
        }
        amount = SaturatingMath.multiply(amount, gameQueryService.opponentLifeLossMultiplier(gameData, playerId));
        if (replaceLethalLifeReduction(gameData, playerId, amount)) {
            return;
        }
        int currentLife = gameData.getLife(playerId);
        gameData.playerLifeTotals.put(playerId, SaturatingMath.subtract(currentLife, amount));
        closeDeathReplacementRerunWindow(gameData);
        emitLifeCue(gameData, VisualCueType.LIFE_LOST, playerId, amount, null);

        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData,
                GameLog.builder().text(playerName + " loses " + amount + " life (").text(source).text(").").build());
        log.info("Game {} - {} loses {} life from {}", gameData.id, playerName, amount, source);

        lifeLost(gameData, playerId, amount);
    }

    /**
     * Makes the players of {@code losses} lose that life as a step of its own of the resolution that is parked while a
     * choice it offered is completed ("you may cast the copy. If you do, you lose 2 life"): the loss follows the cast
     * (CR 608.2c), and as a resolving step a Lich's Duel Mastery sacrifice replacing it has its death replacements
     * chosen before any life is lost (CR 616.1). The step goes right after the step being resolved while the
     * resolution is still running, and otherwise at the parked resolution's next step. With no resolution to add it
     * to, the losses happen at once.
     */
    public void loseLifeAsStepOfParkedResolution(GameData gameData, Map<UUID, Integer> losses, String sourceName) {
        Map<UUID, Integer> positive = new LinkedHashMap<>();
        losses.forEach((playerId, amount) -> {
            if (amount > 0) {
                positive.merge(playerId, amount, Integer::sum);
            }
        });
        if (positive.isEmpty()) {
            return;
        }
        StackEntry parked = gameData.pendingEffectResolutionEntry;
        if (parked == null) {
            applyLifeLosses(gameData, positive, sourceName);
            return;
        }
        int index = gameData.effectResolutionDepth > 0
                ? parked.getResolvingEffectIndex() + 1
                : gameData.pendingEffectResolutionIndex;
        parked.insertEffectsToResolve(index, List.of(new PlayersLoseLifeEffect(positive)));
    }

    /**
     * Makes each player of {@code losses} lose that much life, in order, as the life losses of one effect. First
     * asks, through {@link #askBeforeLifeLosses}, every question the sacrifices those losses would cause need, so
     * a resolving effect whose later loss would ask can still be stopped and resolved again.
     *
     * @return the total life the players lost
     */
    /**
     * What the players' life totals did since {@code lifeBefore} (each player's life then): the life gained, or lost,
     * and the players whose total moved that way, as a gain or lose life step's result.
     */
    public StepOutcome lifeChange(GameData gameData, Map<UUID, Integer> lifeBefore, boolean gained) {
        int total = 0;
        List<UUID> changed = new ArrayList<>();
        for (Map.Entry<UUID, Integer> before : lifeBefore.entrySet()) {
            int delta = gained ? gameData.getLife(before.getKey()) - before.getValue()
                    : before.getValue() - gameData.getLife(before.getKey());
            if (delta > 0) {
                total = SaturatingMath.add(total, delta);
                changed.add(before.getKey());
            }
        }
        return StepOutcome.ofAmount(total, changed);
    }

    public int applyLifeLosses(GameData gameData, Map<UUID, Integer> losses, String sourceName) {
        return applyLifeLosses(gameData, losses, GameText.plain(String.valueOf(sourceName)));
    }

    /** As {@link #applyLifeLosses(GameData, Map, String)}, with a source the log names by reference. */
    public int applyLifeLosses(GameData gameData, Map<UUID, Integer> losses, GameText source) {
        askBeforeLifeLosses(gameData, losses);
        int totalLifeLost = 0;
        for (Map.Entry<UUID, Integer> loss : losses.entrySet()) {
            int lifeBefore = gameData.getLife(loss.getKey());
            applyLifeLoss(gameData, loss.getKey(), loss.getValue(), source);
            totalLifeLost += Math.max(0, lifeBefore - gameData.getLife(loss.getKey()));
        }
        return totalLifeLost;
    }

    /**
     * CR 616.1 for the Lich's Duel Mastery sacrifices that the life losses a resolving effect is about to cause
     * would replace them with ({@link #lifeLossSacrifice}): while that effect has changed nothing yet
     * ({@link GameData#deathReplacementsCanRerunEffect}), asks every death replacement question among them in APNAP
     * order before any life is lost, and stops the effect so it is resolved again with the answers
     * ({@link PermanentRemovalService#askDeathReplacementsBeforeRemoval}). A lone loss would ask by itself inside
     * the window; asking ahead lets every loss of the effect ask, since the first life total that changes closes the
     * window. Does nothing outside the window.
     */
    public void askBeforeLifeLosses(GameData gameData, Map<UUID, Integer> losses) {
        if (!gameData.deathReplacementsCanRerunEffect) {
            return;
        }
        List<Permanent> sacrificed = new ArrayList<>();
        losses.forEach((playerId, amount) -> {
            if (amount <= 0 || !gameQueryService.canPlayerLoseLife(gameData, playerId)) {
                return;
            }
            DepartureIntent sacrifice = lifeLossSacrifice(gameData, playerId);
            Permanent mastery = sacrifice == null ? null
                    : gameQueryService.findPermanentById(gameData, sacrifice.permanentId());
            if (mastery != null) {
                sacrificed.add(mastery);
            }
        });
        if (!sacrificed.isEmpty()) {
            permanentRemovalService.askDeathReplacementsBeforeRemoval(gameData, sacrificed);
        }
    }

    /**
     * {@link #askBeforeLifeLosses} for the life totals a resolving effect is about to set or exchange, each player's
     * to the value of {@code newLifeTotals}: a player whose total would become lower loses the difference (CR 119.5,
     * CR 701.12c), and one whose gain a replacement turns into a loss loses the gain ({@link #applySetLifeTotal}).
     * An effect that sets several life totals one after another needs this before the first, since a total that rises
     * first closes the window before a later one falls.
     */
    public void askBeforeLifeTotalsChange(GameData gameData, Map<UUID, Integer> newLifeTotals) {
        Map<UUID, Integer> losses = new LinkedHashMap<>();
        newLifeTotals.forEach((playerId, newLife) ->
                losses.put(playerId, lifeLossOfSettingLifeTotal(gameData, playerId, newLife)));
        askBeforeLifeLosses(gameData, losses);
    }

    /**
     * For a life total a game-loss replacement is about to set to {@code newLife} (The Golden Throne, Exquisite
     * Archangel, Lich's Mirror): asks the questions of the Lich's Duel Mastery sacrifice the change would cause
     * (CR 616.1f) before the replacement changes anything. Inside a rerun window this stops the resolving effect like
     * {@link #askBeforeLifeTotalsChange}; otherwise the question is asked through {@link DepartureService#askBeforeEvent}
     * and the answered batch waits for the life change's sacrifice. While that question is still open, this keeps
     * reporting it.
     *
     * @return {@code true} when a question is open and the replacement must stop for now
     */
    public boolean askBeforeLossReplacementLifeTotal(GameData gameData, UUID playerId, int newLife) {
        int loss = lifeLossOfSettingLifeTotal(gameData, playerId, newLife);
        if (loss <= 0) {
            return false;
        }
        if (gameData.deathReplacementsCanRerunEffect) {
            askBeforeLifeLosses(gameData, Map.of(playerId, loss));
            return false;
        }
        DepartureIntent sacrifice = gameQueryService.canPlayerLoseLife(gameData, playerId)
                ? lifeLossSacrifice(gameData, playerId) : null;
        if (sacrifice == null) {
            return false;
        }
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending != null && pending.isAwaitingAnswer() && pending.intents().equals(List.of(sacrifice))) {
            return true;
        }
        return departureService.askBeforeEvent(gameData, DepartureBatch.of(List.of(sacrifice)));
    }

    /**
     * {@link #askBeforeLifeLosses} for a resolving effect that makes {@code playerId} gain {@code gain} life and then
     * lose {@code loss} life (Sapling of Colfenor). A gain a replacement turns into a loss puts a Lich's Duel Mastery
     * shield into its controller's hand first, so the loss that follows can be the one the Mastery's sacrifice
     * replaces ({@link #successiveLifeLossSacrifices}). Does nothing outside the window.
     */
    public void askBeforeLifeGainThenLoss(GameData gameData, UUID playerId, int gain, int loss) {
        if (!gameData.deathReplacementsCanRerunEffect || !gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            return;
        }
        int gainAsLoss = gain > 0 ? lifeLossOfSettingLifeTotal(gameData, playerId,
                SaturatingMath.add(gameData.getLife(playerId), gain)) : 0;
        int losses = (gainAsLoss > 0 ? 1 : 0) + (loss > 0 ? 1 : 0);
        if (losses == 0) {
            return;
        }
        List<Permanent> masteries = successiveLifeLossSacrifices(gameData, playerId, losses).stream()
                .map(sacrifice -> gameQueryService.findPermanentById(gameData, sacrifice.permanentId()))
                .filter(Objects::nonNull)
                .toList();
        if (!masteries.isEmpty()) {
            permanentRemovalService.askDeathReplacementsBeforeRemoval(gameData, masteries);
        }
    }

    /** The life {@link #applySetLifeTotal} would make {@code playerId} lose now on its way to {@code newLife}. */
    private int lifeLossOfSettingLifeTotal(GameData gameData, UUID playerId, int newLife) {
        if (!gameQueryService.canPlayerLifeChange(gameData, playerId)) {
            return 0;
        }
        int currentLife = gameData.getLife(playerId);
        newLife = gameData.capLifeTotal(playerId, newLife);
        if (newLife < currentLife) {
            return SaturatingMath.subtract(currentLife, newLife);
        }
        boolean gainBecomesLoss = newLife > currentLife
                && gameQueryService.canPlayerGainLife(gameData, playerId)
                && !lifeGainReplacedWithNothing(gameData, playerId)
                && !hasNefariousLichLifeGainReplacement(gameData, playerId)
                && (gameQueryService.lifeGainBecomesLifeLoss(gameData, playerId)
                || gameQueryService.lifeGainFromSpellOrAbilityBecomesLifeLoss(
                        gameData, playerId, resolveSpellOrAbilityControllerId(gameData)));
        return gainBecomesLoss ? newLife - currentLife : 0;
    }

    /**
     * {@link #askBeforeLifeLosses} for a resolving effect that makes a change before these life losses, a change
     * that can neither alter their amounts nor what the Mastery sacrifices they cause can be replaced with (a card
     * revealed, or moved from a library to exile). The questions are asked before that change, while the effect
     * can still be resolved again from the start, and the rerun window is then closed, since the change that follows
     * must not happen twice: a loss whose question was missed falls back instead of stopping the effect.
     */
    public void askBeforeLifeLossesThatFollowAChange(GameData gameData, Map<UUID, Integer> losses) {
        askBeforeLifeLosses(gameData, losses);
        closeDeathReplacementRerunWindow(gameData);
    }

    /**
     * {@link #askBeforeLifeLossesThatFollowAChange} for {@code times} life losses (or payments) of {@code amount} that
     * {@code playerId} suffers one after another (each card Sylvan Library or Moonlight Bargain is paid for): each
     * loss puts one of the Lich's Duel Mastery shields left into its controller's hand, so the losses beyond those
     * shields are the ones that sacrifice a Mastery ({@link #replaceLifeLossWithShield}). Their questions are asked
     * before the change that precedes the losses, and the rerun window is then closed.
     */
    public void askBeforeRepeatedLifeLossesThatFollowAChange(GameData gameData, UUID playerId, int amount, int times) {
        if (gameData.deathReplacementsCanRerunEffect && amount > 0 && times > 0
                && gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            List<Permanent> masters = lifeLossShieldSources(gameData, playerId);
            long shields = masters.stream()
                    .mapToLong(source -> gameData.exiledCards.stream()
                            .filter(entry -> isShieldOf(entry, source, playerId))
                            .count())
                    .sum();
            List<Permanent> sacrificed = masters.stream()
                    .filter(source -> !gameQueryService.cantBeSacrificed(gameData, source))
                    .limit(Math.max(0, times - shields))
                    .toList();
            if (!sacrificed.isEmpty()) {
                permanentRemovalService.askDeathReplacementsBeforeRemoval(gameData, sacrificed);
            }
        }
        closeDeathReplacementRerunWindow(gameData);
    }

    /**
     * A life total (or a Lich's Duel Mastery shield) just changed, so a resolving effect stopped later for a death
     * replacement question could not be resolved again from the start without changing it twice.
     */
    private static void closeDeathReplacementRerunWindow(GameData gameData) {
        gameData.deathReplacementsCanRerunEffect = false;
    }

    /**
     * How many payments of {@code amount} life, up to {@code most}, {@code playerId} can make one after another: each
     * needs a life total of at least its amount (CR 119.4), and one that costs more than it pays (Bloodletter of
     * Aclazotz) leaves less for the next. None while they can't lose life (CR 119.8).
     */
    public int paymentsAffordable(GameData gameData, UUID playerId, int amount, int most) {
        if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            return 0;
        }
        int lost = SaturatingMath.multiply(amount, gameQueryService.opponentLifeLossMultiplier(gameData, playerId));
        int life = gameData.getLife(playerId);
        int payments = 0;
        while (payments < most && life >= amount) {
            life = SaturatingMath.subtract(life, lost);
            payments++;
        }
        return payments;
    }

    /** Applies a life payment and fires both life-loss and life-payment triggers. */
    public void applyLifePayment(GameData gameData, UUID playerId, int amount, String sourceName) {
        applyLifePayment(gameData, playerId, amount, GameText.plain(String.valueOf(sourceName)));
    }

    /**
     * As {@link #applyLifePayment(GameData, UUID, int, String)}, paying for {@code source}, which the log names by
     * reference, so a face-down source is named only to the players who may look at it (CR 708.5).
     */
    public void applyLifePayment(GameData gameData, UUID playerId, int amount, GameText source) {
        if (amount <= 0) return;
        if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.text(playerName + "'s life total can't change."));
            return;
        }
        if (replaceLifeLossWithShield(gameData, playerId)) {
            return;
        }

        List<Card> deck = gameData.playerDecks.get(playerId);
        if (gameQueryService.hasLifePaymentReplacement(gameData, playerId)
                && gameData.getLife(playerId) >= amount
                && deck != null && deck.size() >= amount) {
            closeDeathReplacementRerunWindow(gameData);
            gameData.runAsSingleCardExileBatch(() -> {
                for (int i = 0; i < amount; i++) {
                    gameData.addToExile(playerId, deck.removeFirst());
                }
            });
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(gameData, GameLog.builder()
                    .text(playerName + " exiles " + amount + " card(s) instead of paying life (").text(source)
                    .text(").").build());
            return;
        }

        int currentLife = gameData.getLife(playerId);
        int lifeLoss = SaturatingMath.multiply(amount, gameQueryService.opponentLifeLossMultiplier(gameData, playerId));
        if (replaceLethalLifeReduction(gameData, playerId, lifeLoss)) {
            lifePaid(gameData, playerId, amount);
            return;
        }
        gameData.playerLifeTotals.put(playerId, SaturatingMath.subtract(currentLife, lifeLoss));
        closeDeathReplacementRerunWindow(gameData);
        emitLifeCue(gameData, VisualCueType.LIFE_LOST, playerId, lifeLoss, null);

        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData,
                GameLog.builder().text(playerName + " loses " + lifeLoss + " life (").text(source).text(").").build());
        log.info("Game {} - {} loses {} life from paying for {}", gameData.id, playerName, lifeLoss, source);

        lifeLost(gameData, playerId, lifeLoss);
        lifePaid(gameData, playerId, amount);
    }

    /**
     * Emits the cosmetic life cue for a change that was just applied. Damage is not life loss here:
     * damage to a player has its own cue, emitted by the damage result stage.
     */
    private void emitLifeCue(GameData gameData, VisualCueType type, UUID playerId, int amount, Card sourceCard) {
        if (visualCueService != null && amount > 0) {
            visualCueService.emit(gameData, type, visualCueService.sourceOf(gameData, sourceCard),
                    null, playerId, amount);
        }
    }

    /**
     * Enduring Angel's replacement of a life reduction: when {@code reduction} would take the player's life
     * total to 0 or less, the angel transforms and the life total becomes 3 instead.
     *
     * @return true if the reduction was replaced and must not be applied
     */
    private boolean replaceLethalLifeReduction(GameData gameData, UUID playerId, int reduction) {
        return reduction > 0 && gameData.getLife(playerId) - reduction <= 0
                && applyEnduringAngelReplacement(gameData, playerId);
    }

    /**
     * Applies Enduring Angel's replacement: the first angel the player controls that can transform does, and the
     * player's life total becomes 3. When none can (a token or a single-faced copy), the life total still becomes 3 and
     * the player then loses the game (2021-09-24 ruling), unless something says they can't.
     *
     * @return true if the replacement applied
     */
    public boolean applyEnduringAngelReplacement(GameData gameData, UUID playerId) {
        if (!gameQueryService.canPlayerLifeChange(gameData, playerId)) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return false;
        }
        Permanent untransformedAngel = null;
        for (Permanent angel : battlefield) {
            if (!gameQueryService.hasActiveStaticEffect(gameData, angel, EnduringAngelLifeTotalReplacementEffect.class)) {
                continue;
            }
            if (animationSupport.transformToBackFace(gameData, angel)) {
                return applySetLifeTotal(gameData, playerId, 3);
            }
            if (untransformedAngel == null) {
                untransformedAngel = angel;
            }
        }
        if (untransformedAngel == null) {
            return false;
        }
        applySetLifeTotal(gameData, playerId, 3);
        if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EFFECT) == LossOutcome.LOSES) {
            gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(playerId)
                    + " loses the game: ", untransformedAngel.getCard(), " didn't transform."));
            gameOutcomeService.declareWinner(gameData, gameQueryService.getOpponentId(gameData, playerId));
        }
        return true;
    }

    public void applyPoisonCounters(GameData gameData, UUID playerId, int amount, String sourceName) {
        applyPoisonCounters(gameData, playerId, amount, sourceName, gameData.currentlyResolvingControllerId);
    }

    public void applyPoisonCounters(GameData gameData, UUID playerId, int amount, String sourceName,
                                    UUID placingPlayerId) {
        applyPoisonCounters(gameData, playerId, amount, GameText.plain(String.valueOf(sourceName)), placingPlayerId);
    }

    /**
     * {@code placingPlayerId} gives {@code playerId} {@code amount} poison counters from {@code source}, which the log
     * names by reference, so a face-down source is named only to the players who may look at it (CR 708.5).
     */
    public void applyPoisonCounters(GameData gameData, UUID playerId, int amount, GameText source,
                                    UUID placingPlayerId) {
        amount = gameQueryService.applyPoisonCounterReplacement(gameData, playerId, amount);
        if (amount <= 0) return;

        amount = gameQueryService.replacePoisonCounters(gameData, playerId, amount, placingPlayerId);
        if (amount <= 0) return;

        putPlayerCounters(gameData, playerId, PlayerCounterType.POISON, amount, source);
        gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                placingPlayerId, amount));
    }

    /**
     * {@code placingPlayerId} gives {@code playerId} {@code amount} counters of {@code kind} (CR 122.1): none if that
     * player can't get counters (Solemnity, Suncleanser), else after the counter-placement replacements that apply to
     * that placer (Vorinclex, Halving Season), logged with the "you put counters on a player" event. Poison goes through
     * {@link #applyPoisonCounters}, rad through {@code replaceRadCounters} and {@link #applyRadCounters}. Returns how
     * many were put.
     */
    public int givePlayerCounters(GameData gameData, UUID playerId, PlayerCounterType kind, int amount,
                                  String sourceName, UUID placingPlayerId) {
        return givePlayerCounters(gameData, playerId, kind, amount, GameText.plain(String.valueOf(sourceName)),
                placingPlayerId);
    }

    /**
     * As {@link #givePlayerCounters(GameData, UUID, PlayerCounterType, int, String, UUID)}, with a source the log
     * names by reference, so a face-down source is named only to the players who may look at it (CR 708.5).
     */
    public int givePlayerCounters(GameData gameData, UUID playerId, PlayerCounterType kind, int amount,
                                  GameText source, UUID placingPlayerId) {
        if (amount <= 0 || playerId == null) {
            return 0;
        }
        int before = gameData.playerCounterCount(playerId, kind);
        switch (kind) {
            case POISON -> applyPoisonCounters(gameData, playerId, amount, source, placingPlayerId);
            case RAD -> applyRadCounters(gameData, playerId,
                    gameQueryService.replaceRadCounters(gameData, playerId, amount, placingPlayerId), source,
                    placingPlayerId);
            case ENERGY, EXPERIENCE, SPARK -> {
                int placed = gameQueryService.replacePlayerCounters(gameData, playerId, kind, amount, placingPlayerId);
                if (placed <= 0) {
                    return 0;
                }
                putPlayerCounters(gameData, playerId, kind, placed, source);
                gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                        placingPlayerId, placed));
            }
        }
        return gameData.playerCounterCount(playerId, kind) - before;
    }

    /**
     * Puts the players' counters among {@code placements}, whose replacements have applied, all at once: those one
     * player puts on another (or on themself) are one placement whatever their kinds, so "whenever you put one or more
     * counters on a permanent or player" triggers once with their total (CR 603.2c). Returns how many counters each
     * player got; the permanents' are {@link PermanentCounterSupport#putPlannedCounters}'s.
     */
    public Map<UUID, Integer> putPlannedPlayerCounters(GameData gameData,
                                                       List<ChoiceContext.PlannedCounters> placements,
                                                       GameText source) {
        Map<UUID, Integer> putOn = new LinkedHashMap<>();
        Map<UUID, Map<UUID, Integer>> byPlayerAndPlacer = new LinkedHashMap<>();
        for (ChoiceContext.PlannedCounters placement : placements) {
            if (!placement.onPlayer() || placement.count() <= 0) {
                continue;
            }
            UUID playerId = placement.recipientId();
            putPlayerCounters(gameData, playerId, placement.playerKind(), placement.count(), source);
            putOn.merge(playerId, placement.count(), SaturatingMath::add);
            if (placement.placerId() != null) {
                byPlayerAndPlacer.computeIfAbsent(playerId, ignored -> new LinkedHashMap<>())
                        .merge(placement.placerId(), placement.count(), SaturatingMath::add);
            }
        }
        byPlayerAndPlacer.values().forEach(byPlacer -> byPlacer.forEach((placerId, count) ->
                gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                        placerId, count))));
        return putOn;
    }

    /**
     * Adds {@code count} {@code kind} counters to those {@code playerId} has, with the log line and the event of
     * getting {E}; the caller raises the "you put counters" event.
     */
    private void putPlayerCounters(GameData gameData, UUID playerId, PlayerCounterType kind, int count,
                                   GameText source) {
        int updated = SaturatingMath.add(gameData.playerCounterCount(playerId, kind), count);
        switch (kind) {
            case POISON -> gameData.playerPoisonCounters.put(playerId, updated);
            case RAD -> gameData.playerRadCounters.put(playerId, updated);
            case ENERGY -> gameData.setPlayerEnergyCounters(playerId, updated);
            case EXPERIENCE -> gameData.playerExperienceCounters.put(playerId, updated);
            case SPARK -> gameData.playerSparkCounters.put(playerId, updated);
        }
        String playerName = gameData.playerIdToName.getOrDefault(playerId, "Player");
        String kindName = kind.name().toLowerCase(java.util.Locale.ROOT);
        gameLogService.append(gameData, GameLog.builder().text(playerName + " gets " + count + " " + kindName
                + " counter" + (count > 1 ? "s" : "") + " (").text(source).text(").").build());
        log.info("Game {} - {} gets {} {} counter(s) from {}", gameData.id, playerName, count, kindName, source);
        if (kind == PlayerCounterType.ENERGY) {
            gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.ENERGY, playerId, count));
        }
    }

    public void applyRadCounters(GameData gameData, UUID playerId, int amount, String sourceName,
                                 UUID placingPlayerId) {
        applyRadCounters(gameData, playerId, amount, GameText.plain(String.valueOf(sourceName)), placingPlayerId);
    }

    /**
     * {@code placingPlayerId} gives {@code playerId} {@code amount} rad counters from {@code source}, which the log
     * names by reference, so a face-down source is named only to the players who may look at it (CR 708.5).
     */
    public void applyRadCounters(GameData gameData, UUID playerId, int amount, GameText source,
                                 UUID placingPlayerId) {
        if (amount <= 0 || gameQueryService.playerCantGetCounters(gameData, playerId)) return;

        putPlayerCounters(gameData, playerId, PlayerCounterType.RAD, amount, source);
        gameData.rulesEvents.occur(CounterChangeEvent.ofPlayer(CounterChangeEvent.Kind.YOU_PUT_COUNTERS,
                placingPlayerId, amount));
    }

    private boolean hasNefariousLichLifeGainReplacement(GameData gameData, UUID playerId) {
        return !gameQueryService.activeStaticEffects(gameData, playerId, NefariousLichLifeGainReplacementEffect.class)
                .isEmpty();
    }

    /**
     * Replaces a life loss the player would suffer with Lich's Duel Mastery's shield, if the player
     * controls one that applies, or else by sacrificing the Mastery. The sacrifice is a one-permanent departure
     * batch. It can't stop the life loss in the middle, so it asks its CR 616.1 questions only inside a window that
     * can run its caller again; damage to a player asks them before the damage is dealt
     * ({@link #lifeLossSacrifice}), and the sacrifice then continues that answered batch.
     *
     * @return true if the life loss was replaced
     */
    public boolean replaceLifeLossWithShield(GameData gameData, UUID playerId) {
        List<Permanent> masters = lifeLossShieldSources(gameData, playerId);
        for (Permanent source : masters) {
            ExiledCardEntry shield = shieldFor(gameData, source, playerId);
            if (shield != null && gameData.removeFromExile(shield.card().getId())) {
                closeDeathReplacementRerunWindow(gameData);
                gameData.addCardToHand(playerId, shield.card());
                gameLogService.append(gameData, GameLog.text(
                        gameData.playerIdToName.get(playerId)
                                + " puts a shield into their hand instead of losing life."));
                return true;
            }
        }

        for (Permanent source : masters) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
            if (gameQueryService.cantBeSacrificed(gameData, source)) {
                continue;
            }
            DepartureResult result = departureService.departNow(gameData,
                    DepartureBatch.of(List.of(DepartureIntent.sacrifice(source.getId()))),
                    DepartureService.Hooks.NONE).results().getFirst();
            if (!result.sacrificed()) {
                continue;
            }
            if (controllerId != null) {
                ActionEvents.sacrificed(gameData, controllerId, source.getCard());
            }
            gameLogService.append(gameData, GameLog.cardThen(source.getCard(), " is sacrificed."));
            permanentRemovalService.removeOrphanedAuras(gameData);
            return true;
        }
        return false;
    }

    /**
     * The sacrifice {@link #replaceLifeLossWithShield} would perform if {@code playerId} lost life now (no shield is
     * left to put into their hand), without changing the game, or {@code null}.
     */
    public DepartureIntent lifeLossSacrifice(GameData gameData, UUID playerId) {
        List<Permanent> masters = lifeLossShieldSources(gameData, playerId);
        if (masters.stream().anyMatch(source -> shieldFor(gameData, source, playerId) != null)) {
            return null;
        }
        return masters.stream()
                .filter(source -> !gameQueryService.cantBeSacrificed(gameData, source))
                .findFirst()
                .map(source -> DepartureIntent.sacrifice(source.getId()))
                .orElse(null);
    }

    /**
     * {@link #lifeLossSacrifice} for {@code amount} life that {@code playerId} is about to lose or pay (paying life is
     * losing it, CR 119.4), or {@code null} when that loss wouldn't happen: no positive amount, or a player who can't
     * lose life. A payment that asks this before any of its costs is paid (CR 601.2h) adds the intent to the batch it
     * asks with {@link DepartureService#askBeforePayment}, and the life payment's sacrifice consumes the answers.
     */
    public DepartureIntent lifeLossSacrifice(GameData gameData, UUID playerId, int amount) {
        if (amount <= 0 || !gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            return null;
        }
        return lifeLossSacrifice(gameData, playerId);
    }

    /**
     * The Lich's Duel Mastery sacrifices that {@code losses} separate life losses or payments of {@code playerId},
     * made one after another, would cause ({@link #replaceLifeLossWithShield}), without changing the game: each loss
     * first puts one of the shields left into its controller's hand, and each loss beyond those shields sacrifices
     * the next Mastery that can be sacrificed. Empty for a player who can't lose life. A payment of several life costs
     * asks these before any of its costs is paid (CR 601.2h), so the sacrifice a later payment causes once an earlier
     * one has used the last shield is asked too.
     */
    public List<DepartureIntent> successiveLifeLossSacrifices(GameData gameData, UUID playerId, int losses) {
        if (losses <= 0 || !gameQueryService.canPlayerLoseLife(gameData, playerId)) {
            return List.of();
        }
        List<Permanent> masters = lifeLossShieldSources(gameData, playerId);
        long shields = masters.stream()
                .mapToLong(source -> gameData.exiledCards.stream()
                        .filter(entry -> isShieldOf(entry, source, playerId))
                        .count())
                .sum();
        return masters.stream()
                .filter(source -> !gameQueryService.cantBeSacrificed(gameData, source))
                .limit(Math.max(0, losses - shields))
                .map(source -> DepartureIntent.sacrifice(source.getId()))
                .toList();
    }

    private List<Permanent> lifeLossShieldSources(GameData gameData, UUID playerId) {
        return gameQueryService.activeStaticEffects(gameData, playerId, LichDuelMasteryLifeLossReplacementEffect.class)
                .stream()
                .map(GameQueryService.ActiveStaticEffect::source)
                .filter(source -> !source.isFaceDown())
                .distinct()
                .toList();
    }

    private static ExiledCardEntry shieldFor(GameData gameData, Permanent source, UUID playerId) {
        return gameData.exiledCards.stream()
                .filter(entry -> isShieldOf(entry, source, playerId))
                .findFirst()
                .orElse(null);
    }

    private static boolean isShieldOf(ExiledCardEntry entry, Permanent source, UUID playerId) {
        return entry.exiledWith(source.getId(), source.getCard())
                && playerId.equals(entry.ownerId())
                && entry.faceDown();
    }

    UUID resolveSpellOrAbilityControllerId(GameData gameData) {
        if (gameData.currentlyResolvingControllerId != null) {
            return gameData.currentlyResolvingControllerId;
        }
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        return pendingEntry != null ? pendingEntry.getControllerId() : null;
    }
}
