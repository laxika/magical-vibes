package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.g.Ghostway;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.model.effect.CantBeChosenEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WeaponizedScrap.class, Ornithopter.class, SoulWarden.class, Unsummon.class,
        DarksteelIngot.class, Ghostway.class})
class WeaponizedScrapTest extends BaseCardTest {

    @Test
    void coversTheOnlyArtifactAndKeepsBothCardsTogether() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(artifact);
        assertThat(artifact.getCard()).isInstanceOf(WeaponizedScrap.class);
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.HASTE)).isTrue();
        assertThat(artifact.cardsLeavingBattlefield().stream()
                .map(card -> card.getClass().getSimpleName())
                .toList())
                .containsExactly("WeaponizedScrap", "Ornithopter");
    }

    @Test
    void offersAChoiceAmongMultipleArtifacts() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validPermanentIds()).containsExactly(first.getId(), second.getId());

        harness.handlePermanentChosen(player1, second.getId());

        assertThat(first.getCard()).isInstanceOf(Ornithopter.class);
        assertThat(second.getCard()).isInstanceOf(WeaponizedScrap.class);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void exilesItWhenNoArtifactCanBeCovered() {
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(WeaponizedScrap.class::isInstance);
    }

    @Test
    void preservesTappedStateCountersAndDamageButIgnoresCoveredAbilities() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        artifact.tap();
        artifact.setMarkedDamage(1);
        artifact.getCounters().put(CounterType.PLUS_ONE_PLUS_ONE, 2);

        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        assertThat(artifact.isTapped()).isTrue();
        assertThat(artifact.getMarkedDamage()).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(8);
        assertThat(gqs.hasKeyword(gd, artifact, Keyword.FLYING)).isFalse();
    }

    @Test
    void cannotCoverAnOpponentsArtifact() {
        Permanent opposingArtifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());

        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opposingArtifact);
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(WeaponizedScrap.class::isInstance);
    }

    @Test
    void repeatedUpgradesAllReturnToHandTogether() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, artifact.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerHands.get(player1.getId()).stream().filter(WeaponizedScrap.class::isInstance))
                .hasSize(2);
        harness.assertInHand(player1, "Ornithopter");
    }

    @Test
    void upgradeDoesNotTriggerCreatureEntryAbilities() {
        harness.addToBattlefield(player1, new SoulWarden());
        harness.addToBattlefield(player1, new Ornithopter());
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void impossibleUpgradeIsNotAnExileFromTheBattlefield() {
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(WeaponizedScrap.class::isInstance);
        assertThat(DepartureHistory.countCreaturesExiledUnder(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    void ownerChoosesComponentOrderWhenPutOnTopOfLibrary() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentTo(gd, artifact, Destination.libraryTop()));

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    void ownerChoosesComponentOrderWhenPutOnBottomOfLibrary() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentTo(gd, artifact, Destination.libraryBottom()));

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @org.junit.jupiter.api.DisplayName("Upgrade can't cover an artifact that can't be chosen")
    void cantCoverArtifactThatCantBeChosen() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        TestCards.mutableCard(artifact).addStaticEffect(new CantBeChosenEffect());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();

        assertThat(artifact.getCard()).isNotInstanceOf(WeaponizedScrap.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(WeaponizedScrap.class::isInstance);
    }

    @Test
    @org.junit.jupiter.api.DisplayName("Returning together with the artifact it covered, it covers one that stayed on the battlefield and no card is lost")
    void coversAnArtifactThatStayedWhenReturningTogetherWithTheCoveredOne() {
        Permanent stayed = harness.addToBattlefieldAndReturn(player1, new DarksteelIngot());
        coverOrnithopterThenCastGhostway();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(stayed.getCard()).isInstanceOf(WeaponizedScrap.class);
        assertThat(stayed.cardsLeavingBattlefield()).hasSize(2)
                .anyMatch(WeaponizedScrap.class::isInstance)
                .anyMatch(DarksteelIngot.class::isInstance);
        assertThat(findPermanents(player1, "Ornithopter")).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @org.junit.jupiter.api.DisplayName("It is exiled when the only other artifact enters at the same time as it")
    void cannotCoverAnArtifactEnteringAtTheSameTime() {
        coverOrnithopterThenCastGhostway();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .matches(permanent -> permanent.getCard() instanceof Ornithopter);
        assertThat(gd.getPlayerExiledCards(player1.getId())).singleElement()
                .isInstanceOf(WeaponizedScrap.class);

        // Once that entry is over, the artifact that came with it can be covered.
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        Permanent ornithopter = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();
        assertThat(ornithopter.getCard()).isInstanceOf(WeaponizedScrap.class);
    }

    /** Covers an Ornithopter with a Weaponized Scrap and exiles both cards until the next end step. */
    private void coverOrnithopterThenCastGhostway() {
        Permanent covered = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.castFromHand(player1, new WeaponizedScrap(), "{4}");
        harness.passBothPriorities();
        if (gd.interaction.isAwaitingInput()) {
            harness.handlePermanentChosen(player1, covered.getId());
        }
        harness.castFromHand(player1, new Ghostway(), "{2}{W}");
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);
    }
}
