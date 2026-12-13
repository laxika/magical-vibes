package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.v.OmitVariables;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ParadoxShaperOmitVariables.class, OmitVariables.class, GrizzlyBears.class})
class ParadoxShaperOmitVariablesTest extends BaseCardTest {

    @Test
    @DisplayName("Becomes prepared at the beginning of its controller's upkeep")
    void becomesPreparedOnUpkeep() {
        Permanent shaper = addShaper();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(shaper.isPrepared()).isTrue();
        assertThat(gd.findExiledCard(shaper.getPreparedSpellCardId())).isNotNull();
    }

    @Test
    @DisplayName("Does not trigger when it is already prepared")
    void noTriggerWhenAlreadyPrepared() {
        Permanent shaper = addShaper();
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        UUID firstCopy = shaper.getPreparedSpellCardId();

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(shaper.getPreparedSpellCardId()).isEqualTo(firstCopy);
    }

    @Test
    @DisplayName("Does not become prepared on an opponent's upkeep")
    void notOnOpponentsUpkeep() {
        Permanent shaper = addShaper();

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(shaper.isPrepared()).isFalse();
    }

    @Test
    @DisplayName("Casting the prepared Omit Variables copy mills three and unprepares the creature")
    void preparedCopyMillsThree() {
        Permanent shaper = addShaper();
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        UUID copyId = shaper.getPreparedSpellCardId();
        harness.setLibrary(player1, cards(5));
        harness.setGraveyard(player1, List.of());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, copyId);
        harness.passBothPriorities();

        assertThat(shaper.isPrepared()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("{2}: puts target card from its controller's graveyard on the bottom of their library")
    void putsGraveyardCardOnBottom() {
        Permanent shaper = addShaper();
        Card target = new GrizzlyBears();
        Card existing = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.setLibrary(player1, List.of(existing));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(shaper);
        harness.activateAbilityWithGraveyardTargets(player1, index, 0, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(existing, target);
    }

    @Test
    @DisplayName("{2} ability can't target a card in an opponent's graveyard")
    void cannotTargetOpponentsGraveyard() {
        Permanent shaper = addShaper();
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(shaper);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, index, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addShaper() {
        Permanent shaper = harness.addToBattlefieldAndReturn(player1, new ParadoxShaperOmitVariables());
        shaper.setSummoningSick(false);
        return shaper;
    }

    private List<Card> cards(int n) {
        List<Card> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new GrizzlyBears());
        }
        return list;
    }
}
