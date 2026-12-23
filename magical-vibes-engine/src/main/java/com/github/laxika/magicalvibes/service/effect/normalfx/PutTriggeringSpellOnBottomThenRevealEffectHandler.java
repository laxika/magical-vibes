package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutTriggeringSpellOnBottomThenRevealEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Resolves Neera's spell-bottoming; the reveal, the free cast and the bottoming of the rest follow as steps. */
@Component
public class PutTriggeringSpellOnBottomThenRevealEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final StateTriggerService stateTriggerService;

    public PutTriggeringSpellOnBottomThenRevealEffectHandler(
            GameLogService gameLogService,
            StateTriggerService stateTriggerService) {
        this.gameLogService = gameLogService;
        this.stateTriggerService = stateTriggerService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutTriggeringSpellOnBottomThenRevealEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID triggeringCardId = entry.getTriggeringCardId();
        if (triggeringCardId == null) {
            return;
        }

        StackEntry spell = gameData.stack.stream()
                .filter(candidate -> candidate != entry)
                .filter(candidate -> candidate.getCard() != null)
                .filter(candidate -> triggeringCardId.equals(candidate.getCard().getId()))
                .findFirst()
                .orElse(null);
        if (spell == null) {
            return;
        }

        if (spell.isCopy()) {
            // A copy of a spell put into a library ceases to exist (CR 704.5e), so nothing is added to the
            // library, but "if you do" still lets the reveal happen.
            gameData.stack.remove(spell);
            stateTriggerService.cleanupResolvedStateTrigger(gameData, spell);
            gameLogService.append(gameData, GameLog.text("A copy of a spell is put on the bottom of its owner's library and ceases to exist."));
            revealNext(entry, ((PutTriggeringSpellOnBottomThenRevealEffect) effect).predicate());
            return;
        }

        Card physicalCard = spell.getPhysicalCard();
        UUID ownerId = spell.getOwnerId();
        if (physicalCard == null || ownerId == null || gameData.playerDecks.get(ownerId) == null) {
            return;
        }

        gameData.stack.remove(spell);
        stateTriggerService.cleanupResolvedStateTrigger(gameData, spell);
        // A replaced move is still the action the "if you do" asks about, as for a cost (CR 118.11).
        if (SpellDeparture.intoLibrary(gameData, gameLogService, spell, SpellDeparture.BOTTOM)) {
            gameLogService.append(gameData, GameLog.cardThen(physicalCard,
                    " is put on the bottom of its owner's library."));
        }

        revealNext(entry, ((PutTriggeringSpellOnBottomThenRevealEffect) effect).predicate());
    }

    /**
     * "If you do, reveal cards from the top of your library until you reveal a [card]. You may cast that card without
     * paying its mana cost. Then put all revealed cards not cast this way on the bottom of your library in a random
     * order": the steps that follow this one in the resolution (CR 608.2c), the cast made from the library during it
     * (CR 608.2g).
     */
    private static void revealNext(StackEntry entry, CardPredicate until) {
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(
                new RevealCardsFromTopUntilEffect(until),
                CastCardEffect.of(Subjects.revealedThisWay(until)).withoutPayingItsManaCost(),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.revealedThisWay())));
    }
}
