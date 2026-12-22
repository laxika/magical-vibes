package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CarnageTyrant;
import com.github.laxika.magicalvibes.cards.i.InvasionOfMuraganda;
import com.github.laxika.magicalvibes.cards.k.Kitesail;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CardType;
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

@CardUsed({AssimilateEssence.class, CarnageTyrant.class, InvasionOfMuraganda.class, Kitesail.class,
        LlanowarElves.class})
class AssimilateEssenceTest extends BaseCardTest {

    @Test
    @DisplayName("Counters the creature spell when its controller cannot pay {4}")
    void countersWhenControllerCannotPay() {
        LlanowarElves elves = castTargetSpell(1);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, elves.getId());

        harness.assertInGraveyard(player1, "Llanowar Elves");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> "Incubator".equals(permanent.getCard().getName()));
    }

    @Test
    @DisplayName("When its controller pays {4}, it creates an Incubator with two +1/+1 counters")
    void payingCreatesIncubatorForAssimilateEssenceController() {
        LlanowarElves elves = castTargetSpell(5);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, elves.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        Permanent incubator = findPermanent(player2, "Incubator");
        assertThat(incubator.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertNotInGraveyard(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Counters the spell and does not incubate when its controller declines to pay")
    void decliningDoesNotIncubate() {
        LlanowarElves elves = castTargetSpell(5);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, elves.getId());

        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Llanowar Elves");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> "Incubator".equals(permanent.getCard().getName()));
    }

    @Test
    @DisplayName("Counters a battle spell when its controller cannot pay {4}, without incubating")
    void countersBattleSpellWithoutIncubating() {
        InvasionOfMuraganda battle = new InvasionOfMuraganda();
        harness.setHand(player1, List.of(battle));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, battle.getId());

        harness.assertInGraveyard(player1, "Invasion of Muraganda");
        assertThat(countPermanents(player2, "Incubator")).isZero();
    }

    @Test
    @DisplayName("The Incubator token is a noncreature artifact with the Incubator subtype")
    void paidRiderCreatesIncubatorArtifactSubtype() {
        LlanowarElves elves = castTargetSpell(5);
        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        harness.handleMayAbilityChosen(player1, true);

        Permanent incubator = findPermanent(player2, "Incubator");
        assertThat(incubator.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(incubator.getCard().hasType(CardType.CREATURE)).isFalse();
        assertThat(incubator.getCard().getSubtypes())
                .extracting(Enum::name).contains("INCUBATOR");
    }

    @Test
    @DisplayName("Paying {2} transforms the Incubator into a Phyrexian artifact creature that keeps its counters")
    void incubatorTransformsAndKeepsItsCounters() {
        LlanowarElves elves = castTargetSpell(5);
        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        Permanent incubator = findPermanent(player2, "Incubator");
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(incubator), null, null);
        harness.passBothPriorities();

        assertThat(incubator.isTransformed()).isTrue();
        assertThat(incubator.getCard().hasType(CardType.CREATURE)).isTrue();
        assertThat(incubator.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(incubator.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(incubator.getCard().getSubtypes())
                .extracting(Enum::name).contains("PHYREXIAN");
        assertThat(gqs.getEffectivePower(gd, incubator)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, incubator)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(incubator);
    }

    @Test
    @DisplayName("Paying {4} for a battle spell leaves it on the stack and its opponent incubates 2")
    void payingForBattleSpellIncubates() {
        InvasionOfMuraganda battle = new InvasionOfMuraganda();
        harness.castFromHand(player1, battle, "{4}{G}");
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, battle.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == battle);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(findPermanent(player2, "Incubator").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(countPermanents(player1, "Incubator")).isZero();
    }

    @Test
    @DisplayName("Cannot target a spell that is neither a creature nor a battle")
    void cannotTargetNoncreatureNonbattleSpell() {
        Kitesail kitesail = new Kitesail();
        harness.castFromHand(player1, kitesail, "{2}");
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, kitesail.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The controller of a creature spell that can't be countered may still pay {4}, which incubates 2")
    void payingForUncounterableSpellIncubates() {
        CarnageTyrant tyrant = new CarnageTyrant();
        harness.castFromHand(player1, tyrant, "{4}{G}{G}");
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, tyrant.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == tyrant);
        assertThat(countPermanents(player2, "Incubator")).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature spell that can't be countered stays on the stack when {4} isn't paid, and nobody incubates")
    void decliningForUncounterableSpellDoesNothing() {
        CarnageTyrant tyrant = new CarnageTyrant();
        harness.castFromHand(player1, tyrant, "{4}{G}{G}");
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new AssimilateEssence()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, tyrant.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == tyrant);
        harness.assertNotInGraveyard(player1, "Carnage Tyrant");
        assertThat(countPermanents(player2, "Incubator")).isZero();
    }

    private LlanowarElves castTargetSpell(int manaAvailable) {
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.addMana(player1, ManaColor.GREEN, manaAvailable);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        return elves;
    }
}
