package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GarruksCompanion;
import com.github.laxika.magicalvibes.cards.g.GarruksPackleader;
import com.github.laxika.magicalvibes.cards.g.GnarlbarkElm;
import com.github.laxika.magicalvibes.cards.f.FlitterwingNuisance;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AberrantReturn.class, GrizzlyBears.class, Forest.class,
        GarruksCompanion.class, GarruksPackleader.class, GnarlbarkElm.class, FlitterwingNuisance.class})
class AberrantReturnTest extends BaseCardTest {

    @Test
    @DisplayName("Returns creature cards from both graveyards under your control, each with a -1/-1 counter")
    void returnsUpToThreeCreatureCardsFromAnyGraveyardUnderYourControlWithCounters() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.minCount()).isEqualTo(1);
        assertThat(choice.validCardIds()).containsExactly(ownCreature.getId(), opponentCreature.getId());

        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(ownCreature.getId(), opponentCreature.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .doesNotContain(ownCreature.getId(), opponentCreature.getId());
        assertThat(findReturned(ownCreature).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(findReturned(opponentCreature).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't be cast when no graveyard has a creature card")
    void rejectsCastingWhenNoCreatureCardsAreAvailable() {
        Card land = new Forest();
        harness.setGraveyard(player1, List.of(land));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target only one of several creature cards")
    void canChooseOnlyOneOfSeveralAvailableCreatures() {
        Card chosen = new GrizzlyBears();
        Card unchosen = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(chosen, unchosen));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));
        harness.passBothPriorities();

        assertThat(findReturned(chosen).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(unchosen).doesNotContain(chosen);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Returns three targeted creature cards and leaves an untargeted fourth in its graveyard")
    void returnsThreeCreaturesAndLeavesTheFourthInItsGraveyard() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        Card fourth = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setGraveyard(player2, List.of(third, fourth));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId(), third.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
        for (Card returned : List.of(first, second, third)) {
            assertThat(findReturned(returned).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        }
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(first, second);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(fourth);
    }

    @Test
    @DisplayName("Can't choose zero, four, duplicate or noncreature targets")
    void rejectsZeroFourDuplicateAndNoncreatureTargets() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        Card fourth = new GrizzlyBears();
        Card land = new Forest();
        harness.setGraveyard(player1, List.of(first, second, third, fourth, land));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), first.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(findReturned(first).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Still returns the legal target when another target has left its graveyard")
    void stillReturnsTheLegalTargetWhenAnotherTargetLeavesTheGraveyard() {
        Card remaining = new GrizzlyBears();
        Card removed = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(remaining));
        harness.setGraveyard(player2, List.of(removed));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(remaining.getId(), removed.getId()));
        harness.setGraveyard(player2, List.of());
        harness.setExile(player2, List.of(removed));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(findReturned(remaining).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(removed);
    }

    @Test
    @DisplayName("Returns nothing when every target has left the graveyard")
    void doesNotReturnAnythingWhenAllTargetsLeaveTheGraveyard() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(creature));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(creature);
        harness.assertInGraveyard(player1, "Aberrant Return");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AberrantReturn.class, GarruksPackleader.class, GarruksCompanion.class})
    @DisplayName("Enters triggers see the returned creature with its -1/-1 counter already on it")
    void entryTriggersSeeTheCreatureWithItsMinusOneCounterAlreadyPresent() {
        harness.addToBattlefield(player1, new GarruksPackleader());
        Card creature = new GarruksCompanion();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(findReturned(creature).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({AberrantReturn.class, GarruksPackleader.class})
    @DisplayName("Creatures returned together see each other enter")
    void creaturesReturnedTogetherSeeEachOthersEntryForTriggeredAbilities() {
        Card first = new GarruksPackleader();
        Card second = new GarruksPackleader();
        harness.setGraveyard(player1, List.of(first));
        harness.setGraveyard(player2, List.of(second));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(findReturned(first).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(findReturned(second).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @CardUsed({AberrantReturn.class, GnarlbarkElm.class})
    @DisplayName("The -1/-1 counter is added to the counters the creature enters with on its own")
    void counterIsAdditionalToTheCreaturesOwnEntryCounters() {
        Card elm = new GnarlbarkElm();
        harness.setGraveyard(player1, List.of(elm));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(elm.getId()));
        harness.passBothPriorities();

        assertThat(findReturned(elm).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(3);
    }

    @Test
    @CardUsed({AberrantReturn.class, FlitterwingNuisance.class, GrizzlyBears.class})
    @DisplayName("An opponent's creature that enters with 0 toughness goes back to that opponent's graveyard")
    void creatureWithNoToughnessLeftDiesToItsOwnersGraveyard() {
        Card nuisance = new FlitterwingNuisance();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(nuisance, bears));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(nuisance.getId(), bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Flitterwing Nuisance");
        harness.assertInGraveyard(player2, "Flitterwing Nuisance");
        harness.assertNotInGraveyard(player1, "Flitterwing Nuisance");
        assertThat(findReturned(bears).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AberrantReturn.class, GrizzlyBears.class})
    @DisplayName("Doesn't return a targeted card that left the graveyard and came back before resolution")
    void doesNotReturnATargetThatLeftTheGraveyardAndCameBack() {
        Card stayed = new GrizzlyBears();
        Card cameBack = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(stayed, cameBack));
        harness.setHand(player1, List.of(new AberrantReturn()));
        addMana();

        harness.castSorcery(player1, 0, List.of());
        harness.handleMultipleCardsChosen(player1, List.of(stayed.getId(), cameBack.getId()));
        gd.markGraveyardExit(cameBack.getId());
        gd.markGraveyardEntry(cameBack);
        harness.passBothPriorities();

        assertThat(findReturned(stayed).getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(cameBack);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }

    private Permanent findReturned(Card card) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(card.getId()))
                .findFirst()
                .orElseThrow();
    }
}
