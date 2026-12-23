package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.r.ReactorRaid;
import com.github.laxika.magicalvibes.cards.m.MidgarCityOfMako;
import com.github.laxika.magicalvibes.cards.t.TurntimberSymbiosis;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.b.BigScore;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InscriptionOfRuin;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ReactorRaid.class, MidgarCityOfMako.class, ZiatorasEnvoy.class, AirElemental.class, ColossalDreadmaw.class, Forest.class, BigScore.class,
        InscriptionOfRuin.class, GrizzlyBears.class})
class ZiatorasEnvoyTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage lets the controller cast a spell with mana value equal to the damage")
    void castsSpellWithManaValueEqualToDamage() {
        AirElemental airElemental = new AirElemental();
        harness.setLibrary(player1, List.of(airElemental));
        addAttackingEnvoy();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.stack.getLast().getCard()).isSameAs(airElemental);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Air Elemental");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(airElemental);
    }

    @Test
    @DisplayName("A spell above the damage limit goes directly to hand")
    void putsTooExpensiveSpellIntoHand() {
        ColossalDreadmaw dreadmaw = new ColossalDreadmaw();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(dreadmaw));
        addAttackingEnvoy();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(dreadmaw);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(dreadmaw);
    }

    @Test
    @DisplayName("Declining the top-card choice puts the card into hand")
    void decliningPutsCardIntoHand() {
        AirElemental airElemental = new AirElemental();
        harness.setLibrary(player1, List.of(airElemental));
        addAttackingEnvoy();

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(airElemental);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(airElemental);
    }

    @Test
    @DisplayName("Combat damage lets the controller play an eligible land from the top")
    void playsLandFromTop() {
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        addAttackingEnvoy();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("An empty library leaves the combat trigger with nothing to play or put into hand")
    void emptyLibraryDoesNothing() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of());
        addAttackingEnvoy();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A land goes to hand when the land play allowance is exhausted")
    void exhaustedLandAllowancePutsLandIntoHand() {
        Forest forest = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(forest));
        gd.payLandDrop(player1.getId());
        addAttackingEnvoy();

        resolveCombatAndTrigger();

        harness.assertInHand(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining to play a land puts it into hand without spending a land play")
    void decliningLandPutsItIntoHand() {
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        addAttackingEnvoy();

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("A spell cannot be cast for free when its mandatory discard cost cannot be paid")
    void unpayableAdditionalCostPutsSpellIntoHand() {
        BigScore bigScore = new BigScore();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(bigScore));
        addAttackingEnvoy();

        resolveCombatAndTrigger();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Big Score");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bigScore);
    }

    @Test
    @DisplayName("Blitz grants haste and sacrifices the Envoy at the next end step, drawing a card")
    void blitzGrantsHasteSacrificesAndDraws() {
        harness.setHand(player1, List.of(new ZiatorasEnvoy()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        Permanent envoy = findPermanent(player1, "Ziatora's Envoy");
        assertThat(gqs.hasKeyword(gd, envoy, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Ziatora's Envoy");
        harness.assertInGraveyard(player1, "Ziatora's Envoy");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("The normal casting cost does not grant haste or cause an end-step sacrifice")
    void normalCastDoesNotApplyBlitz() {
        harness.castFromHand(player1, new ZiatorasEnvoy(), "{1}{B}{R}{G}");
        harness.passBothPriorities();

        Permanent envoy = findPermanent(player1, "Ziatora's Envoy");
        assertThat(gqs.hasKeyword(gd, envoy, Keyword.HASTE)).isFalse();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Ziatora's Envoy");
        harness.assertNotInGraveyard(player1, "Ziatora's Envoy");
    }

    @Test
    @DisplayName("A modal spell played from the top may be kicked before its modes, then choose two modes")
    void kickedModalSpellFromTheTopChoosesTwoModes() {
        harness.setLibrary(player1, List.of(new InscriptionOfRuin()));
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        addAttackingEnvoy();

        resolveCombatAndTrigger();
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Pay the kicker cost ({2}{B}{B})", "Don't pay the kicker cost");
        harness.handleListChoice(player1, "Pay the kicker cost ({2}{B}{B})");
        harness.handleListChoice(player1, "Target opponent discards two cards");
        harness.handleListChoice(player1, "Destroy target creature with mana value 3 or less");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack.getLast().getTargetIds()).containsExactly(player2.getId(), bears.getId());
        assertThat(gd.stack.getLast().isKicked()).isTrue();
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed({Opt.class, ThaliaGuardianOfThraben.class})
    @DisplayName("A top card whose cost increase can't be paid is logged once as not cast and goes to hand")
    void unpayableCostIncreaseIsLoggedOnceWithoutADecline() {
        Opt opt = new Opt();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(opt));
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        addAttackingEnvoy();

        resolveCombatAndTrigger();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Opt");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .filteredOn(line -> line.contains("doesn't pay") || line.contains("can't be cast")
                        || line.contains("isn't cast") || line.contains("declines"))
                .containsExactly("Opt isn't cast. It is put into " + player1.getUsername() + "'s hand.");
    }

    private Permanent addAttackingEnvoy() {
        Permanent envoy = addCreatureReady(player1, new ZiatorasEnvoy());
        envoy.setAttacking(true);
        return envoy;
    }

    private void resolveCombatAndTrigger() {
        resolveCombat();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({TurntimberSymbiosis.class})
    @DisplayName("A top card whose spell is above the damage limit can still be played as its land back face")
    void tooExpensiveSpellIsPlayedAsItsLandBackFace() {
        TurntimberSymbiosis symbiosis = new TurntimberSymbiosis();
        harness.setLibrary(player1, List.of(symbiosis));
        addAttackingEnvoy();

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanent(player1, "Turntimber, Serpentine Wood").getOriginalCard()).isSameAs(symbiosis);
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Turntimber Symbiosis"));
    }

    @Test
    @CardUsed({MidgarCityOfMako.class, ReactorRaid.class})
    @DisplayName("A land with an Adventure on top can be cast as the Adventure once no land may be played")
    void landWithAdventureIsCastAsTheAdventureWithoutALandPlay() {
        MidgarCityOfMako midgar = new MidgarCityOfMako();
        harness.setLibrary(player1, List.of(midgar));
        addAttackingEnvoy();
        gd.payLandDrop(player1.getId());

        resolveCombatAndTrigger();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Reactor Raid");
        assertThat(gd.stack.getLast().getPhysicalCard()).isSameAs(midgar);
    }
}
