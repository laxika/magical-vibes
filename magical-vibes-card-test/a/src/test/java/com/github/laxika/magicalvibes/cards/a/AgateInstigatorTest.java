package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.j.JadeMage;
import com.github.laxika.magicalvibes.cards.e.EsixFractalBloom;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.w.WhipOfErebos;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgateInstigator.class, GrizzlyBears.class, WhipOfErebos.class, EsixFractalBloom.class, JadeMage.class,
        DoubleMajor.class, Humility.class, LightningBolt.class, RaiseTheAlarm.class})
class AgateInstigatorTest extends BaseCardTest {

    @Test
    @DisplayName("Paid offspring creates a 1/1 token copy")
    void offspringCreatesOneOneTokenCopyWhenPaid() {
        harness.setHand(player1, List.of(new AgateInstigator()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1)
                .allMatch(token -> gqs.getEffectivePower(gd, token) == 1
                        && gqs.getEffectiveToughness(gd, token) == 1);
    }

    @Test
    @DisplayName("Without offspring paid no token is created")
    void doesNotCreateOffspringTokenWhenNotPaid() {
        harness.setHand(player1, List.of(new AgateInstigator()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Another creature you control entering deals 1 damage to each opponent")
    void anotherCreatureYouControlEnteringDealsDamageToEachOpponent() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AgateInstigator());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("An opponent's creature entering doesn't trigger")
    void opponentCreatureEnteringDoesNotTrigger() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AgateInstigator());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A prevention on the opponent prevents the damage to each opponent")
    void preventionOnTheOpponentPreventsTheDamage() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AgateInstigator());
        Prevention.addOnPlayer(gd, PreventDamageEffect.toYouAnd(Subjects.creaturesYouControl()), player2.getId());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("The damage to each opponent has the source's lifelink")
    void damageToEachOpponentHasTheSourcesLifelink() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new WhipOfErebos());
        harness.addToBattlefield(player1, new AgateInstigator());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Esix is offered for the offspring copy; declined, the 1/1 copy is made and the turn's offer is spent")
    void esixIsOfferedForTheOffspringCopy() {
        harness.addToBattlefield(player1, new EsixFractalBloom());
        harness.addToBattlefield(player1, new JadeMage());
        harness.setHand(player1, List.of(new AgateInstigator()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement()
                .satisfies(token -> {
                    assertThat(token.getCard().getName()).isEqualTo("Agate Instigator");
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
                });

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Saproling"))
                .hasSize(1);
    }

    @Test
    @DisplayName("Accepting Esix for the offspring copy copies the chosen creature instead")
    void acceptingEsixReplacesTheOffspringCopy() {
        harness.addToBattlefield(player1, new EsixFractalBloom());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AgateInstigator()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .singleElement()
                .satisfies(token -> assertThat(token.getCard().getName()).isEqualTo("Grizzly Bears"));
    }

    @Test
    @DisplayName("The offspring token triggers the original, makes no further token and has the damage ability itself")
    void offspringTokenTriggersTheOriginalAndHasTheDamageAbility() {
        castWithOffspring();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Agate Instigator")).hasSize(2);
        harness.assertLife(player2, 19);

        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Offspring still creates the token when the original dies in response, and the original deals no damage")
    void offspringStillCreatesTheTokenAfterTheOriginalDies() {
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        castWithOffspring();
        harness.passBothPriorities();
        harness.castAndResolveInstant(player2, 0, findPermanent(player1, "Agate Instigator").getId());
        harness.assertInGraveyard(player1, "Agate Instigator");
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Agate Instigator"))
                .singleElement()
                .satisfies(token -> {
                    assertThat(token.getCard().isToken()).isTrue();
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
                });
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The damage is still dealt when Agate Instigator dies with its trigger on the stack")
    void damageIsStillDealtAfterTheSourceDies() {
        Permanent instigator = harness.addToBattlefieldAndReturn(player1, new AgateInstigator());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player2, 0, instigator.getId());
        harness.assertInGraveyard(player1, "Agate Instigator");
        harness.assertLife(player2, 20);
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("A copy of the spell cast with offspring paid creates its own offspring token")
    void copyOfTheSpellKeepsThePaidOffspringCost() {
        AgateInstigator instigator = new AgateInstigator();
        harness.setHand(player1, List.of(instigator, new DoubleMajor()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castKickedCreature(player1, 0);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, instigator.getId());
        resolveAllTriggers();

        List<Permanent> instigators = findPermanents(player1, "Agate Instigator");
        assertThat(instigators).hasSize(4);
        assertThat(instigators).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(3);
        assertThat(instigators).filteredOn(permanent -> gqs.getEffectiveToughness(gd, permanent) == 1).hasSize(2);
        // The four enter one after another and trigger the zero, one, two and three already there.
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Offspring doesn't trigger when the creature has no abilities as it enters")
    void offspringDoesNotTriggerWithoutTheAbility() {
        harness.addToBattlefield(player1, new Humility());
        castWithOffspring();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Agate Instigator"))
                .singleElement()
                .satisfies(permanent -> assertThat(permanent.getCard().isToken()).isFalse());
    }

    @Test
    @DisplayName("Two creature tokens entering together trigger the damage twice")
    void twoTokensEnteringTogetherTriggerTwice() {
        harness.addToBattlefield(player1, new AgateInstigator());
        harness.setHand(player1, List.of(new RaiseTheAlarm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Neither its own entry nor a noncreature permanent entering triggers the damage")
    void ownEntryAndNoncreatureEntryDoNotTrigger() {
        harness.enterBattlefieldAndReturn(player1, new AgateInstigator());
        harness.enterBattlefieldAndReturn(player1, new WhipOfErebos());
        resolveAllTriggers();

        harness.assertLife(player2, 20);
    }

    private void castWithOffspring() {
        harness.setHand(player1, List.of(new AgateInstigator()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castKickedCreature(player1, 0);
    }
}
