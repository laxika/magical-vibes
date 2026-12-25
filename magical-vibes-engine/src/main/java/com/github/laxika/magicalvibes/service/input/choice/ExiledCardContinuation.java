package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileReducedCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Cards chosen from among exiled ones are cast, put onto the battlefield, may be played later, or are the ones left out
 * when the others are cast.
 */
@Component
public class ExiledCardContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final ExileFreeCastQueueSupport freeCastQueue;
    private final ExileFreeCastSupport freeCast;
    private final ExileReducedCastSupport reducedCast;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    // @Lazy: a cast ends through the input services, which the answers of its choices come from.
    public ExiledCardContinuation(@Lazy ExileFreeCastQueueSupport freeCastQueue, @Lazy ExileFreeCastSupport freeCast,
                                  @Lazy ExileReducedCastSupport reducedCast,
                                  @Lazy GraveyardReturnSupport graveyardReturnSupport,
                                  @Lazy InteractionHandlerRegistry interactionHandlerRegistry,
                                  GameLogService gameLogService) {
        this.freeCastQueue = freeCastQueue;
        this.freeCast = freeCast;
        this.reducedCast = reducedCast;
        this.graveyardReturnSupport = graveyardReturnSupport;
        this.interactionHandlerRegistry = interactionHandlerRegistry;
        this.gameLogService = gameLogService;
    }

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.CastWithoutPaying.class, CardChoiceContext.CastCopiesWithoutPaying.class,
                CardChoiceContext.CastOneWithoutPaying.class, CardChoiceContext.CastForManaCost.class,
                CardChoiceContext.MayPlayExiledCard.class, CardChoiceContext.PutOntoBattlefield.class,
                CardChoiceContext.SetAsideThenCastOthers.class);
    }

    /**
     * Refuses cards that have left exile, and cards over the total mana value. Each spell counts with its own mana
     * value, so a split card counts only the half being cast and an adventurer card the face being cast (CR 709.3a,
     * 716.3a). Its half or face is not chosen yet, so the cheapest one must fit now and the casts spend the actual ones.
     */
    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        if (cards.stream().anyMatch(card -> gameData.findExiledCard(card.getId()) == null)) {
            throw new IllegalStateException("Chosen card is no longer exiled");
        }
        if (context.maxTotalManaValue() != null && cards.stream()
                .mapToInt(card -> ExileFreeCastQueueSupport.smallestFreeCastManaValue(gameData, card))
                .sum() > context.maxTotalManaValue()) {
            throw new IllegalStateException("The chosen cards exceed the total mana value limit");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        List<UUID> cardIds = cards.stream().map(Card::getId).toList();
        return switch (context) {
            case CardChoiceContext.CastWithoutPaying cast -> {
                gameData.pendingFreeCastManaValueBudget = cast.maxTotalManaValue();
                gameData.pendingFreeCastSpellManaValueCap = cast.maxSpellManaValue();
                freeCastQueue.castChosenSpellsWithoutPaying(gameData, player, cardIds);
                yield Epilogue.NONE;
            }
            case CardChoiceContext.CastCopiesWithoutPaying cast -> {
                gameData.pendingFreeCastManaValueBudget = cast.maxTotalManaValue();
                cast.copyIds().stream().filter(copyId -> !cardIds.contains(copyId))
                        .forEach(gameData::removeFromExile);
                freeCastQueue.queueCopiesForFreeCast(gameData, player.getId(), cardIds);
                yield Epilogue.NONE;
            }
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
            case CardChoiceContext.SetAsideThenCastOthers others ->
                    castOthers(gameData, others, cardIds.getFirst());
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

    private Epilogue castOthers(GameData gameData, CardChoiceContext.SetAsideThenCastOthers others, UUID setAsideId) {
        // Either face may be the spell cast (CR 716.3a, 712.8c).
        List<Card> castable = gameData.exiledCards(others.cardIds()).stream()
                .filter(card -> !card.getId().equals(setAsideId))
                .filter(card -> freeCastQueue.offerFaces(gameData, card, ExiledCardContinuation::isSpell))
                .toList();
        if (castable.isEmpty()) {
            return Epilogue.FINISH;
        }
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(others.maxCastCount(),
                others.casterId(), castable,
                GameText.plain("You may cast up to two spells from among the other exiled cards without paying "
                        + "their mana costs."),
                new CardChoiceContext.CastWithoutPaying()));
        return Epilogue.NEXT_PROMPT;
    }

    private static boolean isSpell(Card card) {
        return !card.hasType(CardType.LAND)
                && (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)
                || card.getType().isPermanentType()
                || card.getAdditionalTypes().stream().anyMatch(CardType::isPermanentType));
    }
}
