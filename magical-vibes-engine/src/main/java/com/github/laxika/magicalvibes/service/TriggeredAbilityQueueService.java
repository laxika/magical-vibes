package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.CastAbility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TriggeredAbilityQueueService {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @Lazy private final com.github.laxika.magicalvibes.service.graveyard.GraveyardArrangementService
            graveyardArrangementService;

    public void processNextDayNightTriggerTarget(GameData gameData) {
        while (gameData.hasPendingInteraction(PermanentChoiceContext.DayNightTransformAttachment.class)) {
            PermanentChoiceContext.DayNightTransformAttachment pending =
                    gameData.pollPendingInteraction(PermanentChoiceContext.DayNightTransformAttachment.class);
            Permanent permanent = gameQueryService.findPermanentById(gameData, pending.permanentId());
            if (permanent == null || !permanent.getCard().isAura() || !permanent.getCard().isEnchantPlayer()) {
                continue;
            }

            playerInputService.beginPlayerChoice(gameData, pending.controllerId(), gameData.orderedPlayerIds,
                    pending,
                    GameText.builder().ref(FaceDownVisibility.ref(gameData, permanent))
                            .text(" - Choose a player to enchant.").build());
            return;
        }
    }

    /**
     * Lets players order the triggered abilities that went on the stack together (CR 603.3b): each
     * player, in APNAP order, whose new triggers include two or more non-equivalent abilities chooses
     * their order, unless that player lets the game order triggers automatically. Runs once every
     * trigger of the batch has its choices made ({@code TriggerBatchService}); each is then
     * marked as ordered so it never joins a later batch, which goes above it.
     *
     * <p>First it drains the game's closed rules event batches ({@link GameData#drainRulesEvents}). The trigger
     * pipeline matched each of them as it closed; draining releases them and shows them to a test's shadow
     * recorder. Then each player may arrange the cards put into their graveyard at the same time, where the order
     * can matter (CR 404.3, {@code GraveyardArrangementService}), before any trigger is ordered.
     *
     * @return true when an arrangement or ordering prompt was opened
     */
    public boolean beginTriggerOrder(GameData gameData) {
        if (gameData.isMidResolution() || gameData.interaction.isAwaitingInput() || gameData.hasPendingInteractionBesidesTriggers()
                || !gameData.pendingMayAbilities.isEmpty()) {
            return false;
        }
        if (beginGraveyardArrangement(gameData)) {
            return true;
        }
        putNewTriggersInApnapOrder(gameData);
        for (UUID playerId : apnapOrder(gameData)) {
            List<StackEntry> batch = gameData.stack.stream()
                    .filter(entry -> isOfBatch(entry) && playerId.equals(entry.getControllerId()))
                    .toList();
            batch.forEach(entry -> entry.setTriggerOrderChosen(true));
            if (batch.size() < 2 || gameData.playersAutoOrderingTriggers.contains(playerId)
                    || batch.stream().allMatch(entry -> equivalentTriggers(batch.getFirst(), entry))) {
                continue;
            }
            List<UUID> ids = batch.stream().map(StackEntry::getTargetableId).toList();
            interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice(
                    playerId, null, null,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.TriggerOrder(ids, List.of()),
                    java.util.stream.IntStream.range(0, ids.size()).mapToObj(index ->
                            (index + 1) + ": " + triggerOrderLabel(batch.get(index))).toList(),
                    "Choose the trigger to put on the stack first (it will resolve last)."));
            return true;
        }
        return false;
    }

    /**
     * Releases the game's closed rules event batches and lets a player arrange the cards put into their graveyard at the
     * same time, where the order can matter (CR 404.3), before a player receives priority.
     *
     * @return true when an arrangement prompt was opened
     */
    public boolean beginGraveyardArrangement(GameData gameData) {
        if (gameData.isMidResolution() || gameData.interaction.isAwaitingInput()
                || gameData.hasPendingInteractionBesidesTriggers() || !gameData.pendingMayAbilities.isEmpty()) {
            return false;
        }
        gameData.drainRulesEvents();
        return graveyardArrangementService.beginNextArrangement(gameData);
    }

    /**
     * CR 603.3b: triggers that went on the stack together are put there in APNAP order, so the active
     * player's go first (resolving last). The sort is stable, so each controller's own triggers keep
     * the order they were collected in until that player orders them. What triggered on another ability triggering
     * stays above them all until its part of the batch, and what triggered while they were put there for the next batch. They go above a spell cast, or an object copied,
     * during the resolution they triggered in: it was put on the stack at once, they only now (CR 603.3).
     */
    private static void putNewTriggersInApnapOrder(GameData gameData) {
        List<UUID> order = apnapOrder(gameData);
        synchronized (gameData.stack) {
            int size = gameData.stack.size();
            int start = size;
            while (start > 0 && (gameData.stack.get(start - 1).isUnorderedTrigger()
                    || gameData.stack.get(start - 1).isPutDuringResolution())) {
                start--;
            }
            List<StackEntry> sorted = new ArrayList<>(gameData.stack.subList(start, size));
            sorted.forEach(entry -> entry.setPutDuringResolution(false));
            if (sorted.size() < 2) {
                return;
            }
            sorted.sort(java.util.Comparator.comparingInt(entry -> {
                if (!entry.isUnorderedTrigger()) {
                    return -1;
                }
                if (!entry.isInTriggerBatch()) {
                    return entry.isTriggeredByAbilityTriggering() ? order.size() + 1 : order.size() + 2;
                }
                int index = order.indexOf(entry.getControllerId());
                return index < 0 ? order.size() : index;
            }));
            for (int i = 0; i < sorted.size(); i++) {
                gameData.stack.set(start + i, sorted.get(i));
            }
        }
    }

    /** Marks every triggered ability already on the stack as ordered, once a player has had priority. */
    public static void markTriggersOrdered(GameData gameData) {
        gameData.stack.stream().filter(StackEntry::isUnorderedTrigger)
                .forEach(entry -> entry.setTriggerOrderChosen(true));
    }

    private static boolean isOfBatch(StackEntry entry) {
        return entry.isInTriggerBatch() && entry.isUnorderedTrigger();
    }

    /** Triggers whose order can't matter: the same ability of the same source with the same choices. */
    private static boolean equivalentTriggers(StackEntry first, StackEntry other) {
        return java.util.Objects.equals(first.getSourcePermanentId(), other.getSourcePermanentId())
                && first.getCard() != null && other.getCard() != null
                && first.getCard().getId().equals(other.getCard().getId())
                && first.getEffectsToResolve().equals(other.getEffectsToResolve())
                && java.util.Objects.equals(first.getTargetId(), other.getTargetId())
                && java.util.Objects.equals(first.getTargetIds(), other.getTargetIds())
                && first.getTargetCardIds().equals(other.getTargetCardIds())
                && java.util.Objects.equals(first.getTriggeringCardId(), other.getTriggeringCardId())
                && first.getXValue() == other.getXValue()
                && sameTriggeringAbility(first, other);
    }

    /** Whether two abilities that triggered on another ability triggering are about the same one ("that ability"). */
    private static boolean sameTriggeringAbility(StackEntry first, StackEntry other) {
        if (!first.isTriggeredByAbilityTriggering() || first.getTriggeringSpellSnapshot() == null
                || other.getTriggeringSpellSnapshot() == null) {
            return true;
        }
        return first.getTriggeringSpellSnapshot().getTargetableId()
                .equals(other.getTriggeringSpellSnapshot().getTargetableId());
    }

    /** The players in turn order from the active player on (CR 101.4). */
    public static List<UUID> apnapOrder(GameData gameData) {
        List<UUID> ordered = new ArrayList<>(gameData.orderedPlayerIds);
        int activeIndex = ordered.indexOf(gameData.activePlayerId);
        if (activeIndex <= 0) {
            return ordered;
        }
        List<UUID> rotated = new ArrayList<>(ordered.subList(activeIndex, ordered.size()));
        rotated.addAll(ordered.subList(0, activeIndex));
        return rotated;
    }

    public static String triggerOrderLabel(StackEntry entry) {
        if (entry.getEffectsToResolve().stream().anyMatch(effect ->
                effect instanceof com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect sacrifice
                        && sacrifice.sacrificesSource())) {
            return entry.getCard().getName() + " - sacrifice this creature";
        }
        if (entry.getEffectsToResolve().size() == 1
                && entry.getEffectsToResolve().getFirst()
                instanceof com.github.laxika.magicalvibes.model.effect.BoostEffect boost
                && boost.amountsRead() == com.github.laxika.magicalvibes.model.effect.BoostEffect.AmountsRead.SOURCE
                && boost.subject().declaresTarget()
                && !boost.targetsPermanent()
                && !boost.isMassBoost()
                && boost.powerBoost() instanceof com.github.laxika.magicalvibes.model.amount.Fixed power
                && boost.toughnessBoost() instanceof com.github.laxika.magicalvibes.model.amount.Fixed toughness) {
            return entry.getCard().getName() + " - target creature gets "
                    + (power.value() >= 0 ? "+" : "") + power.value() + "/"
                    + (toughness.value() >= 0 ? "+" : "") + toughness.value();
        }
        List<CardEffect> resolving = entry.getEffectsToResolve().size() == 1
                && entry.getEffectsToResolve().getFirst() instanceof MayEffect may
                ? List.of(may.wrapped()) : entry.getEffectsToResolve();
        // A "whenever you cast a [color] spell" ability, told apart by its color: the effects its collector put on the
        // stack.
        for (TriggeredAbility ability : entry.getCard().getTriggeredAbilities()) {
            for (TriggerCondition condition : ability.conditions()) {
                if (!(condition.trigger() instanceof SpellTrigger spell) || spell.filter() == null
                        || !spell.unfiltered().equals(Triggers.youCastSpell())
                        || !condition.zones().functionsIn(Zone.BATTLEFIELD)
                        || !(spell.filter().spell() instanceof com.github.laxika.magicalvibes.model.filter.CardColorPredicate color)) {
                    continue;
                }
                List<CardEffect> effects = CastAbility.of(ability, spell.filter()).effects();
                if (effects.equals(entry.getEffectsToResolve()) || effects.equals(resolving)) {
                    return entry.getDescription() + " — cast a "
                            + color.color().name().toLowerCase(java.util.Locale.ROOT) + " spell";
                }
            }
        }
        return entry.getDescription();
    }
}
