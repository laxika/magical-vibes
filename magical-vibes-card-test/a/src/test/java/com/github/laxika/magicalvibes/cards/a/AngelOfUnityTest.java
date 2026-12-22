package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ExpeditionHealer;
import com.github.laxika.magicalvibes.cards.f.FissureWizard;
import com.github.laxika.magicalvibes.cards.k.KorBlademaster;
import com.github.laxika.magicalvibes.cards.m.MerfolkWindrobber;
import com.github.laxika.magicalvibes.cards.p.ProwlingFelidar;
import com.github.laxika.magicalvibes.cards.s.StreamOfUnconsciousness;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelOfUnity.class, ExpeditionHealer.class, FissureWizard.class,
        KorBlademaster.class, MerfolkWindrobber.class, ProwlingFelidar.class,
        StreamOfUnconsciousness.class, Unsummon.class})
class AngelOfUnityTest extends BaseCardTest {

    @Test
    @DisplayName("Entering and casting a party spell each give the chosen party creature card +1/+1, and the boosts add up")
    void perpetuallyBoostsAChosenPartyCreatureFromItsEtbTrigger() {
        ExpeditionHealer healerToBoost = new ExpeditionHealer();
        UUID healerToBoostId = healerToBoost.getId();
        harness.setHand(player1, List.of(new AngelOfUnity(), healerToBoost, new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualPowerToughnessChoice.class);
        harness.handleCardChosen(player1, 0);

        harness.castCreature(player1, 1);
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualPowerToughnessChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent permanent = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(candidate -> candidate.getCard().getId().equals(healerToBoostId))
                .findFirst().orElseThrow();
        assertThat(gqs.getEffectivePower(gd, permanent))
                .isEqualTo(permanent.getCard().getPower() + 2);
        assertThat(gqs.getEffectiveToughness(gd, permanent))
                .isEqualTo(permanent.getCard().getToughness() + 2);
    }

    @Test
    @DisplayName("No choice is made when the hand has no party creature card")
    void doesNotPromptWhenTheHandHasNoPartyCreature() {
        harness.setHand(player1, List.of(new AngelOfUnity(), new ProwlingFelidar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Clerics, Rogues, Warriors and Wizards can be chosen, but a creature card of none of those types can't")
    void offersEveryPartyTypeButExcludesNonpartyCreatures() {
        harness.setHand(player1, List.of(new AngelOfUnity(), new ExpeditionHealer(),
                new MerfolkWindrobber(), new KorBlademaster(), new FissureWizard(),
                new ProwlingFelidar()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        var choice = (PendingInteraction.PerpetualPowerToughnessChoice)
                gd.interaction.activeInteraction();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validIndices()).containsExactly(0, 1, 2, 3);
        harness.handleCardChosen(player1, 1);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 1);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        Permanent rogue = findPermanent(player1, "Merfolk Windrobber");
        assertThat(gqs.getEffectivePower(gd, rogue))
                .isEqualTo(rogue.getCard().getPower() + 1);
        assertThat(gqs.getEffectiveToughness(gd, rogue))
                .isEqualTo(rogue.getCard().getToughness() + 1);
    }

    @Test
    @DisplayName("Casting a spell that isn't a party spell doesn't trigger the ability")
    void doesNotTriggerForANonpartySpellEvenWithAnEligibleCardInHand() {
        harness.addToBattlefield(player1, new AngelOfUnity());
        harness.setHand(player1, List.of(new ProwlingFelidar(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Prowling Felidar");
    }

    @Test
    @DisplayName("The cast trigger resolves before the party spell, even if Angel of Unity has left the battlefield")
    void castTriggerResolvesBeforeThePartySpellAndSurvivesItsSourceLeaving() {
        harness.addToBattlefield(player1, new AngelOfUnity());
        harness.setHand(player1, List.of(new KorBlademaster(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(2);
        harness.getPermanentRemovalService().removePermanentToGraveyard(
                gd, findPermanent(player1, "Angel of Unity"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Kor Blademaster");
        var choice = (PendingInteraction.PerpetualPowerToughnessChoice)
                gd.interaction.activeInteraction();
        assertThat(choice.validIndices()).containsExactly(0);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        Permanent healer = findPermanent(player1, "Expedition Healer");
        assertThat(gqs.getEffectivePower(gd, healer))
                .isEqualTo(healer.getCard().getPower() + 1);
        assertThat(gqs.getEffectiveToughness(gd, healer))
                .isEqualTo(healer.getCard().getToughness() + 1);
    }

    @Test
    @DisplayName("The perpetual boost doesn't end at end of turn")
    void perpetualBoostSurvivesEndOfTurnCleanup() {
        harness.setHand(player1, List.of(new AngelOfUnity(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent healer = findPermanent(player1, "Expedition Healer");
        assertThat(gqs.getEffectivePower(gd, healer)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, healer)).isEqualTo(3);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, healer)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, healer)).isEqualTo(3);
    }

    @Test
    @DisplayName("Casting a Wizard spell boosts a chosen party creature card")
    void castingAWizardBoostsAChosenCard() {
        harness.addToBattlefield(player1, new AngelOfUnity());
        harness.setHand(player1, List.of(new FissureWizard(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PerpetualPowerToughnessChoice.class);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        Permanent healer = findPermanent(player1, "Expedition Healer");
        assertThat(gqs.getEffectivePower(gd, healer))
                .isEqualTo(healer.getCard().getPower() + 1);
        assertThat(gqs.getEffectiveToughness(gd, healer))
                .isEqualTo(healer.getCard().getToughness() + 1);
    }

    @Test
    @DisplayName("Casting a noncreature Wizard spell triggers the ability")
    void castingANoncreaturePartySpellTriggers() {
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new AngelOfUnity());
        harness.setHand(player1, List.of(new StreamOfUnconsciousness(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, angel.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        Permanent healer = findPermanent(player1, "Expedition Healer");
        assertThat(gqs.getEffectivePower(gd, healer)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, healer)).isEqualTo(3);
    }

    @Test
    @DisplayName("A noncreature party card in hand can't be chosen")
    void noncreaturePartyCardCannotBeChosen() {
        harness.setHand(player1, List.of(new AngelOfUnity(), new StreamOfUnconsciousness(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        var choice = (PendingInteraction.PerpetualPowerToughnessChoice) gd.interaction.activeInteraction();
        assertThat(choice.validIndices()).containsExactly(1);
    }

    @Test
    @DisplayName("Casting a second Angel of Unity triggers the first one, and the second one triggers as it enters")
    void castingASecondAngelBoostsTwice() {
        harness.addToBattlefield(player1, new AngelOfUnity());
        harness.setHand(player1, List.of(new AngelOfUnity(), new ExpeditionHealer()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        Permanent healer = findPermanent(player1, "Expedition Healer");
        assertThat(gqs.getEffectivePower(gd, healer)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, healer)).isEqualTo(4);
    }

    @Test
    @DisplayName("The perpetual boost stays with the card when it returns to hand and is cast again")
    void perpetualBoostSurvivesReturningToHand() {
        harness.setHand(player1, List.of(new AngelOfUnity(), new ExpeditionHealer(), new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 6);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleCardChosen(player1, 0);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.castInstant(player1, 0, findPermanent(player1, "Expedition Healer").getId());
        resolveAllTriggers();
        harness.assertInHand(player1, "Expedition Healer");

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        Permanent healer = findPermanent(player1, "Expedition Healer");
        assertThat(gqs.getEffectivePower(gd, healer)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, healer)).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent casting a party spell doesn't trigger the ability")
    void anOpponentCastingAPartySpellDoesNotTriggerTheAngel() {
        harness.addToBattlefield(player1, new AngelOfUnity());
        harness.setHand(player1, List.of(new ExpeditionHealer()));
        harness.setHand(player2, List.of(new KorBlademaster()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player2, 0);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player2, "Kor Blademaster");
    }
}
