package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetPermanentIntoLibraryNFromTopEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link PutTargetPermanentIntoLibraryNFromTopEffect}: the permanent its subject names goes into its owner's
 * library N from the top, or, for a {@code canTargetSpell} effect whose target is a spell on the stack, that spell
 * does. Removing a spell from the stack is not countering it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PutTargetPermanentIntoLibraryNFromTopEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final StateTriggerService stateTriggerService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutTargetPermanentIntoLibraryNFromTopEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PutTargetPermanentIntoLibraryNFromTopEffect) effect;

        Permanent target = subjectResolutionService.permanent(gameData, entry, effect, e.subject());
        if (target == null) {
            if (e.canTargetSpell() && entry.getTargetId() != null) {
                putSpellIntoLibrary(gameData, entry.getTargetId(), position(gameData, entry, e));
            }
            return;
        }

        int position = position(gameData, entry, e);
        if (permanentRemovalService.removePermanentToLibraryPosition(gameData, target, position)) {
            String ordinal = ordinalPhrase(position);
            gameLogService.append(gameData, GameLog.builder().card(target.getCard()).text(" is put " + ordinal + " its owner's library.").build());
            log.info("Game {} - {} put {} library (position {})", gameData.id, target.getCard().getName(), ordinal, position);
        }

        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    private int position(GameData gameData, StackEntry entry, PutTargetPermanentIntoLibraryNFromTopEffect e) {
        return Math.max(0, amountEvaluationService.evaluate(gameData, e.position(),
                AmountContext.forStackEntry(entry, gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()))));
    }

    private void putSpellIntoLibrary(GameData gameData, UUID targetCardId, int position) {
        StackEntry target = gameQueryService.findStackEntryByCardId(gameData, targetCardId);
        if (target == null) {
            log.info("Game {} - Spell tuck target no longer on stack", gameData.id);
            return;
        }

        StackEntryType type = target.getEntryType();
        if (type == StackEntryType.ACTIVATED_ABILITY || type == StackEntryType.TRIGGERED_ABILITY) {
            log.info("Game {} - Spell tuck ignores ability on stack", gameData.id);
            return;
        }

        gameData.stack.remove(target);
        stateTriggerService.cleanupResolvedStateTrigger(gameData, target);

        // A copy of a spell ceases to exist off the stack (CR 704.5e), so it is never put into a library.
        if (!target.isCopy()) {
            Card spell = target.getPhysicalCard();
            if (target.isCastWithFlashback()) {
                gameData.addToExile(target.getOwnerId(), spell);
                gameLogService.append(gameData, GameLog.cardThen(spell, " is exiled instead of leaving the stack for another zone."));
                return;
            }
            UUID ownerId = spell.getOwnerId() != null ? spell.getOwnerId() : target.getOwnerId();
            List<Card> library = gameData.playerDecks.get(ownerId);
            library.add(Math.min(position, library.size()), spell);
        }

        String ordinal = ordinalPhrase(position);
        gameLogService.append(gameData, GameLog.builder()
                .card(target.getCard())
                .text(" is put " + ordinal + " its owner's library.")
                .build());
        log.info("Game {} - spell {} put {} library (position {})",
                gameData.id, target.getCard().getName(), ordinal, position);
    }

    private static String ordinalPhrase(int position) {
        return switch (position) {
            case 0 -> "on top of";
            case 1 -> "second from the top of";
            case 2 -> "third from the top of";
            default -> (position + 1) + "th from the top of";
        };
    }
}
