package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePermanentsEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The permanents a {@code ChoosePermanentsEffect} chooses for the effect parked in {@code pendingEffectResolutionEntry},
 * which goes on with them, checked by its handler (minimum, different qualities, total power, mana to pay for them). It
 * ends with {@link Epilogue#FINISH}, or with the prompt of the next player's choice when one follows.
 */
@Component
@RequiredArgsConstructor
public class ParkedEntryMultiChoiceContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext.ChoosePermanents> {

    private final ChoosePermanentsEffectHandler choosePermanentsEffectHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext.ChoosePermanents>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ChoosePermanents.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext.ChoosePermanents context,
                         List<UUID> permanentIds) {
        choosePermanentsEffectHandler.validateChoice(gameData, player.getId(), permanentIds, context);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext.ChoosePermanents context,
                          List<UUID> permanentIds) {
        return choosePermanentsEffectHandler.completeMultiChoice(gameData, permanentIds, context)
                ? Epilogue.NONE : Epilogue.FINISH;
    }
}
