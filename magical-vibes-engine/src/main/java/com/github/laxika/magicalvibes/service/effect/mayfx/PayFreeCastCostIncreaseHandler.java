package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceSpellHandlerService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Answers the cost-increase payment question of a free cast ({@link PayFreeCastCostIncreaseEffect}). The caster has
 * activated the mana abilities they chose while it was asked (CR 601.2g); accepted with enough mana in the pool, the
 * paused flow goes on and pays from it, otherwise the card is not cast. A payment asked after the spell's targets were
 * chosen ({@link PayFreeCastCostIncreaseEffect.AfterTargets}) is paid here and completes the target choice again.
 */
@Component
public class PayFreeCastCostIncreaseHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    @Autowired
    @Lazy
    private SpellCastingService spellCastingService;
    @Autowired
    @Lazy
    private ExileFreeCastSupport exileFreeCastSupport;
    @Autowired
    @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Autowired
    @Lazy
    private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @Autowired
    @Lazy
    private PermanentChoiceSpellHandlerService permanentChoiceSpellHandlerService;

    public PayFreeCastCostIncreaseHandler(GameLogService gameLogService) {
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PayFreeCastCostIncreaseEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        PayFreeCastCostIncreaseEffect payment = ability.effects().stream()
                .filter(PayFreeCastCostIncreaseEffect.class::isInstance)
                .map(PayFreeCastCostIncreaseEffect.class::cast)
                .findFirst()
                .orElseThrow();
        boolean paid = accepted && spellCastingService.canPayFreeCastCostIncreases(
                gameData, player.getId(), ability.sourceCard(), payment.zone(), payment.paused().baseGenericCost(),
                payment.paused().targetIds());
        if (!paid) {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername()
                    + (payment.paused().baseGenericCost() > 0 ? " doesn't pay the cost of "
                    : " doesn't pay the cost increase of "), ability.sourceCard(), "."));
        }
        resume(gameData, player, ability, payment, payment.paused(), paid, !paid);
    }

    /**
     * The payment question {@code ability} asks for a total cost its caster can't pay even with mana abilities, known
     * once the spell's targets are chosen (CR 601.2f): the spell can't be cast (CR 601.2h), and the cast flow it came
     * from is answered as if the payment were declined. One line logs that the card isn't cast: the flow's own, which
     * says where the card goes, or else this one, the flow's "declines to cast" line left out.
     */
    public void abandonUnpayable(GameData gameData, UUID casterId, PendingMayAbility ability) {
        PayFreeCastCostIncreaseEffect payment = ability.effects().stream()
                .filter(PayFreeCastCostIncreaseEffect.class::isInstance)
                .map(PayFreeCastCostIncreaseEffect.class::cast)
                .findFirst()
                .orElseThrow();
        boolean reportedHere = !declineLogsUncastCard(payment.paused());
        if (reportedHere) {
            gameLogService.append(gameData, GameLog.cardThen(ability.sourceCard(),
                    " can't be cast: its cost can't be paid."));
        }
        resume(gameData, new Player(casterId, gameData.playerIdToName.get(casterId)), ability, payment,
                payment.paused(), false, reportedHere);
    }

    /**
     * Whether the cast flow {@code paused} came from, answered as declined, logs that its card can't be cast and where
     * it goes; the others log a "declines to cast" line or nothing.
     */
    private static boolean declineLogsUncastCard(PayFreeCastCostIncreaseEffect.PausedCast paused) {
        return switch (paused) {
            case PayFreeCastCostIncreaseEffect.AfterTargets afterTargets ->
                    declineLogsUncastCard(afterTargets.origin());
            case PayFreeCastCostIncreaseEffect.AfterGraveyardTargets afterGraveyardTargets ->
                    afterGraveyardTargets.origin() instanceof PayFreeCastCostIncreaseEffect.QueueCast
                            || declineLogsUncastCard(afterGraveyardTargets.origin());
            case PayFreeCastCostIncreaseEffect.ExileCast ignored -> true;
            case PayFreeCastCostIncreaseEffect.QueueEntryCast ignored -> true;
            case PayFreeCastCostIncreaseEffect.QueueCast ignored -> false;
        };
    }

    /**
     * Answers the cast flow {@code paused} came from. {@code uncastReported}: unpaid, the card's not being cast is
     * logged already (as unpayable, or as its payment declined), so a flow that would log its decline leaves that
     * line out.
     */
    private void resume(GameData gameData, Player player, PendingMayAbility ability,
                        PayFreeCastCostIncreaseEffect payment, PayFreeCastCostIncreaseEffect.PausedCast paused,
                        boolean paid, boolean uncastReported) {
        switch (paused) {
            case PayFreeCastCostIncreaseEffect.AfterTargets afterTargets -> resumeAfterTargets(gameData, player,
                    ability, payment, afterTargets, paid, uncastReported);
            case PayFreeCastCostIncreaseEffect.AfterGraveyardTargets afterGraveyardTargets ->
                    resumeAfterGraveyardTargets(gameData, player, ability, payment, afterGraveyardTargets, paid,
                            uncastReported);
            case PayFreeCastCostIncreaseEffect.QueueEntryCast queued -> exileFreeCastQueueSupport
                    .resumePreparedCastAfterCostIncreaseDecision(gameData, queued, payment.zone(), paid);
            case PayFreeCastCostIncreaseEffect.ExileCast exile -> exileFreeCastSupport.resumeAfterCostIncreaseDecision(
                    gameData, player, payment.cardId(), exile.offer(), paid);
            case PayFreeCastCostIncreaseEffect.QueueCast ignored -> exileFreeCastQueueSupport
                    .resumeAfterCostIncreaseDecision(gameData, player.getId(), payment.cardId(), paid);
        }
    }

    /**
     * Paid, the spell's cost increases are paid from the pool, the card leaves its zone as it is cast (CR 601.2a) and
     * the prepared spell's cast goes on with the graveyard cards it targets (CR 601.2h). Declined, the cast flow it
     * came from is answered as declined, the card still where that flow left it; a queued card, which the queue took
     * up already, is skipped as its prepared spell is.
     */
    private void resumeAfterGraveyardTargets(GameData gameData, Player player, PendingMayAbility ability,
                                             PayFreeCastCostIncreaseEffect payment,
                                             PayFreeCastCostIncreaseEffect.AfterGraveyardTargets afterGraveyardTargets,
                                             boolean paid, boolean uncastReported) {
        if (!paid) {
            gameData.spellsGrantedHasteOnEntry.remove(payment.cardId());
            gameData.spellsGrantedSuspendHasteOnEntry.remove(payment.cardId());
            StackEntry entry = afterGraveyardTargets.entry();
            if (afterGraveyardTargets.origin() instanceof PayFreeCastCostIncreaseEffect.QueueCast) {
                // The queue took the card up already: it is skipped as an uncast card, a copy ceasing to exist
                // (CR 707.10a).
                exileFreeCastQueueSupport.resumePreparedCastAfterCostIncreaseDecision(gameData,
                        new PayFreeCastCostIncreaseEffect.QueueEntryCast(entry,
                                entry.getPhysicalCard() != null ? entry.getPhysicalCard() : entry.getCard()),
                        payment.zone(), false);
                return;
            }
            resume(gameData, player, ability, payment, afterGraveyardTargets.origin(), false, uncastReported);
            return;
        }
        spellCastingService.payFreeCastCostIncreases(gameData, player.getId(), ability.sourceCard(), payment.zone(),
                afterGraveyardTargets.baseGenericCost(), afterGraveyardTargets.targetIds());
        freeCastCostIncreaseSupport.leaveZone(gameData, payment.cardId(), payment.zone(),
                afterGraveyardTargets.origin());
        StackEntry entry = afterGraveyardTargets.entry();
        exileFreeCastQueueSupport.completeCastAfterGraveyardTargets(gameData, entry, entry.getTargetCardIds());
    }

    /**
     * Paid, the spell's cost increases are paid from the pool, the card leaves its zone as it is cast (CR 601.2a) and
     * its target choice is completed again with the target it chose, which isn't checked again (CR 601.2c, 608.2b).
     * Declined, the cast flow it came from is answered as declined, the card still where that flow left it.
     */
    private void resumeAfterTargets(GameData gameData, Player player, PendingMayAbility ability,
                                    PayFreeCastCostIncreaseEffect payment,
                                    PayFreeCastCostIncreaseEffect.AfterTargets afterTargets, boolean paid,
                                    boolean uncastReported) {
        if (!paid) {
            gameData.spellsGrantedHasteOnEntry.remove(payment.cardId());
            gameData.spellsGrantedSuspendHasteOnEntry.remove(payment.cardId());
            resume(gameData, player, ability, payment, afterTargets.origin(), false, uncastReported);
            return;
        }
        spellCastingService.payFreeCastCostIncreases(gameData, player.getId(), ability.sourceCard(), payment.zone(),
                afterTargets.baseGenericCost(), afterTargets.targetIds());
        freeCastCostIncreaseSupport.leaveZone(gameData, payment.cardId(), payment.zone(), afterTargets.origin());
        gameData.freeCastTargetsChosenBeforePayment.add(payment.cardId());
        UUID chosenId = afterTargets.chosenId();
        switch (afterTargets.targetChoice()) {
            case PermanentChoiceContext.ExileCastSpellTarget choice -> permanentChoiceSpellHandlerService
                    .handleExileCastSpellTarget(gameData, chosenId, choice);
            case PermanentChoiceContext.FreeCastTargets choice -> permanentChoiceSpellHandlerService
                    .completeFreeCastTargets(gameData, choice);
            default -> throw new IllegalStateException("Not a free-cast target choice: " + afterTargets.targetChoice());
        }
    }
}
