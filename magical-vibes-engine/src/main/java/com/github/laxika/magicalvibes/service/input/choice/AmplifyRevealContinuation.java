package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldPlacementService;
import com.github.laxika.magicalvibes.service.battlefield.ResolvedPermanentSpellEntrySupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** The chosen hand cards are revealed, and the amplified permanent enters with that many of them counted. */
@Component
public class AmplifyRevealContinuation implements CardChoiceContinuation<CardChoiceContext.AmplifyReveal> {

    private final CardRevealService cardRevealService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final BattlefieldPlacementService battlefieldPlacementService;
    private final ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;

    public AmplifyRevealContinuation(CardRevealService cardRevealService,
                                     @Lazy BattlefieldEntryBatchSupport battlefieldEntryBatchSupport,
                                     @Lazy BattlefieldPlacementService battlefieldPlacementService,
                                     @Lazy ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport) {
        this.cardRevealService = cardRevealService;
        this.battlefieldEntryBatchSupport = battlefieldEntryBatchSupport;
        this.battlefieldPlacementService = battlefieldPlacementService;
        this.resolvedPermanentSpellEntrySupport = resolvedPermanentSpellEntrySupport;
    }

    @Override
    public Set<Class<? extends CardChoiceContext.AmplifyReveal>> contextTypes() {
        return Set.of(CardChoiceContext.AmplifyReveal.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.AmplifyReveal context,
                          List<Card> chosen) {
        cardRevealService.revealChosenHandCards(gameData, player.getId(), chosen);
        context.entry().permanent().setAmplifyRevealedCards(chosen.size());
        if (!battlefieldEntryBatchSupport.completeNativeChoice(gameData, context.entry())) {
            battlefieldPlacementService.place(gameData, context.entry());
            resolvedPermanentSpellEntrySupport.finishResumedEntry(gameData, context.entry());
        }
        return Epilogue.FINISH;
    }
}
