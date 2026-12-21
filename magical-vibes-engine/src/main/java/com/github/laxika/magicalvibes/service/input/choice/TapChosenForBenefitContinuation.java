package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.MakeCreatureUnblockableEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Taps the permanents chosen to pay for what a resolving ability gives its source:
 * <ul>
 *   <li>Myr Battlesphere: each tapped Myr gives it +1/+0, and it deals that much damage to the player or planeswalker
 *       it is attacking, even if it has left the battlefield;</li>
 *   <li>Siege Striker: each tapped permanent gives the source the record's boost;</li>
 *   <li>"tap N other untapped creatures you control: this can't be blocked this turn": exactly N or none, each still
 *       an other untapped creature the answering player controls; the source becomes unblockable only when all N
 *       became tapped.</li>
 * </ul>
 * The first two check state-based actions before going on with the resolution; the third ends keeping the priority
 * passes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TapChosenForBenefitContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final TapUntapSupport tapUntapSupport;
    private final DamageSupport damageSupport;
    private final MakeCreatureUnblockableEffectHandler makeCreatureUnblockableEffectHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.TapSubtypeBoost.class,
                MultiPermanentChoiceContext.TapAnyNumberBoostSelf.class,
                MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable.class);
    }

    /**
     * Each creature chosen to make the source unblockable must still be another untapped creature the answering player
     * controls.
     */
    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (context instanceof MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable tapCtx
                && permanentIds.stream().anyMatch(id -> {
                    Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                    return permanent == null || permanent.isTapped()
                            || !gameQueryService.isCreature(gameData, permanent)
                            || !player.getId().equals(gameQueryService.findPermanentController(gameData, id))
                            || id.equals(tapCtx.sourcePermanentId());
                })) {
            throw new IllegalStateException(
                    "A selected creature is no longer an eligible other untapped creature you control");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        UUID playerId = player.getId();
        return switch (context) {
            case MultiPermanentChoiceContext.TapSubtypeBoost ctx -> {
                tapSubtypeBoost(gameData, playerId, permanentIds, ctx);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.TapAnyNumberBoostSelf ctx -> {
                tapAnyNumberBoostSelf(gameData, playerId, permanentIds, ctx);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable ctx -> {
                tapOtherCreaturesForUnblockable(gameData, playerId, permanentIds, ctx);
                yield Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not a tap-for-a-benefit choice: " + context);
        };
    }

    private void tapSubtypeBoost(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                 MultiPermanentChoiceContext.TapSubtypeBoost context) {
        UUID sourcePermanentId = context.sourcePermanentId();
        int count = permanentIds.size();
        if (count == 0) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " chooses not to tap any Myr."));
            return;
        }
        List<Card> tappedCards = new ArrayList<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null) {
                perm.tap();
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(perm, playerId, false));
                tappedCards.add(perm.getCard());
            }
        }
        if (!tappedCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder().text(gameData.playerIdToName.get(playerId) + " taps "
                    + tappedCards.size() + " Myr: ").cards(tappedCards).text(".").build());
            log.info("Game {} - {} taps {} Myr for attack trigger", gameData.id,
                    gameData.playerIdToName.get(playerId), tappedCards.size());
        }

        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (sourcePermanent != null) {
            gameData.addPowerToughnessBoost(FaceDownVisibility.ref(gameData, sourcePermanent).renderPublic(),
                    sourcePermanent, count, 0);
            gameLogService.append(gameData,
                    GameLog.cardThen(sourcePermanent.getCard(), " gets +" + count + "/+0 until end of turn."));
            log.info("Game {} - {} gets +{}/+0", gameData.id, sourcePermanent.getCard().getName(), count);
        } else {
            log.info("Game {} - Source permanent no longer on battlefield, skipping boost", gameData.id);
        }

        // The damage is dealt even if the source left the battlefield (ruling), to the player or
        // planeswalker it is attacking; it is an ordinary damage event (CR 616.1).
        StackEntry damageEntry = context.damageEntry();
        UUID attackedId = damageEntry.getAttackedTargetId();
        Permanent attackedPermanent = attackedId == null || gameData.playerIds.contains(attackedId) ? null
                : gameQueryService.findPermanentById(gameData, attackedId);
        if (attackedId != null && (gameData.playerIds.contains(attackedId)
                || attackedPermanent != null && gameQueryService.isPlaneswalker(gameData, attackedPermanent))) {
            damageSupport.resolveAnyTargetDamage(gameData, damageEntry, attackedId, count, false);
        }
    }

    private void tapAnyNumberBoostSelf(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                       MultiPermanentChoiceContext.TapAnyNumberBoostSelf context) {
        List<Card> tappedCards = new ArrayList<>();
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null && !permanent.isTapped()) {
                permanent.tap();
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(permanent, playerId, false));
                tappedCards.add(permanent.getCard());
            }
        }

        int tappedCount = tappedCards.size();
        if (tappedCount == 0) {
            gameLogService.append(gameData,
                    GameLog.text(gameData.playerIdToName.get(playerId) + " chooses not to tap any permanents."));
            return;
        }
        gameLogService.append(gameData, GameLog.builder().text(gameData.playerIdToName.get(playerId)
                        + " taps " + tappedCount + " permanent" + (tappedCount == 1 ? "" : "s") + ": ")
                .cards(tappedCards).text(".").build());
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (source != null) {
            int powerBoost = context.powerPerPermanent() * tappedCount;
            int toughnessBoost = context.toughnessPerPermanent() * tappedCount;
            gameData.addPowerToughnessBoost(FaceDownVisibility.ref(gameData, source).renderPublic(), source,
                    powerBoost, toughnessBoost);
            gameLogService.append(gameData, GameLog.cardThen(source.getCard(),
                    " gets +" + powerBoost + "/+" + toughnessBoost + " until end of turn."));
            log.info("Game {} - {} gets +{}/+{}", gameData.id, source.getCard().getName(),
                    powerBoost, toughnessBoost);
        }
    }

    private void tapOtherCreaturesForUnblockable(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                                 MultiPermanentChoiceContext.TapOtherCreaturesForUnblockable context) {
        if (permanentIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " chooses not to tap other creatures."));
            return;
        }
        int tappedCount = 0;
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null && gameQueryService.isCreature(gameData, permanent)
                    && tapUntapSupport.tapPermanent(gameData, permanent)) {
                tappedCount++;
            }
        }
        if (tappedCount == context.requiredCount()) {
            Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
            makeCreatureUnblockableEffectHandler.makeUnblockableThisTurn(gameData, source,
                    source == null ? null : FaceDownVisibility.ref(gameData, source).renderPublic(),
                    context.sourcePermanentId(), playerId);
        }
    }
}
