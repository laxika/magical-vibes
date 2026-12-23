package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * "Add N mana of one color and N mana of a different color" spendable only on creature or enchantment spells, in two
 * picks: the first colour's mana is added and the second is asked from the other colours, then the second's mana is
 * added and the answer ends.
 */
@Component
@RequiredArgsConstructor
public class DifferentColorManaContinuation implements ListChoiceContinuation<ChoiceContext.DifferentColorManaChoice> {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext.DifferentColorManaChoice>> contextTypes() {
        return Set.of(ChoiceContext.DifferentColorManaChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.DifferentColorManaChoice ctx,
                         ListAnswer answer) {
        ManaColor.valueOf(answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.DifferentColorManaChoice ctx,
                          ListAnswer answer) {
        return manaChoiceSupport.addingProducedMana(gameData, () -> addChosenMana(gameData, player, ctx, answer));
    }

    private Epilogue addChosenMana(GameData gameData, Player player, ChoiceContext.DifferentColorManaChoice ctx,
                                   ListAnswer answer) {
        ManaColor manaColor = ManaColor.valueOf(answer.key());
        ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
        new ManaRestriction.CreatureOrEnchantmentSpells().applyTo(manaPool,
                ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), manaColor), ctx.amount(),
                ctx.provenance());

        if (ctx.firstColor() == null) {
            List<String> remainingColors = ManaColor.COLORS.stream()
                    .filter(color -> color != manaColor)
                    .map(Enum::name)
                    .toList();
            ChoiceContext.DifferentColorManaChoice nextContext =
                    new ChoiceContext.DifferentColorManaChoice(
                            ctx.playerId(), ctx.amount(), ctx.restriction(), manaColor, ctx.provenance());
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, nextContext, remainingColors,
                    "Choose a different color of mana to add."));
            return Epilogue.PUBLISH_STATE;
        }

        String manaWord = ctx.amount() == 1 ? "one" : String.valueOf(ctx.amount());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + manaWord
                + " " + ctx.firstColor().name().toLowerCase() + " and " + manaWord + " "
                + manaColor.name().toLowerCase() + " mana (creature or enchantment spells only)."));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
