package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Casts a test makes in one of the named ways — a modal spell with {X}, evoke, prowl, a payload-free alternative cost,
 * overload, conspire, splice, an Adventure from hand or from a graveyard — each built as the one {@link CastRequest}
 * that way of casting announces and sent through {@link GameService#playCard(GameData, Player, CastRequest)} (a
 * graveyard Adventure through {@link GameService#playFlashbackSpell(GameData, Player, CastRequest)}), the route a
 * client's cast request takes. Each method is named as the {@code GameService} convenience call it stands for, without
 * the game argument, and sends as {@code player} sends: a controller casting for the player they control included
 * (CR 724.5).
 */
public final class TestCasts {

    private final GameService gameService;
    private final SpellCastingService spellCastingService;
    private final GameData gameData;

    public TestCasts(GameService gameService, SpellCastingService spellCastingService, GameData gameData) {
        this.gameService = gameService;
        this.spellCastingService = spellCastingService;
        this.gameData = gameData;
    }

    /**
     * Casts a modal spell that also has an {@code {X}} cost: {@code modeIndex} selects the mode while
     * {@code modalXValue} carries the real X paid (e.g. Alabaster Potion).
     */
    public void playModalXCard(Player player, int cardIndex, int modeIndex, int modalXValue, UUID targetId) {
        playModalXCard(player, cardIndex, modeIndex, modalXValue, targetId, List.of());
    }

    /**
     * Casts a modal {@code {X}} spell with a graveyard or spell {@code targetId} and permanent or player
     * {@code targetIds}; {@code modeIndex} is a 0-based mode for choose-one, or a negative bitmask from
     * {@link com.github.laxika.magicalvibes.model.effect.ChooseOneEffect#encodeModeSelection}.
     */
    public void playModalXCard(Player player, int cardIndex, int modeIndex, int modalXValue, UUID targetId,
                               List<UUID> targetIds) {
        playModalXCard(player, cardIndex, modeIndex, modalXValue, targetId, targetIds, null);
    }

    /** Casts a modal {@code {X}} spell with divided-damage assignments as well as its targets. */
    public void playModalXCard(Player player, int cardIndex, int modeIndex, int modalXValue, UUID targetId,
                               List<UUID> targetIds, Map<UUID, Integer> damageAssignments) {
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(modeIndex).modalXValue(modalXValue)
                .targetId(targetId).targetIds(targetIds).damageAssignments(damageAssignments).build());
    }

    /**
     * Casts the hand card at {@code cardIndex} for its evoke cost (CR 702.74a), made only that way
     * ({@link CastRequest#namedWay()}).
     */
    public void playCardWithEvoke(Player player, int cardIndex, Integer xValue, UUID targetId,
                                  Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        gameService.playCard(gameData, player, handCast(cardIndex, xValue, targetId, damageAssignments, targetIds)
                .forceAlternateCost(true).namedWay(true).build());
    }

    /**
     * Casts the hand card at {@code cardIndex} for its prowl cost (CR 702.76a), made only that way
     * ({@link CastRequest#namedWay()}).
     */
    public void playCardWithProwl(Player player, int cardIndex, Integer xValue, UUID targetId,
                                  Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        gameService.playCard(gameData, player, handCast(cardIndex, xValue, targetId, damageAssignments, targetIds)
                .forceAlternateCost(true).namedWay(true).build());
    }

    /**
     * Casts the hand card at {@code cardIndex} for its only alternative cost, one that carries no cast-request payload
     * (e.g. Spinning Darkness's "exile the top three black cards of your graveyard").
     */
    public void playCardWithAlternateCost(Player player, int cardIndex, Integer xValue, UUID targetId,
                                          Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        gameService.playCard(gameData, player, handCast(cardIndex, xValue, targetId, damageAssignments, targetIds)
                .forceAlternateCost(true).build());
    }

    /**
     * Casts the hand card at {@code cardIndex} for its overload cost (CR 702.96a), made only that way
     * ({@link CastRequest#namedWay()}); an overloaded spell has no targets (CR 702.96b).
     */
    public void playCardWithOverload(Player player, int cardIndex, Integer xValue) {
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                .damageAssignments(Map.of()).forceAlternateCost(true).overloaded(true).namedWay(true).build());
    }

    /**
     * Casts the hand card at {@code cardIndex} paying its conspire costs with {@code conspireCreatureIds}, in pairs
     * ({@link SpellCastingService#conspireCastRequest}).
     */
    public void playCardWithConspire(Player player, int cardIndex, Integer xValue, UUID targetId,
                                     Map<UUID, Integer> damageAssignments, List<UUID> targetIds,
                                     List<UUID> conspireCreatureIds) {
        gameService.playCard(gameData, player, fromSeatHand(player, seatId -> spellCastingService
                .conspireCastRequest(gameData, seatId, cardIndex, orEmpty(conspireCreatureIds)))
                .xValue(xValue).targetId(targetId).damageAssignments(damageAssignments).targetIds(targetIds).build());
    }

    /** Casts the hand card at {@code cardIndex} splicing onto it the hand cards at {@code spliceHandCardIndices}. */
    public void playCardWithSplice(Player player, int cardIndex, Integer xValue, UUID targetId,
                                   Map<UUID, Integer> damageAssignments, List<UUID> targetIds,
                                   List<Integer> spliceHandCardIndices) {
        playCardWithSplice(player, cardIndex, xValue, targetId, damageAssignments, targetIds, spliceHandCardIndices,
                List.of());
    }

    /**
     * Casts the hand card at {@code cardIndex} splicing onto it the hand cards at {@code spliceHandCardIndices}, paying
     * their splice costs with {@code splicePermanentIds} ({@link SpellCastingService#spliceCastRequest}).
     */
    public void playCardWithSplice(Player player, int cardIndex, Integer xValue, UUID targetId,
                                   Map<UUID, Integer> damageAssignments, List<UUID> targetIds,
                                   List<Integer> spliceHandCardIndices, List<UUID> splicePermanentIds) {
        gameService.playCard(gameData, player, fromSeatHand(player, seatId -> spellCastingService
                .spliceCastRequest(gameData, seatId, cardIndex, orEmpty(spliceHandCardIndices),
                        orEmpty(splicePermanentIds)))
                .xValue(xValue).targetId(targetId).damageAssignments(damageAssignments).targetIds(targetIds).build());
    }

    /** Casts the hand card at {@code cardIndex} as its Adventure (CR 716.3). */
    public void playCardWithAdventure(Player player, int cardIndex, Integer xValue, UUID targetId,
                                      Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        playAdventureCard(player, cardIndex, xValue, targetId, targetIds, damageAssignments, null);
    }

    /** Casts the hand card at {@code cardIndex} as its Adventure (CR 716.3). */
    public void playAdventureCard(Player player, int cardIndex, Integer xValue, UUID targetId, List<UUID> targetIds) {
        playAdventureCard(player, cardIndex, xValue, targetId, targetIds, null, null);
    }

    /**
     * Casts the hand card at {@code cardIndex} as its Adventure (CR 716.3), naming the objects {@code costPayments}
     * name for its costs, each keyed to its part.
     */
    public void playAdventureCard(Player player, int cardIndex, Integer xValue, UUID targetId, List<UUID> targetIds,
                                  Map<UUID, Integer> damageAssignments, List<CostPayment> costPayments) {
        gameService.playCard(gameData, player, handCast(cardIndex, xValue, targetId, damageAssignments, targetIds)
                .costPayments(costPayments).adventure(true).build());
    }

    /** Casts the card at {@code cardIndex} of the player's graveyard as its Adventure. */
    public void playAdventureCardFromGraveyard(Player player, int cardIndex, Integer xValue, UUID targetId,
                                               List<UUID> targetIds, Map<UUID, Integer> damageAssignments) {
        playAdventureCardFromGraveyard(player, cardIndex, xValue, targetId, targetIds, damageAssignments,
                CastCostChoices.NONE);
    }

    /**
     * Casts the card at {@code cardIndex} of the player's graveyard as its Adventure, announcing the kicker and the
     * payments of a repeatable cost it has in {@code costChoices} (CR 601.2b).
     */
    public void playAdventureCardFromGraveyard(Player player, int cardIndex, Integer xValue, UUID targetId,
                                               List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
                                               CastCostChoices costChoices) {
        playAdventureCardFromGraveyard(player, cardIndex, xValue, targetId, targetIds, damageAssignments, costChoices,
                List.of());
    }

    /**
     * Casts the card at {@code cardIndex} of the player's graveyard as its Adventure, as any graveyard cast is, also
     * naming the objects the costs of the permission it is cast through take, each keyed to its part (CR 601.2b).
     */
    public void playAdventureCardFromGraveyard(Player player, int cardIndex, Integer xValue, UUID targetId,
                                               List<UUID> targetIds, Map<UUID, Integer> damageAssignments,
                                               CastCostChoices costChoices, List<CostPayment> costPayments) {
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                .targetId(targetId).targetIds(targetIds).damageAssignments(damageAssignments)
                .costPayments(costPayments).costChoices(costChoices != null ? costChoices : CastCostChoices.NONE)
                .adventure(true).build());
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list != null ? list : List.of();
    }

    private static CastRequest.Builder handCast(int cardIndex, Integer xValue, UUID targetId,
                                                Map<UUID, Integer> damageAssignments, List<UUID> targetIds) {
        return CastRequest.forCard(cardIndex).xValue(xValue).targetId(targetId).damageAssignments(damageAssignments)
                .targetIds(targetIds);
    }

    /**
     * The request {@code build} makes from the hand of the seat {@code player}'s message decides for
     * ({@link ActingSeat#of}): the controlled player's while {@code player} controls them and they are deciding, as the
     * cast itself is then made from that player's hand.
     */
    private CastRequest.Builder fromSeatHand(Player player, Function<UUID, CastRequest.Builder> build) {
        synchronized (gameData) {
            return build.apply(ActingSeat.of(gameData, player.getId()).seatId());
        }
    }
}
