package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** The chosen cards of the player's graveyard are exiled for damage that isn't dealt to them. */
@Component
@RequiredArgsConstructor
public class ExileForDamageContinuation implements CardChoiceContinuation<CardChoiceContext.ExileForDamage> {

    private final GraveyardService graveyardService;

    @Override
    public Set<Class<? extends CardChoiceContext.ExileForDamage>> contextTypes() {
        return Set.of(CardChoiceContext.ExileForDamage.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ExileForDamage context,
                          List<Card> chosen) {
        graveyardService.exileChosenCardsFromGraveyard(gameData, player.getId(),
                chosen.stream().map(Card::getId).toList());
        return Epilogue.FINISH;
    }
}
