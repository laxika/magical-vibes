package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.a.Acridian;
import com.github.laxika.magicalvibes.cards.a.AshmouthHound;
import com.github.laxika.magicalvibes.cards.e.EliteJavelineer;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.g.GhituJourneymage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JinGitaxiasCoreAugur;
import com.github.laxika.magicalvibes.cards.m.MarketGnome;
import com.github.laxika.magicalvibes.cards.m.MineshaftSpider;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.z.ZulaportCutthroat;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RoamingThrone.class, Acridian.class, JinGitaxiasCoreAugur.class, GhituJourneymage.class, ElvishVisionary.class, Abrade.class, MineshaftSpider.class, MarketGnome.class, RatchetFieldMedic.class, RipjawRaptor.class, Shock.class,
        FugitiveWizard.class, GrizzlyBears.class, ZulaportCutthroat.class, AshmouthHound.class,
        EliteJavelineer.class})
class RoamingThroneTest extends BaseCardTest {

    @Test
    @DisplayName("Choosing a creature type makes Roaming Throne that type")
    void choosingSubtypeMakesThroneChosenType() {
        harness.castFromHand(player1, new RoamingThrone(), "{4}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WIZARD");

        Permanent throne = findPermanent(player1, "Roaming Throne");
        assertThat(gqs.computeStaticBonus(gd, throne).grantedSubtypes()).contains(CardSubtype.WIZARD);
    }

    @Test
    @DisplayName("Roaming Throne doubles a triggered ability from another creature of the chosen type")
    void doublesChosenTypeCreatureTrigger() {
        addThrone(CardSubtype.WIZARD);

        harness.castFromHand(player1, new GhituJourneymage(), "{2}{R}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Roaming Throne does not double a triggered ability from a creature of another type")
    void doesNotDoubleDifferentTypeCreatureTrigger() {
        addThrone(CardSubtype.WIZARD);

        harness.castFromHand(player1, new ElvishVisionary(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void twoThronesAddTwoTriggersRatherThanMultiplyThem() {
        addThrone(CardSubtype.WIZARD);
        addThrone(CardSubtype.WIZARD);

        harness.castFromHand(player1, new GhituJourneymage(), "{2}{R}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player2, 14);
    }

    @Test
    void doesNotDoubleOpponentsMatchingCreatureTrigger() {
        addThrone(CardSubtype.WIZARD);
        harness.addToBattlefield(player2, new GhituJourneymage());

        harness.enterBattlefieldAndReturn(player2, new GhituJourneymage());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Each copy of a doubled \"you may\" ability is accepted or declined on its own")
    void doubledMayAbilitiesCanBeAcceptedAndDeclinedIndependently() {
        addThrone(CardSubtype.SPIDER);
        RoamingThrone first = new RoamingThrone();
        RoamingThrone second = new RoamingThrone();
        RoamingThrone third = new RoamingThrone();
        RoamingThrone fourth = new RoamingThrone();
        // Two cards are left after the first mill, so the second "you may mill two cards" is still offered
        // (CR 701.17b: a player can't choose to mill more cards than their library holds).
        harness.setLibrary(player1, List.of(first, second, third, fourth));

        harness.castFromHand(player1, new MineshaftSpider(), "{3}{G}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third, fourth);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A doubled \"you may mill two cards\" isn't offered again once the library holds fewer than two (CR 701.17b)")
    void doubledMillMayIsNotOfferedWithTooFewCardsLeft() {
        addThrone(CardSubtype.SPIDER);
        RoamingThrone first = new RoamingThrone();
        RoamingThrone second = new RoamingThrone();
        RoamingThrone third = new RoamingThrone();
        harness.setLibrary(player1, List.of(first, second, third));

        harness.castFromHand(player1, new MineshaftSpider(), "{3}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void doesNotDoubleItsOwnWardTrigger() {
        Permanent throne = addThrone(CardSubtype.GOLEM);
        castAbradeAtThrone(throne);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Roaming Throne");
        harness.assertInGraveyard(player2, "Abrade");
    }

    @Test
    void doublesWardOfAnotherMatchingThrone() {
        Permanent target = addThrone(CardSubtype.GOLEM);
        addThrone(CardSubtype.GOLEM);
        castAbradeAtThrone(target);

        assertThat(gd.stack).hasSize(3);
    }

    @Test
    void doesNotDoubleWardOfAnotherThroneWithoutMatchingType() {
        Permanent target = addThrone(CardSubtype.WIZARD);
        addThrone(CardSubtype.SPIDER);
        castAbradeAtThrone(target);

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    void doublesDeathTriggerOfChosenTypeCreature() {
        addThrone(CardSubtype.GNOME);
        Permanent gnome = harness.addToBattlefieldAndReturn(player1, new MarketGnome());
        RoamingThrone first = new RoamingThrone();
        RoamingThrone second = new RoamingThrone();
        RoamingThrone third = new RoamingThrone();
        harness.setLibrary(player1, List.of(first, second, third));
        harness.setHand(player1, List.of(new Abrade()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castModalInstant(player1, 0, 0, List.of(gnome.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Market Gnome");
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player1, 22);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
    }
    private void castAbradeAtThrone(Permanent throne) {
        harness.setHand(player2, List.of(new Abrade()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castModalInstant(player2, 0, 1, List.of(throne.getId()));
    }

    @Test
    @DisplayName("Roaming Throne doubles a chosen-type creature's block trigger that deals damage to \"that creature\"")
    void doublesBlockTriggerOfChosenTypeCreature() {
        Permanent throne = harness.addToBattlefieldAndReturn(player2, new RoamingThrone());
        throne.setChosenSubtype(CardSubtype.DOG);
        addCreatureReady(player2, new AshmouthHound());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Ashmouth Hound")).hasSize(2);
        harness.passBothPriorities();
        assertThat(attacker.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Ashmouth Hound")).hasSize(1);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Each instance of a doubled block trigger chooses its own target")
    void doubledBlockTriggerChoosesTargetsSeparately() {
        Permanent throne = harness.addToBattlefieldAndReturn(player2, new RoamingThrone());
        throne.setChosenSubtype(CardSubtype.SOLDIER);
        addCreatureReady(player2, new EliteJavelineer());
        Permanent blocked = addCreatureReady(player1, new GrizzlyBears());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        blocked.setAttacking(true);
        other.setAttacking(true);
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));
        harness.handlePermanentChosen(player2, blocked.getId());
        harness.handlePermanentChosen(player2, other.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(blocked.getMarkedDamage()).isEqualTo(1);
        assertThat(other.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Roaming Throne doubles an \"at the beginning of your end step\" ability of a creature of the chosen type (CR 603.3)")
    void doublesChosenTypeCreatureEndStepTrigger() {
        addThrone(CardSubtype.PRAETOR);
        harness.addToBattlefieldAndReturn(player1, new JinGitaxiasCoreAugur());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(2)
                .allSatisfy(entry -> assertThat(entry.getCard().getName()).isEqualTo("Jin-Gitaxias, Core Augur"));
    }

    private Permanent addThrone(CardSubtype chosenSubtype) {
        Permanent throne = harness.addToBattlefieldAndReturn(player1, new RoamingThrone());
        throne.setChosenSubtype(chosenSubtype);
        return throne;
    }

    @Test
    @DisplayName("Roaming Throne doubles a \"whenever you gain life, you may\" ability of a creature of the chosen type (CR 603.2d)")
    void doublesChosenTypeCreatureLifeGainMayTrigger() {
        harness.forceActivePlayer(player1);
        addThrone(CardSubtype.ROBOT);
        harness.addToBattlefieldAndReturn(player1, new RatchetFieldMedic());

        harness.inMutationScope(() -> gd.rulesEvents.occur(new LifeEvent.Gained(player1.getId(), 1, null, null)));

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Ratchet, Field Medic"))
                .hasSize(2);
    }

    @Test
    @DisplayName("Roaming Throne doubles a chosen-type creature's \"whenever this is dealt damage\" for noncombat damage")
    void doublesDealtDamageTriggerForNoncombatDamage() {
        addThrone(CardSubtype.DINOSAUR);
        Permanent raptor = harness.addToBattlefieldAndReturn(player1, new RipjawRaptor());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, raptor.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Ripjaw Raptor")).hasSize(2);
    }

    @Test
    @DisplayName("Roaming Throne doubles a chosen-type creature's \"whenever this is dealt damage\" for combat damage")
    void doublesDealtDamageTriggerForCombatDamage() {
        Permanent throne = harness.addToBattlefieldAndReturn(player2, new RoamingThrone());
        throne.setChosenSubtype(CardSubtype.DINOSAUR);
        Permanent raptor = harness.addToBattlefieldAndReturn(player2, new RipjawRaptor());
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new FugitiveWizard());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        raptor.setSummoningSick(false);
        raptor.setBlocking(true);
        raptor.addBlockingTarget(gd.playerBattlefields.get(player1.getId()).indexOf(attacker));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of());
        harness.passBothPriorities();

        // Combat damage, and the two triggers resolving: a card each.
        harness.assertInGraveyard(player1, "Fugitive Wizard");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Roaming Throne doubles a chosen-type creature's \"whenever another creature you control dies\"")
    void doublesAllyCreatureDeathTrigger() {
        addThrone(CardSubtype.HUMAN);
        harness.addToBattlefieldAndReturn(player1, new ZulaportCutthroat());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Zulaport Cutthroat")).hasSize(2);
    }

    @Test
    @DisplayName("Roaming Throne doubles the echo ability of a creature of the chosen type (CR 702.30a, 603.3)")
    void doublesEchoOfChosenTypeCreature() {
        addThrone(CardSubtype.INSECT);
        harness.castFromHand(player1, new Acridian(), "{1}{G}");
        harness.passBothPriorities();

        advanceToUpkeep(player1);

        assertThat(gd.stack).filteredOn(entry -> entry.getDescription().equals("Acridian's upkeep ability"))
                .hasSize(2);
    }
}
