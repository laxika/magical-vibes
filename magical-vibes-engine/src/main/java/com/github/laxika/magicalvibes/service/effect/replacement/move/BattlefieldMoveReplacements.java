package com.github.laxika.magicalvibes.service.effect.replacement.move;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DyingCreatureReturnToHandReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesDamagedByControlledSourceInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesDamagedBySourceInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileNontokenCreaturesInsteadOfDyingWithBloodCounterEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.ExileOwnCreaturesOfSubtypeInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RevealAndPutOnBottomOfLibraryInsteadOfGraveyardEffect;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Static "if ... would die / be put into a graveyard, ... instead" abilities of permanents, read in one pass over the
 * battlefield. A permanent's ability applies to its own card too. One that already left in the event that moves this
 * object still applies (CR 603.10a): it is read as it last existed there.
 */
@Component
@Order(2)
class BattlefieldMoveReplacements extends ZoneMoveCandidateSource {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    BattlefieldMoveReplacements(GameQueryService gameQueryService,
                                PredicateEvaluationService predicateEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    /** What the scan reads of the moving object more than once. */
    private final class Move {
        private final GameData gameData;
        private final ZoneMoveEvent event;
        private Boolean token;
        private final DepartureSnapshot leaving;
        private Boolean creature;

        private Move(GameData gameData, ZoneMoveEvent event) {
            this.gameData = gameData;
            this.event = event;
            this.leaving = event.permanent() == null ? null : gameData.leavingTogether.get(event.permanent().getId());
        }

        private boolean isToken() {
            if (token == null) {
                token = ZoneMoveCandidateSource.isToken(gameQueryService, gameData, event);
            }
            return token;
        }

        /** Whether a creature dies, as it was before the event it leaves in. */
        private boolean creatureDies() {
            if (creature == null) {
                creature = event.permanent() != null && (leaving != null ? leaving.creature()
                        : gameQueryService.isCreature(gameData, event.permanent()));
            }
            return creature;
        }

        private boolean hasSubtype(CardSubtype subtype) {
            return gameQueryService.hasEffectiveSubtype(gameData,
                    leaving != null ? leaving.permanent() : event.permanent(), subtype);
        }

        private boolean damagedBy(UUID sourceId) {
            return DamageHistory.any(gameData.turnHistory(), DamageHistory.by(sourceId)
                    .and(DamageHistory.toPermanent(event.permanent().getId())).and(DamageHistory.toCreature()));
        }

        private boolean damagedByController(UUID playerId) {
            return DamageHistory.any(gameData.turnHistory(), DamageHistory.byController(playerId)
                    .and(DamageHistory.toPermanent(event.permanent().getId())).and(DamageHistory.toCreature()));
        }
    }

    @Override
    protected void collect(GameData gameData, ZoneMoveEvent event, List<MoveReplacement> into) {
        if (!toGraveyard(event)) {
            return;
        }
        Move move = new Move(gameData, event);
        Set<UUID> onBattlefield = gameData.leavingTogether.isEmpty() ? null : new HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Permanent source : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (onBattlefield != null) {
                    onBattlefield.add(source.getId());
                }
                if (!source.isFaceDown()) {
                    collectFrom(move, source, LayerSystemService.currentCard(gameData, source), playerId, true, into);
                }
            }
        }
        for (DepartureSnapshot left : gameData.leavingTogether.values()) {
            Permanent source = left.permanent();
            if (!onBattlefield.contains(source.getId()) && !source.isFaceDown()
                    && !source.isLastKnownLostPrintedAbilities() && !gameData.losesAllAbilitiesByEffect(source)) {
                collectFrom(move, source, source.getCard(), left.controllerId(), false, into);
            }
        }
    }

    private void collectFrom(Move move, Permanent source, Card sourceCard, UUID sourceControllerId,
                             boolean onBattlefield, List<MoveReplacement> into) {
        int index = 0;
        for (CardEffect effect : sourceCard.getStaticEffects()) {
            MoveReplacement replacement = replacement(move, effect, source, sourceCard, sourceControllerId,
                    "Battlefield:" + source.getId() + ":" + index++);
            if (replacement == null) {
                continue;
            }
            // Whether the source lost its abilities is a layered query, asked only of a source with a match.
            if (onBattlefield && gameQueryService.hasLostPrintedAbilities(move.gameData, source)) {
                return;
            }
            into.add(replacement);
        }
    }

    /** What {@code effect} does to the move, or {@code null} when it doesn't apply to it. */
    private MoveReplacement replacement(Move move, CardEffect effect, Permanent source, Card sourceCard,
                                        UUID sourceControllerId, String key) {
        GameData gameData = move.gameData;
        ZoneMoveEvent event = move.event;
        return switch (effect) {
            case GraveyardExileReplacementEffect exile
                    when graveyardExileApplies(move, exile, source, sourceControllerId) -> switch (exile.rider()) {
                case NONE -> MoveReplacement.exile(key);
                case EXILED_WITH_SOURCE -> new MoveReplacement(key,
                        named("Exile it with ", gameData, sourceCard, ""),
                        Destination.exiledWith(source.getId()), List.of());
                case VOID_COUNTER -> new MoveReplacement(key,
                        named("Exile it with a void counter (", gameData, sourceCard, ")"),
                        Destination.exile(), List.of(new MoveRider.Counters(CounterType.VOID, 1)));
            };
            case RevealAndPutOnBottomOfLibraryInsteadOfGraveyardEffect ignored
                    when source.isAttached() && event.ownerId().equals(source.getAttachedTo()) && !move.isToken() ->
                    new MoveReplacement(key, "Put it on the bottom of its owner's library", Destination.libraryBottom());
            case DyingCreatureReturnToHandReplacementEffect hand when move.creatureDies()
                    && hand.appliesTo(source, event.permanent(),
                    gameQueryService.isEnchanted(gameData, event.permanent()), sourceControllerId,
                    event.controllerId()) -> new MoveReplacement(key,
                    named("Return it to its owner's hand (", gameData, sourceCard, ")"), Destination.hand(),
                    handRiders(gameData, hand, source));
            case ExileNontokenCreaturesInsteadOfDyingWithBloodCounterEffect ignored
                    when move.creatureDies() && !move.isToken() -> new MoveReplacement(key,
                    named("Exile it with a blood counter (", gameData, sourceCard, ")"),
                    Destination.exiledWith(source.getId()), List.of(new MoveRider.Counters(CounterType.BLOOD, 1)));
            case ExileOpponentCreaturesInsteadOfDyingEffect opponents
                    when !sourceControllerId.equals(event.controllerId()) && move.creatureDies()
                    && !(opponents.nontokenOnly() && move.isToken()) -> opponentReplacement(gameData, key, opponents, source, sourceCard,
                    sourceControllerId);
            case ExileOwnCreaturesOfSubtypeInsteadOfDyingEffect own
                    when sourceControllerId.equals(event.controllerId()) && move.creatureDies()
                    && move.hasSubtype(own.subtype()) -> MoveReplacement.exile(key);
            case ExileCreaturesDamagedBySourceInsteadOfDyingEffect ignored when move.creatureDies()
                    && (move.damagedBy(source.getId())
                    || source.isAttached() && move.damagedBy(source.getAttachedTo())) -> MoveReplacement.exile(key);
            case ExileCreaturesDamagedByControlledSourceInsteadOfDyingEffect ignored
                    when move.creatureDies() && move.damagedByController(sourceControllerId) ->
                    MoveReplacement.exile(key);
            default -> null;
        };
    }

    private static List<MoveRider> handRiders(GameData gameData, DyingCreatureReturnToHandReplacementEffect effect,
                                              Permanent source) {
        boolean revealed = effect.revealsReturnedCardUntilOwnerNextTurn();
        boolean unplayable = effect.preventsPlayingReturnedCardUntilOwnerNextTurn();
        return revealed || unplayable
                ? List.of(new MoveRider.InHandUntilOwnersNextTurn(revealed, unplayable, source.getId(),
                        FaceDownVisibility.ref(gameData, source).renderPublic()))
                : List.of();
    }

    private static MoveReplacement opponentReplacement(GameData gameData, String key,
                                                       ExileOpponentCreaturesInsteadOfDyingEffect effect,
                                                       Permanent source, Card sourceCard, UUID sourceControllerId) {
        List<MoveRider> riders = new ArrayList<>();
        if (effect.addIceCounter()) {
            riders.add(new MoveRider.Counters(CounterType.ICE, 1));
        }
        if (effect.whenExiledEffect() != null || effect.lifeGainOnExile() > 0) {
            riders.add(new MoveRider.OpponentReplacement(effect, sourceCard, sourceControllerId, source.getId()));
        }
        if (riders.isEmpty() && !effect.trackWithSource()) {
            return MoveReplacement.exile(key);
        }
        return new MoveReplacement(key, GameText.of(FaceDownVisibility.ref(gameData, sourceCard)),
                effect.trackWithSource() ? Destination.exiledWith(source.getId()) : Destination.exile(), riders);
    }

    private static GameText named(String before, GameData gameData, Card sourceCard, String after) {
        return GameText.builder().text(before).ref(FaceDownVisibility.ref(gameData, sourceCard)).text(after).build();
    }

    private boolean graveyardExileApplies(Move move, GraveyardExileReplacementEffect replacement, Permanent source,
                                          UUID sourceControllerId) {
        ZoneMoveEvent event = move.event;
        boolean graveyardInScope = switch (replacement.graveyards()) {
            case YOURS -> event.ownerId().equals(sourceControllerId);
            case OPPONENTS -> !event.ownerId().equals(sourceControllerId);
            case ANY -> true;
        };
        if (!graveyardInScope
                || replacement.onlyCardsYouDidntControl() && sourceControllerId.equals(event.chooserId())) {
            return false;
        }
        Permanent permanent = event.permanent();
        if (replacement.permanentsOnly()) {
            return permanent != null
                    && !(replacement.excludesSource() && source.getId().equals(permanent.getId()))
                    && matchesPermanent(move, replacement);
        }
        if (!replacement.includesTokens() && move.isToken() || replacement.exemptWhenCycled()
                && event.card().getId().equals(move.gameData.cardEnteringGraveyardByCycling)) {
            return false;
        }
        if (permanent != null && replacement.permanentFilter() != null) {
            return matchesPermanent(move, replacement);
        }
        return replacement.cardFilter() == null || predicateEvaluationService.matchesCardPredicate(
                event.card(), replacement.cardFilter(), null, move.gameData);
    }

    private boolean matchesPermanent(Move move, GraveyardExileReplacementEffect replacement) {
        return replacement.permanentFilter() == null || predicateEvaluationService.matchesPermanentPredicate(
                move.gameData, move.event.permanent(), replacement.permanentFilter());
    }
}
