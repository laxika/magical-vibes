package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedIfDefenderControlsMatchingPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LandwalkIgnoredForBlockingEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.GrantBasicLandTypeToTargetEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PhaseOutChosenTypeSupport;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A resolving spell or ability asks for a keyword or a type and then grants or acts on it: a keyword for its target
 * (for the stated duration), landwalk or snow landwalk of a chosen basic land type until end of turn, a basic land
 * type for its target lands, every card of a chosen permanent type returned from its controller's graveyard, or every
 * permanent of a chosen type phased out (Teferi's Realm).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GrantChoiceContinuation implements ListChoiceContinuation<ChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GraveyardService graveyardService;
    private final PhaseOutChosenTypeSupport phaseOutChosenTypeSupport;

    @Override
    public Set<Class<? extends ChoiceContext>> contextTypes() {
        return Set.of(ChoiceContext.KeywordGrantChoice.class, ChoiceContext.LandwalkGrantChoice.class,
                ChoiceContext.SnowLandwalkGrantChoice.class, ChoiceContext.AddBasicLandTypeChoice.class,
                ChoiceContext.PermanentTypeChoice.class, ChoiceContext.TeferisRealmTypeChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String key = answer.key();
        switch (context) {
            case ChoiceContext.KeywordGrantChoice choice -> keyword(choice, key);
            case ChoiceContext.LandwalkGrantChoice ignored -> {
                if (landwalk(key) == null) {
                    CardSubtype.valueOf(key);
                }
            }
            case ChoiceContext.SnowLandwalkGrantChoice ignored -> CardSubtype.valueOf(key);
            case ChoiceContext.AddBasicLandTypeChoice choice -> {
                CardSubtype subtype = CardSubtype.valueOf(key);
                if (!choice.allowedTypes().isEmpty() && !choice.allowedTypes().contains(subtype)) {
                    throw new IllegalArgumentException("Chosen basic land type is not allowed: " + key);
                }
            }
            case ChoiceContext.PermanentTypeChoice ignored -> {
                if (!CardType.valueOf(key).isPermanentType()) {
                    throw new IllegalArgumentException("Invalid permanent type choice: " + key);
                }
            }
            case ChoiceContext.TeferisRealmTypeChoice ignored -> {
            }
            default -> throw new IllegalStateException("Not a grant choice: " + context);
        }
    }

    private static Keyword keyword(ChoiceContext.KeywordGrantChoice choice, String key) {
        Keyword keyword;
        try {
            keyword = Keyword.valueOf(key);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid keyword choice: " + key);
        }
        if (!choice.options().contains(keyword)) {
            throw new IllegalArgumentException("Keyword not among valid options: " + key);
        }
        return keyword;
    }

    /** The landwalk keyword {@code key} names, or {@code null} when it names a basic land type instead. */
    private static Keyword landwalk(String key) {
        return key.endsWith("WALK") ? Keyword.valueOf(key) : null;
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext context, ListAnswer answer) {
        String key = answer.key();
        switch (context) {
            case ChoiceContext.KeywordGrantChoice choice -> grantKeyword(gameData, player, keyword(choice, key), choice);
            case ChoiceContext.LandwalkGrantChoice choice -> grantLandwalk(gameData, player, key, choice);
            case ChoiceContext.SnowLandwalkGrantChoice choice ->
                    grantSnowLandwalk(gameData, player, CardSubtype.valueOf(key), choice);
            case ChoiceContext.AddBasicLandTypeChoice choice ->
                    addBasicLandType(gameData, player, CardSubtype.valueOf(key), choice);
            case ChoiceContext.PermanentTypeChoice choice ->
                    returnPermanentType(gameData, CardType.valueOf(key), choice);
            case ChoiceContext.TeferisRealmTypeChoice choice -> {
                String display = "NON_AURA_ENCHANTMENT".equals(key) ? "non-Aura enchantment" : key.toLowerCase();
                String playerName = gameData.playerIdToName.get(choice.playerId());
                gameLogService.append(gameData, GameLog.text(playerName + " chooses " + display + "."));
                log.info("Game {} - {} chooses {} for Teferi's Realm", gameData.id, playerName, key);
                phaseOutChosenTypeSupport.phaseOutChosenType(gameData, choice.sourceCard(), key);
            }
            default -> throw new IllegalStateException("Not a grant choice: " + context);
        }
        return Epilogue.MAY_THEN_AUTO_PASS;
    }

    private void grantKeyword(GameData gameData, Player player, Keyword keyword, ChoiceContext.KeywordGrantChoice ctx) {
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null || gameQueryService.cantHaveOrGainKeyword(gameData, target, keyword)) {
            return;
        }
        Duration duration = ctx.duration();
        if (Duration.PERMANENT.equals(duration)) {
            gameData.perpetualCardKeywords.merge(target.getOriginalCard().getId(), Set.of(keyword),
                    (existing, added) -> {
                        Set<Keyword> merged = new HashSet<>(existing);
                        merged.addAll(added);
                        return Set.copyOf(merged);
                    });
        }
        gameData.addFloatingEffect(new FloatingContinuousEffect(
                UUID.randomUUID(), ctx.sourceCardName(), sourcePermanentIdFor(ctx), player.getId(),
                new GrantKeywordEffect(Set.of(keyword), Subjects.target(), null, duration, null),
                target.getId(), null, null, duration, 0));

        String keywordName = keyword.name().charAt(0) + keyword.name().substring(1).toLowerCase().replace('_', ' ');
        gameLogService.append(gameData, GameLog.cardThen(target.getCard(), " gains " + keywordName + " "
                + durationLabel(duration) + "."));
        log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(), keywordName,
                target.getCard().getName());
    }

    private static UUID sourcePermanentIdFor(ChoiceContext.KeywordGrantChoice context) {
        return Duration.WHILE_SOURCE_ON_BATTLEFIELD.equals(context.duration())
                || Duration.WHILE_SOURCE_REMAINS.equals(context.duration())
                ? context.sourcePermanentId() : null;
    }

    private static String durationLabel(Duration duration) {
        if (Duration.UNTIL_END_OF_COMBAT.equals(duration)) {
            return "until end of combat";
        } else if (Duration.UNTIL_YOUR_NEXT_TURN.equals(duration)) {
            return "until your next turn";
        } else if (Duration.UNTIL_CONTROLLERS_NEXT_UPKEEP.equals(duration)) {
            return "until your next upkeep";
        } else if (Duration.WHILE_SOURCE_ON_BATTLEFIELD.equals(duration)
                || Duration.WHILE_SOURCE_REMAINS.equals(duration)) {
            return "for as long as its source remains on the battlefield";
        } else if (Duration.PERMANENT.equals(duration)) {
            return "indefinitely";
        }
        return "until end of turn";
    }

    private void grantLandwalk(GameData gameData, Player player, String key, ChoiceContext.LandwalkGrantChoice ctx) {
        Keyword chosenLandwalk = landwalk(key);
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null) {
            return;
        }
        String landwalkName;
        if (chosenLandwalk != null) {
            gameData.addEffectOnPermanent(null, null, player.getId(),
                    new GrantKeywordEffect(chosenLandwalk, Subjects.target()), target.getId(),
                    Duration.UNTIL_END_OF_TURN);
            landwalkName = chosenLandwalk.name().toLowerCase();
        } else {
            CardSubtype subtype = CardSubtype.valueOf(key);
            Keyword keyword = Keyword.LANDWALK_MAP.entrySet().stream()
                    .filter(entry -> entry.getValue() == subtype)
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(null);
            if (keyword != null) {
                gameData.addEffectOnPermanent(null, null, player.getId(),
                        new GrantKeywordEffect(keyword, Subjects.target()), target.getId(),
                        Duration.UNTIL_END_OF_TURN);
            } else {
                gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(null, null, player.getId(),
                        new CantBeBlockedIfDefenderControlsMatchingPermanentEffect(
                                new PermanentHasSubtypePredicate(subtype), true),
                        target.getId(), Duration.UNTIL_END_OF_TURN));
            }
            landwalkName = subtype.getDisplayName().toLowerCase() + "walk";
        }
        gameLogService.append(gameData, GameLog.cardThen(target.getCard(),
                " gains " + landwalkName + " until end of turn."));
        log.info("Game {} - {} chooses {} for {}", gameData.id, player.getUsername(),
                landwalkName, target.getCard().getName());
    }

    /**
     * Gives the target creature snow landwalk of the chosen type until end of turn (Barbarian Guides): it can't be
     * blocked while the defending player controls a land that is both snow and of that type (CR 702.14c).
     */
    private void grantSnowLandwalk(GameData gameData, Player player, CardSubtype subtype,
                                   ChoiceContext.SnowLandwalkGrantChoice ctx) {
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
        if (target == null) {
            return;
        }
        synchronized (gameData.floatingEffects) {
            gameData.expireFloatingEffects(floating -> target.getId().equals(floating.affectedPermanentId())
                    && floating.effect() instanceof LandwalkIgnoredForBlockingEffect landwalkEffect
                    && landwalkEffect.ignoresAllLandwalk());
        }
        gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(null, null, player.getId(),
                new CantBeBlockedIfDefenderControlsMatchingPermanentEffect(new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(subtype),
                        new PermanentHasSupertypePredicate(CardSupertype.SNOW))), true),
                target.getId(), Duration.UNTIL_END_OF_TURN));

        gameLogService.append(gameData, GameLog.cardThen(target.getCard(),
                " gains snow " + subtype.getDisplayName().toLowerCase() + "walk until end of turn."));
        log.info("Game {} - {} gains snow {}walk until end of turn",
                gameData.id, target.getCard().getName(), subtype);
    }

    private void addBasicLandType(GameData gameData, Player player, CardSubtype subtype,
                                  ChoiceContext.AddBasicLandTypeChoice ctx) {
        for (UUID landId : ctx.landIds()) {
            Permanent targetLand = gameQueryService.findPermanentById(gameData, landId);
            if (targetLand == null) {
                continue;
            }
            GrantBasicLandTypeToTargetEffectHandler.applyBasicLandType(gameData, targetLand, subtype,
                    ctx.duration(), ctx.replacing(), "Basic land type choice", null, player.getId());

            String durationText = Duration.UNTIL_END_OF_TURN.equals(ctx.duration()) ? " until end of turn"
                    : Duration.UNTIL_CONTROLLERS_NEXT_UNTAP_STEP.equals(ctx.duration())
                    ? " until its controller's next untap step" : "";
            String typeSuffix = ctx.replacing() ? "" : " in addition to its other types";
            gameLogService.append(gameData, GameLog.cardThen(targetLand.getCard(),
                    " becomes a " + subtype.getDisplayName() + typeSuffix + durationText + "."));
            log.info("Game {} - {} becomes a {} (replacing={})", gameData.id, targetLand.getCard().getName(),
                    subtype, ctx.replacing());
        }
    }

    private void returnPermanentType(GameData gameData, CardType chosenType, ChoiceContext.PermanentTypeChoice ctx) {
        UUID controllerId = ctx.controllerId();
        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        if (graveyard == null || graveyard.isEmpty()) {
            return;
        }

        List<Card> toReturn = new ArrayList<>();
        for (Card card : graveyard) {
            if (card.hasType(chosenType)) {
                toReturn.add(card);
            }
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        if (!toReturn.isEmpty()) {
            graveyardService.beginGraveyardLeaveBatch(gameData);
            try {
                for (Card card : toReturn) {
                    graveyard.remove(card);
                    graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, card);
                    graveyardService.addCardToHandFromGraveyard(gameData, controllerId, controllerId, card);
                }
            } finally {
                graveyardService.endGraveyardLeaveBatch(gameData);
            }

            gameLogService.append(gameData, GameLog.builder()
                    .text(playerName + " chooses " + chosenType.getDisplayName() + " and returns ")
                    .cards(toReturn)
                    .text(" to hand.")
                    .build());
            log.info("Game {} - {} chooses {} and returns {} card(s) from graveyard to hand",
                    gameData.id, playerName, chosenType.getDisplayName(), toReturn.size());
        } else {
            gameLogService.append(gameData, GameLog.text(playerName + " chooses " + chosenType.getDisplayName()
                    + " but has no " + chosenType.getDisplayName().toLowerCase() + " cards in graveyard."));
        }
    }
}
