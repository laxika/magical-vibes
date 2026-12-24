package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Adds the mana of a chosen color ({@link ChoiceContext.ManaColorChoice}): all of it at once, or one color choice
 * after another for "any combination of colors" and "different colors".
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ManaColorChoiceContinuation implements ListChoiceContinuation<ChoiceContext.ManaColorChoice> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ManaAbilityManaSupport manaAbilityManaSupport;
    private final ManaChoiceSupport manaChoiceSupport;

    @Override
    public Set<Class<? extends ChoiceContext.ManaColorChoice>> contextTypes() {
        return Set.of(ChoiceContext.ManaColorChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.ManaColorChoice choice, ListAnswer answer) {
        ManaColor.valueOf(answer.key());
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ManaColorChoice choice, ListAnswer answer) {
        return manaChoiceSupport.addingManaOfActivation(gameData, () -> {
            addChosenMana(gameData, player, choice, ManaColor.valueOf(answer.key()));
            if (!choice.oneAtATime() || choice.amount() <= 1) {
                return Epilogue.MAY_THEN_AUTO_PASS;
            }
            askForNextColor(gameData, choice, answer);
            return Epilogue.PUBLISH_STATE;
        });
    }

    /** The colors chosen differ, whatever a color-changing replacement then makes of the mana. */
    private void askForNextColor(GameData gameData, ChoiceContext.ManaColorChoice choice, ListAnswer answer) {
        List<String> colors = answer.choice().keys().stream()
                .filter(color -> !choice.differentColors() || !color.equals(answer.key()))
                .toList();
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(choice.playerId(), null, null,
                choice.toBuilder().amount(choice.amount() - 1).build(), ChoiceOption.plain(colors),
                answer.choice().prompt()));
    }

    /**
     * Adds the mana one pick of {@code chosenColor} for {@code choice} is worth to its recipient's pool, with the
     * restriction, riders, expiry and provenance {@code choice} names. The caller finishes the mana ability it belongs
     * to ({@link ManaChoiceSupport#addingManaOfActivation}).
     */
    public void addChosenMana(GameData gameData, Player player, ChoiceContext.ManaColorChoice choice,
                              ManaColor chosenColor) {
        ManaColor manaColor = choice.replacementsApplied() ? chosenColor
                : ManaProductionSupport.effectiveColor(gameData, choice.abilityControllerId(), chosenColor);
        int amount = choice.manaOfOnePick();
        choice.addTo(gameData.playerManaPools.get(choice.recipientPlayerId()), manaColor, amount,
                provenance(gameData, choice));

        String restriction = choice.restriction() == null ? "" : " (" + choice.restriction().description() + ")";
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " adds "
                + (amount == 1 ? "one" : amount) + " " + chosenColor.name().toLowerCase() + " mana" + restriction + "."));
        log.info("Game {} - {} adds {} {} mana{}", gameData.id, player.getUsername(), amount, chosenColor, restriction);

        recolorSource(gameData, choice, chosenColor);
    }

    private void recolorSource(GameData gameData, ChoiceContext.ManaColorChoice choice, ManaColor chosenColor) {
        Permanent source = choice.sourcePermanentId() == null || chosenColor == ManaColor.COLORLESS ? null
                : gameQueryService.findPermanentById(gameData, choice.sourcePermanentId());
        if (source == null || !ManaChoiceSupport.sourceBecomesProducedColor(source)) {
            return;
        }
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                FaceDownVisibility.ref(gameData, source).renderPublic(), null, choice.playerId(),
                new BecomeColorsEffect(Set.of(CardColor.valueOf(chosenColor.name()))), source.getId(), null, null,
                Duration.UNTIL_END_OF_TURN, 0));
    }

    /**
     * What the source of the mana of {@code choice} is (CR 106.3): what {@code ManaAbilityManaSupport.provenanceOf}
     * says of the permanent {@code choice} names, or what {@code choice} noted of its source as it was built when it
     * names none or that permanent has left the battlefield. Mana of an artifact, or of a source that tracks it, also
     * records which permanent a spell-cast trigger watches.
     */
    private ManaProvenance provenance(GameData gameData, ChoiceContext.ManaColorChoice choice) {
        UUID sourceId = choice.sourcePermanentId();
        if (sourceId == null) {
            return choice.provenance();
        }
        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        ManaProvenance provenance = source != null
                ? manaAbilityManaSupport.provenanceOf(gameData, source) : choice.provenance();
        return choice.tracksSourceForSpellCastTriggers()
                || source != null && gameQueryService.isArtifact(gameData, source)
                ? provenance.withSpellCastTriggerSource(sourceId) : provenance;
    }
}
