package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmingGala.class, Clone.class, FutureSight.class, GrizzlyBears.class, Opalescence.class,
        Unsummon.class, Zombify.class})
class ArmingGalaTest extends BaseCardTest {

    @Test
    @DisplayName("At your end step, perpetually boosts your creatures and creature cards in every specified zone")
    void boostsCreaturesAndCreatureCardsInAllSpecifiedZones() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new ArmingGala());
        harness.addToBattlefield(player1, new FutureSight());

        Card handCreature = new GrizzlyBears();
        Card libraryCreature = new GrizzlyBears();
        Card graveyardCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));
        harness.setLibrary(player1, List.of(libraryCreature));
        harness.setGraveyard(player1, List.of(graveyardCreature));

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opposingCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposingCreature)).isEqualTo(2);

        prepareMainPhase();
        addBearMana();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, findPermanentForCard(handCreature))).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, findPermanentForCard(handCreature))).isEqualTo(3);

        prepareMainPhase();
        addBearMana();
        harness.castAndResolveFromLibraryTop(player1);
        assertThat(gqs.getEffectivePower(gd, findPermanentForCard(libraryCreature))).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, findPermanentForCard(libraryCreature))).isEqualTo(3);

        prepareMainPhase();
        harness.setHand(player1, List.of(new Zombify()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player1, 0, graveyardCreature.getId());
        assertThat(gqs.getEffectivePower(gd, findPermanentForCard(graveyardCreature))).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, findPermanentForCard(graveyardCreature))).isEqualTo(3);
    }

    @Test
    @DisplayName("Doesn't trigger at an opponent's end step")
    void doesNotTriggerAtOpponentsEndStep() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new ArmingGala());

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertPowerAndToughness(creature, 2, 2);
    }

    @Test
    @DisplayName("Boosts from separate end steps add up, and a creature that enters after one resolved gets only the later one")
    void boostsAccumulate() {
        Permanent early = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new ArmingGala());
        advanceToEndStep(player1);
        harness.passBothPriorities();

        Permanent late = addCreatureReady(player1, new GrizzlyBears());
        assertPowerAndToughness(early, 3, 3);
        assertPowerAndToughness(late, 2, 2);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertPowerAndToughness(early, 4, 4);
        assertPowerAndToughness(late, 3, 3);
    }

    @Test
    @CardUsed(Unsummon.class)
    @DisplayName("A creature boosted on the battlefield keeps the boost after it is returned to hand and cast again")
    void battlefieldBoostFollowsCardThroughZones() {
        Card bears = new GrizzlyBears();
        Permanent creature = addCreatureReady(player1, bears);
        harness.addToBattlefield(player1, new ArmingGala());
        advanceToEndStep(player1);
        harness.passBothPriorities();

        returnToHand(creature);
        prepareMainPhase();
        harness.castFromHand(player1, bears, "{1}{G}");
        harness.passBothPriorities();

        assertPowerAndToughness(findPermanentForCard(bears), 3, 3);
    }

    @Test
    @CardUsed({Clone.class, Unsummon.class})
    @DisplayName("A Clone boosted while it is a copy keeps the boost after it is returned to hand and cast again")
    void boostOnCopyStaysWithPhysicalCard() {
        addCreatureReady(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new ArmingGala());
        Card cloneCard = new Clone();
        prepareMainPhase();
        harness.castFromHand(player1, cloneCard, "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Grizzly Bears"));
        Permanent copy = findPermanent(player1, "Grizzly Bears");
        advanceToEndStep(player1);
        harness.passBothPriorities();
        assertPowerAndToughness(copy, 3, 3);

        returnToHand(copy);
        prepareMainPhase();
        harness.castFromHand(player1, cloneCard, "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        // A 0/0 Clone that perpetually got +1/+1 survives without copying anything.
        harness.assertOnBattlefield(player1, "Clone");
        assertPowerAndToughness(findPermanentForCard(cloneCard), 1, 1);
    }

    @Test
    @CardUsed(Opalescence.class)
    @DisplayName("Boosts a noncreature permanent that another effect has made a creature")
    void boostsAnimatedNoncreaturePermanent() {
        harness.addToBattlefield(player1, new ArmingGala());
        Permanent futureSight = harness.addToBattlefieldAndReturn(player1, new FutureSight());
        harness.addToBattlefield(player1, new Opalescence());
        assertPowerAndToughness(futureSight, 5, 5);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertPowerAndToughness(futureSight, 6, 6);
    }

    @Test
    @CardUsed(Opalescence.class)
    @DisplayName("Arming Gala boosts itself while it is a creature")
    void boostsItselfWhileCreature() {
        Permanent gala = harness.addToBattlefieldAndReturn(player1, new ArmingGala());
        harness.addToBattlefield(player1, new Opalescence());
        assertPowerAndToughness(gala, 5, 5);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertPowerAndToughness(gala, 6, 6);
    }

    private void assertPowerAndToughness(Permanent permanent, int power, int toughness) {
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(power);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(toughness);
    }

    private void returnToHand(Permanent permanent) {
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, permanent.getId());
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void addBearMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private Permanent findPermanentForCard(Card card) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(card.getId()))
                .findFirst()
                .orElseThrow();
    }
}
