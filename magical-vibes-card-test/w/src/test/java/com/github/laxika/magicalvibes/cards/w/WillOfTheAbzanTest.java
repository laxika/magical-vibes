package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.e.EdgarMarkov;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WillOfTheAbzan.class, EdgarMarkov.class, GrizzlyBears.class, HillGiant.class})
@DisplayName("Will of the Abzan")
class WillOfTheAbzanTest extends BaseCardTest {

    @Test
    @DisplayName("The target opponent sacrifices only a creature with the greatest power and loses 3 life")
    void sacrificesOnlyTheGreatestPowerCreatureAndLosesLife() {
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new HillGiant());

        castSingleMode(0, player2.getId());

        harness.assertLife(player2, 17);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("The target opponent chooses among tied greatest-power creatures, then loses life")
    void targetPlayerChoosesAmongTiedGreatestPowerCreaturesBeforeLifeLoss() {
        Permanent first = addCreatureReady(player2, new HillGiant());
        Permanent second = addCreatureReady(player2, new HillGiant());

        castSingleMode(0, player2.getId());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.assertLife(player2, 20);
        harness.handleMultiplePermanentsChosen(player2, List.of(first.getId()));

        harness.assertLife(player2, 17);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(second).doesNotContain(first);
    }

    @Test
    @DisplayName("The second mode returns target creature card from your graveyard to the battlefield")
    void returnsTargetCreatureFromOwnGraveyardToBattlefield() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));

        castSingleMode(1, creature.getId());

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Controlling a commander as you cast it lets you choose both modes")
    void commanderAllowsBothModes() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        addCreatureReady(player2, new HillGiant());
        Card commander = new EdgarMarkov();
        gd.playerCommanders.put(player1.getId(), List.of(commander));
        addCreatureReady(player1, commander);

        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();
        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), creature.getId()), null);
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Both modes cannot be chosen without controlling a commander")
    void cannotChooseBothModesWithoutCommander() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), creature.getId()), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A target opponent without creatures still loses 3 life")
    void opponentWithoutCreaturesStillLosesLife() {
        castSingleMode(0, player2.getId());

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("The first mode can be chosen with no target opponents")
    void firstModeCanChooseNoOpponents() {
        addCreatureReady(player2, new HillGiant());
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0}, List.of(), null);
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player2, "Hill Giant");
        harness.assertInGraveyard(player1, "Will of the Abzan");
    }

    @Test
    @DisplayName("The first mode cannot target its controller")
    void cannotTargetControllerWithFirstMode() {
        assertThatThrownBy(() -> castSingleMode(0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The second mode cannot return a creature card from an opponent's graveyard")
    void cannotReturnCreatureFromOpponentsGraveyard() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(creature));

        assertThatThrownBy(() -> castSingleMode(1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The second mode cannot return a noncreature card")
    void cannotReturnNoncreatureFromOwnGraveyard() {
        Card sorcery = new WillOfTheAbzan();
        harness.setGraveyard(player1, List.of(sorcery));

        assertThatThrownBy(() -> castSingleMode(1, sorcery.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A commander in the command zone does not allow both modes")
    void commanderInCommandZoneDoesNotAllowBothModes() {
        Card commander = new EdgarMarkov();
        gd.playerCommanders.put(player1.getId(), List.of(commander));
        gd.playerCommandZones.get(player1.getId()).add(commander);
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), creature.getId()), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A legendary creature that is not a commander does not allow both modes")
    void legendaryCreatureThatIsNotACommanderDoesNotAllowBothModes() {
        addCreatureReady(player1, new EdgarMarkov());
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();

        assertThatThrownBy(() -> harness.castModalSorceryWithModes(
                player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), creature.getId()), null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Controlling an opponent's commander allows both modes, even with no opponent targets")
    void controllingOpponentsCommanderAllowsBothModesWithNoOpponentTargets() {
        Card commander = new EdgarMarkov();
        gd.playerCommanders.put(player2.getId(), List.of(commander));
        addCreatureReady(player1, commander);
        addCreatureReady(player2, new HillGiant());
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0, 1},
                List.of(creature.getId()), null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Hill Giant");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Both modes still resolve when the commander leaves after casting and the graveyard target becomes illegal")
    void bothModesContinueWhenCommanderLeavesAfterCastingAndGraveyardTargetBecomesIllegal() {
        Card commander = new EdgarMarkov();
        gd.playerCommanders.put(player1.getId(), List.of(commander));
        Permanent permanent = addCreatureReady(player1, commander);
        addCreatureReady(player2, new HillGiant());
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();
        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), creature.getId()), null);

        gd.playerBattlefields.get(player1.getId()).remove(permanent);
        gd.playerCommandZones.get(player1.getId()).add(commander);
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(creature));
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The return mode resolves after the opponent chooses among tied creatures to sacrifice")
    void reanimationContinuesAfterOpponentChoosesTiedSacrifice() {
        Card commander = new EdgarMarkov();
        gd.playerCommanders.put(player1.getId(), List.of(commander));
        addCreatureReady(player1, commander);
        Permanent first = addCreatureReady(player2, new HillGiant());
        Permanent second = addCreatureReady(player2, new HillGiant());
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0, 1},
                List.of(player2.getId(), creature.getId()), null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.handleMultiplePermanentsChosen(player2, List.of(first.getId()));

        harness.assertLife(player2, 17);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(second).doesNotContain(first);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(creature);
        assertThat(findPermanent(player1, "Grizzly Bears").isTapped()).isFalse();
    }

    private void castSingleMode(int mode, java.util.UUID targetId) {
        harness.setHand(player1, List.of(new WillOfTheAbzan()));
        addMana();
        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{mode}, List.of(targetId), null);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
