package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileReducedCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Cards chosen from among exiled ones are cast, put onto the battlefield or may be played later. */
@Component
public class ExiledCardContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final ExileFreeCastSupport freeCast;
    private final ExileReducedCastSupport reducedCast;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GameLogService gameLogService;

    // @Lazy: a cast ends through the input services, which the answers of its choices come from.
    public ExiledCardContinuation(@Lazy ExileFreeCastSupport freeCast,
                                  @Lazy ExileReducedCastSupport reducedCast,
                                  @Lazy GraveyardReturnSupport graveyardReturnSupport,
                                  GameLogService gameLogService) {
        this.freeCast = freeCast;
        this.reducedCast = reducedCast;
        this.graveyardReturnSupport = graveyardReturnSupport;
        this.gameLogService = gameLogService;
    }

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.CastOneWithoutPaying.class, CardChoiceContext.CastForManaCost.class,
                CardChoiceContext.MayPlayExiledCard.class, CardChoiceContext.PutOntoBattlefield.class);
    }

    /** Refuses cards that have left exile. */
    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        if (cards.stream().anyMatch(card -> gameData.findExiledCard(card.getId()) == null)) {
            throw new IllegalStateException("Chosen card is no longer exiled");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        List<UUID> cardIds = cards.stream().map(Card::getId).toList();
        return switch (context) {
            case CardChoiceContext.CastOneWithoutPaying ignored when cards.isEmpty() -> castsNothing(gameData, player);
            case CardChoiceContext.CastOneWithoutPaying ignored -> {
                freeCast.castFromExileWithoutPaying(gameData, player, cardIds.getFirst());
                yield Epilogue.NONE;
            }
            case CardChoiceContext.CastForManaCost ignored when cards.isEmpty() -> castsNothing(gameData, player);
            case CardChoiceContext.CastForManaCost ignored -> {
                reducedCast.castFromExileWithNormalCostDuringResolution(gameData, player, cardIds.getFirst());
                yield Epilogue.NONE;
            }
            case CardChoiceContext.MayPlayExiledCard play -> {
                mayPlay(gameData, player.getId(), cards.getFirst(), play);
                yield Epilogue.FINISH;
            }
            case CardChoiceContext.PutOntoBattlefield ignored -> {
                if (!cards.isEmpty() && gameData.removeFromExile(cardIds.getFirst())) {
                    graveyardReturnSupport.putCardOntoBattlefieldFromExile(gameData, player.getId(), cards.getFirst());
                }
                yield Epilogue.FINISH;
            }
            default -> throw new IllegalStateException("Not a choice of exiled cards: " + context);
        };
    }

    private Epilogue castsNothing(GameData gameData, Player player) {
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " casts no spells."));
        return Epilogue.FINISH;
    }

    private void mayPlay(GameData gameData, UUID playerId, Card chosen, CardChoiceContext.MayPlayExiledCard play) {
        Duration duration = play.duration();
        boolean whileExiled = Duration.PERMANENT.equals(duration);
        gameData.grantExilePlayPermission(chosen.getId(), new ExilePlayPermissionEffect(playerId)
                        .withWithoutPayingManaCost(play.withoutPayingManaCost())
                        .withManaSpending(whileExiled ? play.manaSpending() : AnyManaSpending.NONE),
                null, playerId, duration);
        if (!whileExiled) {
            gameData.grantExileManaSpending(chosen.getId(), playerId, duration, play.manaSpending());
        }
        gameLogService.append(gameData, GameLog.cardThen(chosen, whileExiled
                ? " may be cast for as long as it remains exiled."
                : Duration.UNTIL_END_OF_TURN.equals(duration) ? " may be played until the end of this turn."
                : Duration.UNTIL_YOUR_NEXT_END_STEP.equals(duration)
                ? " may be played until its controller's next end step."
                : " may be played until the end of its controller's next turn."));
    }
}
