package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardOrderContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ZyymRevealHandEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.mayfx.ZyymRevealHandEffectMayHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** The first card of an ordered hand is revealed, and its revealer is asked whether to reveal the next. */
@Component
@RequiredArgsConstructor
public class HandRevealOrderContinuation implements CardOrderContinuation<CardOrderContext.HandRevealOrder> {

    private final ZyymRevealHandEffectMayHandler zyymRevealHandEffectMayHandler;

    @Override
    public Set<Class<? extends CardOrderContext.HandRevealOrder>> contextTypes() {
        return Set.of(CardOrderContext.HandRevealOrder.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardOrderContext.HandRevealOrder context,
                          List<Card> ordered) {
        ZyymRevealHandEffect effect = new ZyymRevealHandEffect(
                player.getId(), ordered.stream().map(Card::getId).toList(), List.of(), 0);
        zyymRevealHandEffectMayHandler.handle(gameData, player, true, new PendingMayAbility(
                context.sourceCard(), context.controllerId(), List.of(effect),
                GameText.plain("Reveal another card?"), player.getId(), null, context.sourcePermanentId()));
        return Epilogue.NONE;
    }
}
