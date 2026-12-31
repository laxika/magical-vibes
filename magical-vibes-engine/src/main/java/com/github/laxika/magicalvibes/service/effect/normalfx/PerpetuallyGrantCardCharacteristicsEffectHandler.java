package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PerpetualChanges;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantCardCharacteristicsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Records perpetual type, subtype, and activated-ability grants on a card identity; a grant to the cards a subject
 * names is logged as {@link PerpetualChangeLog} says.
 */
@Component
@RequiredArgsConstructor
public class PerpetuallyGrantCardCharacteristicsEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallyGrantCardCharacteristicsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PerpetuallyGrantCardCharacteristicsEffect perpetual =
                (PerpetuallyGrantCardCharacteristicsEffect) effect;
        if (perpetual.cards() != null) {
            var located = subjectResolutionService.locatedCards(gameData, entry, perpetual, perpetual.cards());
            located.forEach(card -> grant(gameData, card.card().getId(), perpetual));
            PerpetualChangeLog.log(gameLogService, subjectResolutionService, gameData, entry, perpetual,
                    perpetual.cards(), located, change(perpetual));
            return;
        }
        // "This creature perpetually becomes ...": the ability's own object, its physical card, while it is still that
        // object (CR 400.7); a Second Little Pig returned to hand in response is a new object.
        var self = subjectResolutionService.sourceObjectCard(gameData, entry, effect);
        if (self != null) {
            grant(gameData, self.card().getId(), perpetual);
        }
    }

    /** " perpetually becomes an artifact in addition to its other types.", " perpetually gains an ability.". */
    private static String change(PerpetuallyGrantCardCharacteristicsEffect perpetual) {
        List<String> words = new ArrayList<>();
        perpetual.supertypes().stream().map(supertype -> supertype.getDisplayName().toLowerCase(Locale.ROOT)).sorted()
                .forEach(words::add);
        perpetual.subtypes().stream().map(subtype -> subtype.getDisplayName()).sorted().forEach(words::add);
        perpetual.cardTypes().stream().map(type -> type.getDisplayName().toLowerCase(Locale.ROOT)).sorted()
                .forEach(words::add);
        if (words.isEmpty()) {
            return " perpetually gains an ability.";
        }
        String becomes = String.join(" ", words);
        String article = "aeiouAEIOU".indexOf(becomes.charAt(0)) >= 0 ? "an " : "a ";
        return " perpetually becomes " + article + becomes
                + (perpetual.replacesCreatureTypes() ? "" : " in addition to its other types")
                + (perpetual.activatedAbilities().isEmpty() ? "" : " and gains an ability") + ".";
    }

    /**
     * Records {@code perpetual}'s card types, supertypes, subtypes (replacing the creature types when it says so) and activated
     * abilities on the physical card {@code cardId}, in its {@link PerpetualChanges} the layered pass and the card queries read.
     */
    static void grant(GameData gameData, UUID cardId, PerpetuallyGrantCardCharacteristicsEffect perpetual) {
        gameData.changePerpetually(cardId, changes -> {
            PerpetualChanges typed = changes.gainCardTypes(perpetual.cardTypes()).gainSupertypes(perpetual.supertypes());
            return (perpetual.replacesCreatureTypes() ? typed.loseCreatureTypes() : typed)
                    .gainSubtypes(perpetual.subtypes());
        });
        perpetual.activatedAbilities().forEach(ability -> gameData.grantPerpetualAbilityOnce(cardId, ability));
    }
}
