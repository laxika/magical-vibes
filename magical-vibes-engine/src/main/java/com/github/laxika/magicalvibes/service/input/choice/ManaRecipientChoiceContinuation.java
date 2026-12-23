package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * The player a mana ability adds its mana to (Valleymaker): the mana goes into the chosen player's pool and the answer
 * ends with {@link Epilogue#WITHOUT_RESUMING_PARKED}, as a mana ability doesn't change who has priority and resumes
 * nothing. Mana of any one color asks the chosen player that color first ({@link Epilogue#NONE}).
 */
@Component
@RequiredArgsConstructor
public class ManaRecipientChoiceContinuation
        implements PermanentChoiceContinuation<PermanentChoiceContext.ManaAbilityAddToChosenPlayer> {

    private final GameLogService gameLogService;
    private final ObjectProvider<InteractionHandlerRegistry> interactionHandlerRegistry;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends PermanentChoiceContext.ManaAbilityAddToChosenPlayer>> contextTypes() {
        return Set.of(PermanentChoiceContext.ManaAbilityAddToChosenPlayer.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext.ManaAbilityAddToChosenPlayer context,
                          UUID chosenPlayerId) {
        if (context.anyColor()) {
            ChoiceContext.ChosenPlayerManaColorChoice colorChoice =
                    new ChoiceContext.ChosenPlayerManaColorChoice(
                            chosenPlayerId, context.controllerId(), chosenPlayerId,
                            context.provenance(), context.amount());
            interactionHandlerRegistry.getObject().begin(gameData, new PendingInteraction.ColorChoice(
                    chosenPlayerId, null, null, colorChoice,
                    ManaColor.COLORS.stream().map(Enum::name).toList(),
                    "Choose a color of mana to add."));
            return Epilogue.NONE;
        }

        return manaChoiceSupport.addingProducedMana(gameData, () -> addMana(gameData, context, chosenPlayerId));
    }

    private Epilogue addMana(GameData gameData, PermanentChoiceContext.ManaAbilityAddToChosenPlayer context,
                             UUID chosenPlayerId) {
        ManaColor color = ManaProductionSupport.effectiveColor(gameData, context.controllerId(), context.color());
        ManaPool pool = gameData.playerManaPools.get(chosenPlayerId);
        if (pool != null && context.amount() > 0) {
            pool.add(color, context.amount(), context.provenance());
        }
        String playerName = gameData.playerIdToName.get(chosenPlayerId);
        gameLogService.append(gameData, GameLog.text(playerName + " adds " + context.amount() + " "
                + color.getCode() + " from " + context.sourceCardName() + "."));
        return Epilogue.WITHOUT_RESUMING_PARKED;
    }
}
