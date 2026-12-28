package com.github.laxika.magicalvibes.networking.message;

import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.DelayedTriggerPaymentView;
import com.github.laxika.magicalvibes.networking.model.GameLogEntryView;
import com.github.laxika.magicalvibes.networking.model.MessageType;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.networking.model.PlanechaseView;
import com.github.laxika.magicalvibes.networking.model.StackEntryView;
import com.github.laxika.magicalvibes.networking.model.VisualCueView;
import lombok.Builder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One recipient's view of the game after a completed action. {@code newLogEntries} and
 * {@code visualCues} describe what happened in that action; the client plays the cues before it
 * applies the rest of the state. {@code delayedTriggerPayments} are the delayed-trigger payments
 * the recipient (or the player they control) may make right now as a special action.
 * {@code playableOpponentHandIndices} are the indices of the revealed {@code opponentHand} the recipient may play
 * from right now (Sen Triplets lets them play lands and cast spells from that hand).
 * {@code lookedAtExileCards} are the face-down exiled cards this recipient alone may look at, an
 * immutable list; it includes cards they cannot play and cards whose exiling source has left, and
 * none of them is added to {@code playableExileCards} for being looked at.
 * {@code barredAbilityIndices} maps a battlefield permanent's ID to the indices of the activated abilities the client
 * would offer the recipient (every ability of a permanent they control, and those any player may activate on the
 * others) that they may not activate because of who may activate them (Soul Ransom to its controller, an owner-only
 * ability to a player who doesn't own it); permanents with none are left out.
 * {@code abilityXMaximums} maps a battlefield permanent's ID to the greatest X the recipient could announce for each of
 * its activated abilities, by index, whose costs other than mana or whose text bound the X they choose ("Tap X untapped
 * Knights you control"); other abilities and permanents are left out.
 * {@code playableForetellIndices} and {@code plottableCardIndices} are the indices of the acting player's hand cards
 * they may foretell and plot right now, special actions beside casting the card (CR 116.2h, 116.2k).
 */
@Builder(toBuilder = true)
public record GameStateMessage(
        MessageType type,
        GameStatus status,
        UUID activePlayerId,
        int turnNumber,
        TurnStep currentStep,
        UUID priorityPlayerId,
        List<List<PermanentView>> battlefields,
        List<StackEntryView> stack,
        List<List<CardView>> graveyards,
        List<Integer> deckSizes,
        List<Integer> handSizes,
        List<Integer> lifeTotals,
        List<Integer> poisonCounters,
        List<Integer> energyCounters,
        List<Integer> radCounters,
        List<CardView> hand,
        List<CardView> opponentHand,
        int mulliganCount,
        Map<String, Integer> manaPool,
        List<TurnStep> autoStopSteps,
        List<Integer> playableCardIndices,
        List<Integer> playableForetellIndices,
        List<Integer> playableGraveyardLandIndices,
        List<CardView> playableExileCards,
        List<GameLogEntryView> newLogEntries,
        int searchTaxCost,
        UUID mindControlledPlayerId,
        List<List<CardView>> revealedLibraryTopCards,
        List<Integer> playableFlashbackIndices,
        List<CardView> playableLibraryTopCards,
        List<Integer> potentialPlayableCardIndices,
        int potentialManaTotal,
        Map<UUID, List<Integer>> potentialPayableAbilityIndices,
        List<Integer> speeds,
        DayNight dayNight,
        PlanechaseView planechase,
        UUID monarchPlayerId, com.github.laxika.magicalvibes.networking.model.CommanderView commander,
        List<CardView> lookedAtExileCards,
        List<VisualCueView> visualCues,
        List<DelayedTriggerPaymentView> delayedTriggerPayments,
        List<Integer> playableOpponentHandIndices,
        Map<UUID, List<Integer>> barredAbilityIndices,
        Map<UUID, Map<Integer, Integer>> abilityXMaximums,
        List<Integer> plottableCardIndices) {
    public GameStateMessage {
        lookedAtExileCards = List.copyOf(lookedAtExileCards);
        visualCues = visualCues == null ? List.of() : List.copyOf(visualCues);
        delayedTriggerPayments = delayedTriggerPayments == null ? List.of() : List.copyOf(delayedTriggerPayments);
        playableOpponentHandIndices = playableOpponentHandIndices == null ? List.of()
                : List.copyOf(playableOpponentHandIndices);
        barredAbilityIndices = barredAbilityIndices == null ? Map.of() : Map.copyOf(barredAbilityIndices);
        abilityXMaximums = abilityXMaximums == null ? Map.of() : Map.copyOf(abilityXMaximums);
        plottableCardIndices = plottableCardIndices == null ? List.of() : List.copyOf(plottableCardIndices);
    }

    public GameStateMessage(
        MessageType type,
        GameStatus status,
        UUID activePlayerId,
        int turnNumber,
        TurnStep currentStep,
        UUID priorityPlayerId,
        List<List<PermanentView>> battlefields,
        List<StackEntryView> stack,
        List<List<CardView>> graveyards,
        List<Integer> deckSizes,
        List<Integer> handSizes,
        List<Integer> lifeTotals,
        List<Integer> poisonCounters,
        List<Integer> energyCounters,
        List<Integer> radCounters,
        List<CardView> hand,
        List<CardView> opponentHand,
        int mulliganCount,
        Map<String, Integer> manaPool,
        List<TurnStep> autoStopSteps,
        List<Integer> playableCardIndices,
        List<Integer> playableForetellIndices,
        List<Integer> playableGraveyardLandIndices,
        List<CardView> playableExileCards,
        List<GameLogEntryView> newLogEntries,
        int searchTaxCost,
        UUID mindControlledPlayerId,
        List<List<CardView>> revealedLibraryTopCards,
        List<Integer> playableFlashbackIndices,
        List<CardView> playableLibraryTopCards,
        List<Integer> potentialPlayableCardIndices,
        int potentialManaTotal,
        Map<UUID, List<Integer>> potentialPayableAbilityIndices,
        List<Integer> speeds,
        DayNight dayNight,
        PlanechaseView planechase,
        UUID monarchPlayerId, com.github.laxika.magicalvibes.networking.model.CommanderView commander,
        List<CardView> lookedAtExileCards,
        List<VisualCueView> visualCues,
        List<DelayedTriggerPaymentView> delayedTriggerPayments,
        List<Integer> playableOpponentHandIndices) {
        this(type, status, activePlayerId, turnNumber, currentStep, priorityPlayerId, battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters, radCounters, hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices, playableForetellIndices, playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost, mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices, playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal, potentialPayableAbilityIndices, speeds, dayNight, planechase, monarchPlayerId, commander, lookedAtExileCards, visualCues, delayedTriggerPayments, playableOpponentHandIndices, Map.of(), Map.of(), List.of());
    }

    public GameStateMessage(
        MessageType type,
        GameStatus status,
        UUID activePlayerId,
        int turnNumber,
        TurnStep currentStep,
        UUID priorityPlayerId,
        List<List<PermanentView>> battlefields,
        List<StackEntryView> stack,
        List<List<CardView>> graveyards,
        List<Integer> deckSizes,
        List<Integer> handSizes,
        List<Integer> lifeTotals,
        List<Integer> poisonCounters,
        List<Integer> energyCounters,
        List<Integer> radCounters,
        List<CardView> hand,
        List<CardView> opponentHand,
        int mulliganCount,
        Map<String, Integer> manaPool,
        List<TurnStep> autoStopSteps,
        List<Integer> playableCardIndices,
        List<Integer> playableForetellIndices,
        List<Integer> playableGraveyardLandIndices,
        List<CardView> playableExileCards,
        List<GameLogEntryView> newLogEntries,
        int searchTaxCost,
        UUID mindControlledPlayerId,
        List<List<CardView>> revealedLibraryTopCards,
        List<Integer> playableFlashbackIndices,
        List<CardView> playableLibraryTopCards,
        List<Integer> potentialPlayableCardIndices,
        int potentialManaTotal,
        Map<UUID, List<Integer>> potentialPayableAbilityIndices,
        List<Integer> speeds,
        DayNight dayNight,
        PlanechaseView planechase,
        UUID monarchPlayerId, com.github.laxika.magicalvibes.networking.model.CommanderView commander,
        List<CardView> lookedAtExileCards,
        List<VisualCueView> visualCues,
        List<DelayedTriggerPaymentView> delayedTriggerPayments) {
        this(type, status, activePlayerId, turnNumber, currentStep, priorityPlayerId, battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters, radCounters, hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices, playableForetellIndices, playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost, mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices, playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal, potentialPayableAbilityIndices, speeds, dayNight, planechase, monarchPlayerId, commander, lookedAtExileCards, visualCues, delayedTriggerPayments, List.of());
    }

    public GameStateMessage(
        MessageType type,
        GameStatus status,
        UUID activePlayerId,
        int turnNumber,
        TurnStep currentStep,
        UUID priorityPlayerId,
        List<List<PermanentView>> battlefields,
        List<StackEntryView> stack,
        List<List<CardView>> graveyards,
        List<Integer> deckSizes,
        List<Integer> handSizes,
        List<Integer> lifeTotals,
        List<Integer> poisonCounters,
        List<Integer> energyCounters,
        List<Integer> radCounters,
        List<CardView> hand,
        List<CardView> opponentHand,
        int mulliganCount,
        Map<String, Integer> manaPool,
        List<TurnStep> autoStopSteps,
        List<Integer> playableCardIndices,
        List<Integer> playableForetellIndices,
        List<Integer> playableGraveyardLandIndices,
        List<CardView> playableExileCards,
        List<GameLogEntryView> newLogEntries,
        int searchTaxCost,
        UUID mindControlledPlayerId,
        List<List<CardView>> revealedLibraryTopCards,
        List<Integer> playableFlashbackIndices,
        List<CardView> playableLibraryTopCards,
        List<Integer> potentialPlayableCardIndices,
        int potentialManaTotal,
        Map<UUID, List<Integer>> potentialPayableAbilityIndices,
        List<Integer> speeds,
        DayNight dayNight,
        PlanechaseView planechase,
        UUID monarchPlayerId, com.github.laxika.magicalvibes.networking.model.CommanderView commander) {
        this(type, status, activePlayerId, turnNumber, currentStep, priorityPlayerId, battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters, radCounters, hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices, playableForetellIndices, playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost, mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices, playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal, potentialPayableAbilityIndices, speeds, dayNight, planechase, monarchPlayerId, commander, List.of(), List.of(), List.of());
    }
    public GameStateMessage(
        MessageType type,
        GameStatus status,
        UUID activePlayerId,
        int turnNumber,
        TurnStep currentStep,
        UUID priorityPlayerId,
        List<List<PermanentView>> battlefields,
        List<StackEntryView> stack,
        List<List<CardView>> graveyards,
        List<Integer> deckSizes,
        List<Integer> handSizes,
        List<Integer> lifeTotals,
        List<Integer> poisonCounters,
        List<Integer> energyCounters,
        List<CardView> hand,
        List<CardView> opponentHand,
        int mulliganCount,
        Map<String, Integer> manaPool,
        List<TurnStep> autoStopSteps,
        List<Integer> playableCardIndices,
        List<Integer> playableForetellIndices,
        List<Integer> playableGraveyardLandIndices,
        List<CardView> playableExileCards,
        List<GameLogEntryView> newLogEntries,
        int searchTaxCost,
        UUID mindControlledPlayerId,
        List<List<CardView>> revealedLibraryTopCards,
        List<Integer> playableFlashbackIndices,
        List<CardView> playableLibraryTopCards,
        List<Integer> potentialPlayableCardIndices,
        int potentialManaTotal,
        Map<UUID, List<Integer>> potentialPayableAbilityIndices,
        List<Integer> speeds,
        DayNight dayNight,
        PlanechaseView planechase,
        UUID monarchPlayerId) {
        this(type, status, activePlayerId, turnNumber, currentStep, priorityPlayerId, battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters, List.of(), hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices, playableForetellIndices, playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost, mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices, playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal, potentialPayableAbilityIndices, speeds, dayNight, planechase, monarchPlayerId, null);
    }

    public GameStateMessage(MessageType type,
        GameStatus status,
        UUID activePlayerId,
        int turnNumber,
        TurnStep currentStep,
        UUID priorityPlayerId,
        List<List<PermanentView>> battlefields,
        List<StackEntryView> stack,
        List<List<CardView>> graveyards,
        List<Integer> deckSizes,
        List<Integer> handSizes,
        List<Integer> lifeTotals,
        List<Integer> poisonCounters,
        List<Integer> energyCounters,
        List<CardView> hand,
        List<CardView> opponentHand,
        int mulliganCount,
        Map<String, Integer> manaPool,
        List<TurnStep> autoStopSteps,
        List<Integer> playableCardIndices,
        List<Integer> playableForetellIndices,
        List<Integer> playableGraveyardLandIndices,
        List<CardView> playableExileCards,
        List<GameLogEntryView> newLogEntries,
        int searchTaxCost,
        UUID mindControlledPlayerId,
        List<List<CardView>> revealedLibraryTopCards,
        List<Integer> playableFlashbackIndices,
        List<CardView> playableLibraryTopCards,
        List<Integer> potentialPlayableCardIndices,
        int potentialManaTotal,
        Map<UUID, List<Integer>> potentialPayableAbilityIndices,
        List<Integer> speeds,
        DayNight dayNight) {
        this(type, status, activePlayerId, turnNumber, currentStep, priorityPlayerId, battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters, hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices, playableForetellIndices, playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost, mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices, playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal, potentialPayableAbilityIndices, speeds, dayNight, null, null);
    }

    public GameStateMessage(
            GameStatus status,
            UUID activePlayerId,
            int turnNumber,
            TurnStep currentStep,
            UUID priorityPlayerId,
            List<List<PermanentView>> battlefields,
            List<StackEntryView> stack,
            List<List<CardView>> graveyards,
            List<Integer> deckSizes,
            List<Integer> handSizes,
            List<Integer> lifeTotals,
            List<Integer> poisonCounters,
            List<Integer> energyCounters,
            List<CardView> hand,
            List<CardView> opponentHand,
            int mulliganCount,
            Map<String, Integer> manaPool,
            List<TurnStep> autoStopSteps,
            List<Integer> playableCardIndices,
            List<Integer> playableForetellIndices,
            List<Integer> playableGraveyardLandIndices,
            List<CardView> playableExileCards,
            List<GameLogEntryView> newLogEntries,
            int searchTaxCost,
            UUID mindControlledPlayerId,
            List<List<CardView>> revealedLibraryTopCards,
            List<Integer> playableFlashbackIndices,
            List<CardView> playableLibraryTopCards,
            List<Integer> potentialPlayableCardIndices,
            int potentialManaTotal,
            Map<UUID, List<Integer>> potentialPayableAbilityIndices
    ) {
        this(MessageType.GAME_STATE, status, activePlayerId, turnNumber, currentStep, priorityPlayerId,
                battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters,
                energyCounters,
                hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices,
                playableForetellIndices,
                playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost,
                mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices,
                playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal,
                potentialPayableAbilityIndices, List.of(), DayNight.NEITHER, null, null);
    }

    public GameStateMessage(
            GameStatus status,
            UUID activePlayerId,
            int turnNumber,
            TurnStep currentStep,
            UUID priorityPlayerId,
            List<List<PermanentView>> battlefields,
            List<StackEntryView> stack,
            List<List<CardView>> graveyards,
            List<Integer> deckSizes,
            List<Integer> handSizes,
            List<Integer> lifeTotals,
            List<Integer> poisonCounters,
            List<Integer> energyCounters,
            List<CardView> hand,
            List<CardView> opponentHand,
            int mulliganCount,
            Map<String, Integer> manaPool,
            List<TurnStep> autoStopSteps,
            List<Integer> playableCardIndices,
            List<Integer> playableGraveyardLandIndices,
            List<CardView> playableExileCards,
            List<GameLogEntryView> newLogEntries,
            int searchTaxCost,
            UUID mindControlledPlayerId,
            List<List<CardView>> revealedLibraryTopCards,
            List<Integer> playableFlashbackIndices,
            List<CardView> playableLibraryTopCards,
            List<Integer> potentialPlayableCardIndices,
            int potentialManaTotal,
            Map<UUID, List<Integer>> potentialPayableAbilityIndices
    ) {
        this(MessageType.GAME_STATE, status, activePlayerId, turnNumber, currentStep, priorityPlayerId,
                battlefields, stack,
                graveyards, deckSizes, handSizes, lifeTotals, poisonCounters, energyCounters, hand,
                opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices, List.of(),
                playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost,
                mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices,
                playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal,
                potentialPayableAbilityIndices, List.of(), DayNight.NEITHER, null, null);
    }

    public GameStateMessage(
            GameStatus status,
            UUID activePlayerId,
            int turnNumber,
            TurnStep currentStep,
            UUID priorityPlayerId,
            List<List<PermanentView>> battlefields,
            List<StackEntryView> stack,
            List<List<CardView>> graveyards,
            List<Integer> deckSizes,
            List<Integer> handSizes,
            List<Integer> lifeTotals,
            List<Integer> poisonCounters,
            List<Integer> energyCounters,
            List<CardView> hand,
            List<CardView> opponentHand,
            int mulliganCount,
            Map<String, Integer> manaPool,
            List<TurnStep> autoStopSteps,
            List<Integer> playableCardIndices,
            List<Integer> playableGraveyardLandIndices,
            List<CardView> playableExileCards,
            List<GameLogEntryView> newLogEntries,
            int searchTaxCost,
            UUID mindControlledPlayerId,
            List<List<CardView>> revealedLibraryTopCards,
            List<Integer> playableFlashbackIndices,
            List<CardView> playableLibraryTopCards,
            List<Integer> potentialPlayableCardIndices,
            int potentialManaTotal,
            Map<UUID, List<Integer>> potentialPayableAbilityIndices,
            List<Integer> speeds
    ) {
        this(MessageType.GAME_STATE, status, activePlayerId, turnNumber, currentStep, priorityPlayerId,
                battlefields, stack, graveyards, deckSizes, handSizes, lifeTotals, poisonCounters,
                energyCounters, hand, opponentHand, mulliganCount, manaPool, autoStopSteps, playableCardIndices,
                List.of(), playableGraveyardLandIndices, playableExileCards, newLogEntries, searchTaxCost,
                mindControlledPlayerId, revealedLibraryTopCards, playableFlashbackIndices,
                playableLibraryTopCards, potentialPlayableCardIndices, potentialManaTotal,
                potentialPayableAbilityIndices, speeds, DayNight.NEITHER, null, null);
    }
}
