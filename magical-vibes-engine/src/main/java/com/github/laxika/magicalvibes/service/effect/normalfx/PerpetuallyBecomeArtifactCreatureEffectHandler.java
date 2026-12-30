package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBecomeArtifactCreatureEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class PerpetuallyBecomeArtifactCreatureEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallyBecomeArtifactCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var change = (PerpetuallyBecomeArtifactCreatureEffect) effect;
        for (Permanent target : subjectResolutionService.permanents(gameData, entry, effect, change.subject())) {
            perpetuallyBecomeArtifactCreature(gameData, target, change);
        }
    }

    private void perpetuallyBecomeArtifactCreature(GameData gameData, Permanent target,
                                                   PerpetuallyBecomeArtifactCreatureEffect change) {
        target.changePerpetually(card -> writeArtifactCreature(card, change));

        gameLogService.append(gameData, GameLog.builder()
                .card(target.getCard())
                .text(" perpetually becomes an artifact creature with base power and toughness "
                        + change.power() + "/" + change.toughness() + " and gains haste.")
                .build());
    }

    private static void writeArtifactCreature(Card modifiedCard, PerpetuallyBecomeArtifactCreatureEffect change) {
        // CR 205.1b: "becomes an artifact creature" retains all of the object's prior card types.
        Set<CardType> retainedTypes = EnumSet.of(CardType.ARTIFACT);
        retainedTypes.add(modifiedCard.getType());
        retainedTypes.addAll(modifiedCard.getAdditionalTypes());
        retainedTypes.remove(CardType.CREATURE);
        modifiedCard.setType(CardType.CREATURE);
        modifiedCard.setAdditionalTypes(retainedTypes);
        modifiedCard.setPower(change.power());
        modifiedCard.setToughness(change.toughness());

        EnumSet<Keyword> keywords = modifiedCard.getKeywords().isEmpty()
                ? EnumSet.noneOf(Keyword.class)
                : EnumSet.copyOf(modifiedCard.getKeywords());
        keywords.add(Keyword.HASTE);
        modifiedCard.setKeywords(keywords);
    }
}
