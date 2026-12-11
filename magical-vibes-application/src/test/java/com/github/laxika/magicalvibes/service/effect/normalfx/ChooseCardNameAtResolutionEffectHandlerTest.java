package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, Forest.class})
class ChooseCardNameAtResolutionEffectHandlerTest extends BaseCardTest {

    private static final ChooseCardNameAtResolutionEffect BY_THAT_PLAYER =
            new ChooseCardNameAtResolutionEffect().by(Subjects.triggeringPlayer());

    @Test
    @DisplayName("In a run for each player, each player names a card in turn order from the active player")
    void eachPlayerNamesInTurnOrder() {
        resolve(null, RepeatEffect.forEachPlayer(Subjects.eachPlayer(), BY_THAT_PLAYER));

        assertThat(nameChooser()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, "Grizzly Bears");
        assertThat(nameChooser()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("After a run for each player, the name step holds each player's name with its chooser")
    void namesAreKeptByPlayerAfterTheLoop() {
        resolve(null, RepeatEffect.forEachPlayer(Subjects.eachPlayer(), BY_THAT_PLAYER),
                ChooseOptionEffect.each(Subjects.you(), "One", "Two"));

        harness.handleListChoice(player1, "Grizzly Bears");
        harness.handleListChoice(player2, "Forest");

        assertThat(gd.pendingEffectResolutionEntry.getResolutionResults().outcome(StepKind.NAME).choices())
                .containsExactly(StepOutcome.Choice.ofOption(player1.getId(), "Grizzly Bears"),
                        StepOutcome.Choice.ofOption(player2.getId(), "Forest"));
    }

    @Test
    @DisplayName("A name the controller chooses becomes the source permanent's chosen name")
    void controllersNameIsKeptBySource() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        resolve(source.getId(), new ChooseCardNameAtResolutionEffect());
        harness.handleListChoice(player1, "Forest");

        assertThat(source.getChosenName()).isEqualTo("Forest");
    }

    @Test
    @DisplayName("A name another chooser chooses never becomes the source permanent's chosen name")
    void anotherChoosersNameIsNotKeptBySource() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        resolve(source.getId(), RepeatEffect.forEachPlayer(Subjects.eachOpponent(), BY_THAT_PLAYER));
        assertThat(nameChooser()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Forest");

        assertThat(source.getChosenName()).isNull();
    }

    private UUID nameChooser() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId();
    }

    private void resolve(UUID sourcePermanentId, CardEffect... effects) {
        Card card = new Card();
        card.setName("Source");
        card.setType(CardType.SORCERY);
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, card, player1.getId(), "Source",
                List.of(effects), null, sourcePermanentId));
        harness.forceActivePlayer(player1);
        harness.passBothPriorities();
    }
}
