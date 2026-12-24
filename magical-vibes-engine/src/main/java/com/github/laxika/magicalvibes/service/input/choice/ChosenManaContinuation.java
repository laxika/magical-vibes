package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.amount.DevotionToColor;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ReplaceLandManaWithColorEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * The mana color choices whose amount or effect the chosen color decides: mana equal to the devotion to it, the next
 * symbol of an enchanted permanent's mana cost, and the color all lands produce this turn. Mana of a chosen color in a
 * known amount is {@link ManaColorChoiceContinuation}'s.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChosenManaContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(
                ChoiceContext.DevotionManaColorChoice.class,
                ChoiceContext.EnchantedManaCostChoice.class,
                ChoiceContext.AllLandsProduceChosenColorChoice.class);
    }

    /** Refuses an answer that isn't a mana type, or a color an enchanted land's next mana symbol doesn't allow. */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        ManaColor chosen = ManaColor.valueOf(answer.key());
        if (context instanceof ChoiceContext.EnchantedManaCostChoice cost
                && cost.choices().getFirst().stream().noneMatch(option -> option.color() == chosen)) {
            throw new IllegalArgumentException("Invalid mana color choice: " + answer.key());
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        return manaChoiceSupport.addingManaOfActivation(gameData, () -> switch (context) {
            case ChoiceContext.DevotionManaColorChoice ctx ->
                    addDevotionMana(gameData, player, answer.key(), ctx);
            case ChoiceContext.EnchantedManaCostChoice ctx ->
                    addEnchantedManaCostMana(gameData, player, answer.key(), ctx);
            case ChoiceContext.AllLandsProduceChosenColorChoice ctx ->
                    makeLandsProduceChosenColor(gameData, answer.key(), ctx);
            default -> throw new IllegalStateException("Not a chosen-mana choice: " + context);
        });
    }

    private Epilogue addDevotionMana(GameData gameData, Player player, String colorName,
                                     ChoiceContext.DevotionManaColorChoice ctx) {
        ManaColor manaColor = ManaColor.valueOf(colorName);

        Permanent source = ctx.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ctx.sourcePermanentId());
        int amount = source == null && !ctx.sourcePlanar()
                ? 0
                : amountEvaluationService.evaluate(gameData,
                        new DevotionToColor(manaColor),
                        source == null
                                ? AmountContext.forCasting(ctx.playerId())
                                : AmountContext.forManaAbility(source, ctx.playerId())) * ctx.manaMultiplier();
        if (amount > 0) {
            ManaPool manaPool = gameData.playerManaPools.get(ctx.playerId());
            manaColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), manaColor);
            manaPool.add(manaColor, amount, ctx.provenance());
        }

        String manaWord = amount == 1 ? "one" : String.valueOf(amount);
        if (source == null) {
            gameLogService.append(gameData, GameLog.text(
                    player.getUsername() + " adds " + manaWord + " " + colorName.toLowerCase() + " mana."));
        } else {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " adds " + manaWord + " " + colorName.toLowerCase() + " mana from ",
                    source.getCard(), "."));
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private Epilogue addEnchantedManaCostMana(GameData gameData, Player player, String colorName,
                                              ChoiceContext.EnchantedManaCostChoice ctx) {
        ManaColor chosenColor = ManaColor.valueOf(colorName);
        ManaCost.ManaProductionOption chosenOption = ctx.choices().getFirst().stream()
                .filter(option -> option.color() == chosenColor)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid mana color choice: " + colorName));
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, ctx.playerId(), chosenColor);

        ManaPool pool = gameData.playerManaPools.get(ctx.playerId());
        int amount = chosenOption.amount();
        pool.add(effectiveColor, amount, ctx.provenance());
        String amountText = amount == 1 ? "one" : String.valueOf(amount);
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds " + amountText + " "
                + effectiveColor.getCode() + "."));

        List<List<ManaCost.ManaProductionOption>> remainingChoices =
                ctx.choices().subList(1, ctx.choices().size());
        if (!remainingChoices.isEmpty()) {
            ChoiceContext.EnchantedManaCostChoice nextContext =
                    new ChoiceContext.EnchantedManaCostChoice(
                            ctx.playerId(), remainingChoices, ctx.provenance());
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    ctx.playerId(), null, null, nextContext,
                    remainingChoices.getFirst().stream().map(option -> option.color().name()).toList(),
                    "Choose a color of mana to add."));
            return Epilogue.PUBLISH_STATE;
        }

        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    /**
     * Hall of Gemstone: until end of turn, lands tapped for mana produce the chosen color instead of any other
     * color, a floating land-mana replacement on every player.
     */
    private Epilogue makeLandsProduceChosenColor(GameData gameData, String chosenValue,
            ChoiceContext.AllLandsProduceChosenColorChoice ctx) {
        ManaColor color = ManaColor.valueOf(chosenValue);

        gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(ctx.sourceCardName(), ctx.sourcePermanentId(),
                ctx.controllerId(), new ReplaceLandManaWithColorEffect(color).replacing(Set.copyOf(ManaColor.COLORS))
                        .lasting(Duration.UNTIL_END_OF_TURN), null, Duration.UNTIL_END_OF_TURN));

        String playerName = gameData.playerIdToName.get(ctx.playerId());
        gameLogService.append(gameData, GameLog.text(playerName + " chooses "
                + color.name().toLowerCase() + "; lands produce that color this turn."));
        log.info("Game {} - Hall of Gemstone: lands produce {} this turn", gameData.id, color);

        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
