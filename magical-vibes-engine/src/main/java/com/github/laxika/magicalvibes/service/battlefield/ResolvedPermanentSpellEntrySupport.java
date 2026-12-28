package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * What a resolving permanent spell's {@link StackEntry} hands to the permanent it becomes, once that permanent is
 * on the battlefield. Its entry may pause for a choice made before it enters (CR 614.12a: riot, devour, as-enters
 * discards, positioning, …) and resume from that answer instead of from stack resolution, so every step that
 * follows the entry runs from here, once, on both paths.
 *
 * <ul>
 *   <li>{@link #applyCastContext} is run by {@code BattlefieldPlacementService} as the spell's permanent enters
 *       (the request's {@code sourceStackEntry}): control kept by a non-owner, suspend's haste, dash's return,
 *       escape's exiled cards, a sneak attack, warp's exile, a beheld card's return and the evoke, prowl, madness
 *       and spectacle flags.</li>
 *   <li>{@link #placeResumedEntry} places the permanent of an entry paused for a choice that is now made, and
 *       {@link #finishResumedEntry} finishes an entry resumed from a pre-entry choice: it logs a spell's entry,
 *       runs the entry abilities and gives the spell's entry triggers its sacrificed card and promised gift
 *       ({@link #carryCastContextToEntryTriggers}), as stack resolution does for an entry that didn't pause.</li>
 * </ul>
 */
@Slf4j
@Component
public class ResolvedPermanentSpellEntrySupport {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Autowired
    @Lazy
    private GraveyardReturnSupport graveyardReturnSupport;

    @Autowired
    @Lazy
    private AsEntersInteractionService asEntersInteractionService;

    @Autowired
    @Lazy
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    @Autowired
    @Lazy
    private BattlefieldPlacementService battlefieldPlacementService;

    public ResolvedPermanentSpellEntrySupport(GameQueryService gameQueryService, GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    /**
     * Hands the cast context of {@code entry}, the spell that became {@code permanent}, to the permanent that just
     * entered under {@code controllerId}.
     */
    public void applyCastContext(GameData gameData, UUID controllerId, Permanent permanent, StackEntry entry) {
        keepWithNonOwnerController(gameData, controllerId, permanent, entry);
        if (entry.isSuspendHasteOnEntry()) {
            gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                    entry.isCastFaceDown() ? StackEntry.FACE_DOWN_SPELL : entry.getCard().getName(),
                    permanent.getId(), controllerId,
                    new GrantKeywordEffect(Keyword.HASTE, Subjects.target(), Duration.UNTIL_CONTROL_LOST),
                    permanent.getId(), null, null, Duration.UNTIL_CONTROL_LOST, 0));
        }
        if (entry.isDashCostPaid() && entry.getCard().getKeywords().contains(Keyword.DASH)) {
            gameData.addDelayedAbility(TemporaryGlobalTriggeredAbility.atNextStep(
                    Triggers.endStep(ActivePlayer.ANY), entry.getControllerId(), entry.getCard(),
                    permanent.getId(), permanent.getId(), ReturnToHandEffect.self()));
        }
        if (entry.isCastWithEscape()) {
            entry.getEscapeExiledCardIds().forEach(cardId ->
                    gameData.associateExiledCardWithSource(cardId, permanent.getId()));
        }
        if (entry.isCastWithWarp()) {
            DelayedPermanentActions.schedule(gameData, entry,
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.EXILE_WARPED_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        gameData.transferCardsExiledByPermanent(entry.getPhysicalCard().getId(), permanent.getId());
        registerBeheldCardReturn(gameData, entry, permanent);
        permanent.setEvoked(entry.isEvoked());
        permanent.setProwl(entry.isProwl());
        permanent.setMadness(entry.isMadness());
        permanent.setSpectacle(entry.isSpectacle());
    }

    /**
     * A permanent spell controlled by someone other than its owner (cast from an opponent's hand via Sen Triplets,
     * or a spell whose control changed) enters under its controller's control (CR 110.2): record the owner and the
     * control effect that keeps it there, so it doesn't fall back to its owner when another control effect ends.
     */
    private void keepWithNonOwnerController(GameData gameData, UUID controllerId, Permanent permanent,
                                            StackEntry entry) {
        if (!entry.isCopy()) {
            keepWithNonOwnerController(gameData, controllerId, permanent, entry.getOwnerIdOverride());
        }
    }

    /**
     * A land played from another player's zone (their hand, library or a card of theirs in exile) stays with the
     * player it entered under and its owner's (CR 108.3, 110.2), recorded as it enters, whatever its entry waited for.
     */
    public void keepPlayedLand(GameData gameData, UUID controllerId, Permanent permanent) {
        keepWithNonOwnerController(gameData, controllerId, permanent, gameData.ownerOf(permanent.getOriginalCard()));
    }

    private void keepWithNonOwnerController(GameData gameData, UUID controllerId, Permanent permanent, UUID ownerId) {
        if (ownerId == null || ownerId.equals(controllerId)
                || !gameData.playerIds.contains(ownerId)
                || gameData.stolenCreatures.containsKey(permanent.getId())) {
            return;
        }
        graveyardReturnSupport.trackStolenCreature(gameData, permanent.getId(), controllerId, ownerId);
    }

    private void registerBeheldCardReturn(GameData gameData, StackEntry entry, Permanent source) {
        Card beheldCard = entry.getBeheldCard();
        // A copy's permanent may have returned the card already, and something else exiled it since.
        if (beheldCard == null
                || !gameData.isInExileStay(beheldCard.getId(), entry.getBeheldCardExileEntryVersion())) {
            return;
        }
        UUID ownerId = entry.getBeheldCardOwnerId() != null
                ? entry.getBeheldCardOwnerId() : entry.getControllerId();
        gameData.addExileReturnOnPermanentLeave(source.getId(),
                new PendingExileReturn(beheldCard, ownerId, false, true).throughLeavesAbility(true));
        entry.setBeheldCard(null);
        entry.setBeheldCardOwnerId(null);
    }

    /** Places the permanent of an entry paused for a choice that is now made, and goes on with the entry. */
    public void placeResumedEntry(GameData gameData, BattlefieldEntryRequest request) {
        placeResumedEntry(gameData, request, () -> {
            battlefieldPlacementService.place(gameData, request);
            return true;
        });
    }

    /**
     * As {@link #placeResumedEntry(GameData, BattlefieldEntryRequest)}, for an answer that places the permanent itself:
     * {@code placement} says whether it did, or asked the next choice instead. A batch member's batch goes on from it
     * ({@link BattlefieldEntryBatchSupport#finishPausedMember}); any other entry is finished by itself. Returns whether
     * the entry went on.
     */
    public boolean placeResumedEntry(GameData gameData, BattlefieldEntryRequest request, BooleanSupplier placement) {
        if (request.batchPlace() != null) {
            return battlefieldEntryBatchSupport.finishPausedMember(gameData, request, placement);
        }
        if (!placement.getAsBoolean()) {
            return false;
        }
        finishResumedEntry(gameData, request);
        return true;
    }

    /**
     * Finishes {@code request}'s entry after the choice it paused for was answered and the permanent was placed:
     * a spell's permanent logs its entry, then its entry abilities run with the spell's targets, X, kicker,
     * repeated costs and convoked creatures, and its entry triggers get the spell's sacrificed card and gift. Does
     * nothing when the permanent isn't on the battlefield (another choice paused it, or it entered elsewhere).
     */
    public void finishResumedEntry(GameData gameData, BattlefieldEntryRequest request) {
        Permanent entering = request.permanent();
        StackEntry spell = request.sourceStackEntry();
        if (spell != null && gameQueryService.findPermanentById(gameData, entering.getId()) != null) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, entering.getId());
            logEntry(gameData, entering, controllerId);
        }
        int stackSizeBeforeEtb = gameData.stack.size();
        asEntersInteractionService.handleCreatureEnteredBattlefield(gameData, request.controllerId(),
                entering.getCard(), spell == null ? null : spell.getTargetId(), entering.wasCastFrom(Zone.HAND),
                request.xValue(), request.xValue(), request.kicked(),
                spell == null ? List.of() : spell.getTargetIds(), request.repeatedAdditionalCosts(),
                spell == null ? List.of() : spell.getConvokeCreatureIds());
        if (spell != null) {
            carryCastContextToEntryTriggers(gameData, entering.getCard(), spell, stackSizeBeforeEtb);
        }
    }

    /**
     * Logs that a resolving creature spell's {@code permanent} entered under {@code controllerId}: face down without
     * naming it, or with the +1/+1 counters of its own "enters with" ability or its wish counters.
     */
    public void logEntry(GameData gameData, Permanent permanent, UUID controllerId) {
        Card enteredCard = permanent.getCard();
        String playerName = gameData.playerIdToName.get(controllerId);
        if (permanent.isFaceDown()) {
            gameLogService.append(gameData, GameLog.text(playerName + " puts a card onto the battlefield face down."));
        } else if (hasEnterWithCountersEffect(enteredCard, CounterType.PLUS_ONE_PLUS_ONE)
                && permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(enteredCard,
                    permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) + " +1/+1 counters", playerName));
        } else if (permanent.getCounterCount(CounterType.WISH) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(enteredCard,
                    permanent.getCounterCount(CounterType.WISH) + " wish counters", playerName));
        } else {
            gameLogService.append(gameData, GameLog.entersBattlefieldUnder(enteredCard, playerName));
            log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, enteredCard.getName(),
                    playerName);
        }
    }

    /**
     * Whether the card has an "enters with … counters" replacement effect of the given counter type, bare or wrapped
     * in a {@link ConditionalEffect} ("if kicked", "Raid —"). Used only to pick the entry log message; the counters
     * themselves are applied during battlefield entry.
     */
    private static boolean hasEnterWithCountersEffect(Card card, CounterType type) {
        return card.getStaticEffects().stream()
                .anyMatch(e -> (e instanceof EnterWithCountersEffect enterWith && enterWith.type() == type)
                        || (e instanceof ConditionalEffect conditional
                        && conditional.wrapped() instanceof EnterWithCountersEffect wrapped
                        && wrapped.type() == type));
    }

    /**
     * Gives the entry triggers of {@code card} put on the stack since {@code stackSizeBeforeEtb} the card its spell
     * {@code entry} sacrificed as a cost and the gift it promised, which those triggers read.
     */
    public void carryCastContextToEntryTriggers(GameData gameData, Card card, StackEntry entry,
                                                int stackSizeBeforeEtb) {
        Card sacrificedCard = entry.getSacrificedCard() != null
                ? entry.getSacrificedCard() : entry.getSacrificedCardSnapshot();
        for (int i = stackSizeBeforeEtb; i < gameData.stack.size(); i++) {
            StackEntry triggeredEntry = gameData.stack.get(i);
            if (triggeredEntry.getCard() == null || !card.getId().equals(triggeredEntry.getCard().getId())) {
                continue;
            }
            if (sacrificedCard != null) {
                triggeredEntry.setSacrificedCardId(entry.getSacrificedCardId());
                triggeredEntry.setSacrificedCardSnapshot(sacrificedCard);
                triggeredEntry.setSacrificedCard(sacrificedCard);
            }
            if (entry.isGiftPromised()) {
                triggeredEntry.setGiftPromised(true);
            }
        }
    }
}
