package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DemonOfDeathsGate;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AspiringChampion.class, DemonOfDeathsGate.class, GrizzlyBears.class, Shock.class,
        PsychogenicProbe.class, SolRing.class, RayOfCommand.class, GrafdiggersCage.class,
        MaskwoodNexus.class, RestInPeace.class})
class AspiringChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifices itself, puts the first revealed creature card onto the battlefield and shuffles the rest back")
    void sacrificesItselfAndRevealsUntilCreature() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card nonCreature = new Shock();
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(nonCreature, creature));

        dealUnblockedCombat(champion);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(champion);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == creature);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonCreature);
    }

    @Test
    @DisplayName("A Demon put onto the battlefield this way deals damage equal to its power to each opponent")
    void revealedDemonDealsItsPowerToEachOpponent() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card demon = new DemonOfDeathsGate();
        harness.setLibrary(player1, List.of(demon));

        dealUnblockedCombat(champion);

        Permanent enteredDemon = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() == demon)
                .findFirst()
                .orElseThrow();
        assertThat(gd.getLife(player2.getId())).isEqualTo(17 - gqs.getEffectivePower(gd, enteredDemon));
    }

    @Test
    @DisplayName("A non-Demon creature put onto the battlefield deals no damage")
    void revealedNonDemonDoesNotDealAdditionalDamage() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        dealUnblockedCombat(champion);

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
    }

    @Test
    @CardUsed({AspiringChampion.class, PsychogenicProbe.class, SolRing.class})
    @DisplayName("The library is shuffled even when the top card is the creature")
    void firstCardCreatureStillCausesLibraryShuffle() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card creature = new AspiringChampion();
        Card remaining = new SolRing();
        harness.setLibrary(player1, List.of(creature, remaining));
        harness.addToBattlefield(player2, new PsychogenicProbe());

        dealUnblockedCombat(champion);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == creature);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remaining);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({AspiringChampion.class, PsychogenicProbe.class})
    @DisplayName("The library is shuffled even when the creature was its last card")
    void lastLibraryCardCreatureStillCausesShuffle() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        harness.setLibrary(player1, List.of(new AspiringChampion()));
        harness.addToBattlefield(player2, new PsychogenicProbe());

        dealUnblockedCombat(champion);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 18);
    }

    @Test
    @CardUsed({AspiringChampion.class, SolRing.class})
    @DisplayName("With no creature card, every revealed card stays in the library")
    void libraryWithoutCreaturesIsReturnedAfterSacrifice() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card first = new SolRing();
        Card second = new SolRing();
        harness.setLibrary(player1, List.of(first, second));

        dealUnblockedCombat(champion);

        harness.assertInGraveyard(player1, "Aspiring Champion");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({AspiringChampion.class})
    @DisplayName("With an empty library it is still sacrificed and nothing else happens")
    void emptyLibraryStillSacrificesChampion() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        harness.setLibrary(player1, List.of());

        dealUnblockedCombat(champion);

        harness.assertInGraveyard(player1, "Aspiring Champion");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({AspiringChampion.class, PsychogenicProbe.class})
    @DisplayName("With an empty library the library is still shuffled")
    void emptyLibraryStillCausesShuffleAfterSacrifice() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        harness.setLibrary(player1, List.of());
        harness.addToBattlefield(player2, new PsychogenicProbe());

        dealUnblockedCombat(champion);

        harness.assertInGraveyard(player1, "Aspiring Champion");
        harness.assertLife(player1, 18);
    }

    @Test
    @CardUsed({AspiringChampion.class})
    @DisplayName("If it already left the battlefield it can't be sacrificed and nothing is revealed")
    void sourceLeavingBeforeResolutionDoesNotRevealCreature() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card creature = new AspiringChampion();
        harness.setLibrary(player1, List.of(creature));
        champion.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();
        assertThat(gd.stack).hasSize(1);

        champion.setMarkedDamage(3);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aspiring Champion");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({AspiringChampion.class, RayOfCommand.class})
    @DisplayName("If an opponent gained control of it in response, it isn't sacrificed and nothing is revealed")
    void losingControlBeforeResolutionPreventsSacrifice() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card creature = new AspiringChampion();
        harness.setLibrary(player1, List.of(creature));
        harness.setHand(player2, List.of(new RayOfCommand()));
        champion.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.castAndResolveInstant(player2, 0, champion.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(champion);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({AspiringChampion.class, DemonOfDeathsGate.class, GrafdiggersCage.class})
    @DisplayName("A Demon that can't enter from the library stays there and deals no damage")
    void demonThatCannotEnterDealsNoDamage() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        Card demon = new DemonOfDeathsGate();
        harness.setLibrary(player1, List.of(demon));
        harness.addToBattlefield(player2, new GrafdiggersCage());

        dealUnblockedCombat(champion);

        harness.assertInGraveyard(player1, "Aspiring Champion");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(demon);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed({AspiringChampion.class, GrizzlyBears.class, MaskwoodNexus.class})
    @DisplayName("A creature that is a Demon only on the battlefield deals damage equal to its power")
    void creatureThatIsADemonOnTheBattlefieldDealsDamage() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        dealUnblockedCombat(champion);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player2, 15);
    }

    @Test
    @CardUsed({AspiringChampion.class, GrizzlyBears.class, RestInPeace.class})
    @DisplayName("It still counts as sacrificed when it is exiled instead of going to the graveyard")
    void sacrificeReplacedWithExileStillRevealsCreature() {
        Permanent champion = addReadyCreature(new AspiringChampion());
        harness.addToBattlefield(player2, new RestInPeace());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        dealUnblockedCombat(champion);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(champion);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    private Permanent addReadyCreature(Card card) {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, card);
        creature.setSummoningSick(false);
        return creature;
    }

    private void dealUnblockedCombat(Permanent attacker) {
        attacker.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.passUntil(TurnStep.END_OF_COMBAT);
    }
}
