package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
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

@CardUsed({IndoraptorThePerfectHybrid.class, GrizzlyBears.class, Shock.class})
class IndoraptorThePerfectHybridTest extends BaseCardTest {

    @Test
    void bloodthirstXUsesDamageDealtToOpponentsThisTurn() {
        DamageHistoryFixtures.damageToPlayer(gd, player2.getId(), 4);
        castIndoraptor();

        assertThat(findPermanent(player1, "Indoraptor, the Perfect Hybrid")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    void enrageOffersSacrificeToTheRandomOpponent() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        shockIndoraptor(indoraptor);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void enrageDealsDamageEqualToPowerWhenOpponentDeclinesSacrifice() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        indoraptor.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        shockIndoraptor(indoraptor);

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.getLife(player2.getId())).isEqualTo(15);
        assertThat(findPermanent(player2, "Grizzly Bears")).isSameAs(bears);
    }

    @Test
    void enrageDealsDamageWithoutOfferingChoiceWhenNoCreatureCanBeSacrificed() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        shockIndoraptor(indoraptor);

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void bloodthirstIgnoresDamageToItsController() {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player1.getId());
        castIndoraptor();

        assertThat(findPermanent(player1, "Indoraptor, the Perfect Hybrid")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void bloodthirstCountsDamageFromAnOpponentsSource() {
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, player2.getId());
        castIndoraptor();

        assertThat(findPermanent(player1, "Indoraptor, the Perfect Hybrid")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    void enrageUsesLastKnownPowerAfterLethalDamageWhenSacrificeIsDeclined() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        indoraptor.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addToBattlefield(player2, new GrizzlyBears());
        shockIndoraptor(indoraptor);

        harness.assertInGraveyard(player1, "Indoraptor, the Perfect Hybrid");
        harness.handleMayAbilityChosen(player2, false);

        harness.assertLife(player2, 16);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void enrageUsesPowerAtResolutionRatherThanWhenDamageWasDealt() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        indoraptor.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, indoraptor.getId());
        indoraptor.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);
        harness.passBothPriorities();

        harness.assertLife(player2, 13);
    }

    @Test
    void enrageDoesNotAllowSacrificingATokenCreature() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        GrizzlyBears tokenCopy = new GrizzlyBears();
        tokenCopy.setToken(true);
        Permanent token = harness.addToBattlefieldAndReturn(player2, tokenCopy);
        shockIndoraptor(indoraptor);

        harness.assertLife(player2, 17);
        assertThat(findPermanent(player2, "Grizzly Bears")).isSameAs(token);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void enrageLetsTheOpponentChooseWhichNontokenCreatureToSacrifice() {
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        shockIndoraptor(indoraptor);
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, second.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(first).doesNotContain(second);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class, WrathOfGod.class})
    @DisplayName("Accepting the sacrifice asks for the lone Zombie's death replacement before it is sacrificed")
    void acceptedSacrificeAsksForTheDeathReplacementBeforeTheZombieIsSacrificed() {
        Card filler = new WrathOfGod();
        harness.setLibrary(player2, List.of(filler));
        Permanent indoraptor = harness.addToBattlefieldAndReturn(player1, new IndoraptorThePerfectHybrid());
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player2, new GravebaneZombie());
        shockIndoraptor(indoraptor);

        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, zombie.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOfSatisfying(ChoiceContext.ZoneMoveChoice.class,
                        choice -> assertThat(choice.subject()).isInstanceOfSatisfying(
                                ChoiceContext.ZoneMoveChoice.Subject.OfPermanent.class,
                                subject -> assertThat(subject.permanentId()).isEqualTo(zombie.getId())));
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(zombie);
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("sacrifices Gravebane Zombie")).isEmpty();

        harness.handleListChoice(player2, "Put it into its owner's library");

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(zombie);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(zombie.getCard(), filler);
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("sacrifices Gravebane Zombie"))
                .hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getName())
                .doesNotContain("Zombie");
        harness.assertLife(player2, 20);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void castIndoraptor() {
        harness.setHand(player1, List.of(new IndoraptorThePerfectHybrid()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    private void shockIndoraptor(Permanent indoraptor) {
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, indoraptor.getId());
        harness.passBothPriorities();
    }
}
