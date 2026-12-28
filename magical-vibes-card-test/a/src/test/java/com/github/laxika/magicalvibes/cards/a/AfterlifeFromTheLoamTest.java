package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.w.WaywardServant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AfterlifeFromTheLoam.class, GrizzlyBears.class, GroundSeal.class, HillGiant.class, HolyDay.class,
        WaywardServant.class})
class AfterlifeFromTheLoamTest extends BaseCardTest {

    @Test
    @DisplayName("Returns one creature card from each graveyard under your control as a Zombie in addition to its types")
    void returnsUpToOneCreatureFromEachGraveyardAsZombiesUnderYourControl() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new HillGiant();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactlyInAnyOrder(ownCreature.getId(), opponentCreature.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .doesNotContain(ownCreature.getId(), opponentCreature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(ownCreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(opponentCreature);

        Permanent returnedOwnCreature = findPermanent(player1, "Grizzly Bears");
        Permanent returnedOpponentCreature = findPermanent(player1, "Hill Giant");
        assertThat(PermanentGrants.subtypesOf(gd, returnedOwnCreature)).contains(CardSubtype.ZOMBIE);
        assertThat(PermanentGrants.subtypesOf(gd, returnedOpponentCreature)).contains(CardSubtype.ZOMBIE);
        assertThat(returnedOwnCreature.getCard().getSubtypes()).contains(CardSubtype.BEAR);
    }

    @Test
    @DisplayName("Can be cast choosing no targets")
    void mayChooseNoTargets() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears", "Afterlife from the Loam");
    }

    @Test
    @DisplayName("Can't target two creature cards in the same graveyard")
    void cannotTargetMoreThanOneCardFromTheSameGraveyard() {
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new HillGiant();
        harness.setGraveyard(player1, List.of(firstCreature, secondCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(
                player1, List.of(firstCreature.getId(), secondCreature.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at most one");
    }

    @Test
    @DisplayName("Can't target a noncreature card")
    void cannotTargetNonCreatureCards() {
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(instant, new GrizzlyBears()));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(instant.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can return only the opponent's creature card, untapped and as a Zombie")
    void mayReturnOnlyTheOpponentsCreature() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new HillGiant();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(opponentCreature.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownCreature);
        assertThat(findPermanent(player1, "Hill Giant").isTapped()).isFalse();
        assertThat(PermanentGrants.subtypesOf(gd, findPermanent(player1, "Hill Giant"))).contains(CardSubtype.ZOMBIE);
    }

    @Test
    @DisplayName("Still returns the remaining target when the other one has left its graveyard")
    void resolvesForTheRemainingTargetWhenOneLeavesTheGraveyard() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new HillGiant();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(PermanentGrants.subtypesOf(gd, findPermanent(player1, "Hill Giant"))).contains(CardSubtype.ZOMBIE);
    }

    @Test
    @DisplayName("Delving five cards pays the whole generic cost and the targeted creatures still return")
    void delvePaysTheGenericCostWhileLeavingChosenCreaturesInTheGraveyards() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new HillGiant();
        List<Card> delvedCards = List.of(new HolyDay(), new HolyDay(), new HolyDay(),
                new HolyDay(), new HolyDay());
        harness.setGraveyard(player1, List.of(ownCreature, delvedCards.get(0), delvedCards.get(1),
                delvedCards.get(2), delvedCards.get(3), delvedCards.get(4)));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castInstantWithMultipleGraveyardExile(player1, 0, null, List.of(1, 2, 3, 4, 5));
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrderElementsOf(delvedCards);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Hill Giant");
    }

    @Test
    @DisplayName("A targeted creature card exiled for delve stays exiled while the other target returns")
    void mayTargetACreatureThatIsExiledToPayForDelve() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new HillGiant();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLACK, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .targetIds(List.of(ownCreature.getId(), opponentCreature.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0)))
                .build());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(ownCreature);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Returned creatures are already Zombies as they enter, so a Zombie-enters trigger sees each of them")
    void returnedCreaturesEnterAsZombies() {
        Card ownCreature = new GrizzlyBears();
        Card opponentCreature = new HillGiant();
        harness.addToBattlefield(player1, new WaywardServant());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opponentCreature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Can be cast with no targets while cards in graveyards can't be targeted")
    void canBeCastWithNoTargetsUnderGroundSeal() {
        Card creature = new GrizzlyBears();
        harness.addToBattlefield(player2, new GroundSeal());
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.castSorcery(player1, 0);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Afterlife from the Loam");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 3);
    }

    @Test
    @DisplayName("A cast that delves and targets no creature card asks for its targets once")
    void asksForNoTargetsOnlyOnce() {
        Card ownCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCreature, new HolyDay(), new HolyDay()));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.beginCast(player1, CastStart.fromHand(0));
        int asked = 0;
        for (int step = 0; step < 6 && gd.interaction.isAwaitingInput(); step++) {
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.MultiGraveyardChoice choice) {
                if (choice.prompt().renderPublic().contains("target")) {
                    asked++;
                }
                harness.handleMultipleCardsChosen(player1, List.of());
            } else {
                harness.handleMultiplePermanentsChosen(player1, List.of());
            }
        }

        assertThat(asked).isEqualTo(1);
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getTargetCardIds()).isEmpty());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownCreature);
    }

    @Test
    @DisplayName("Its targets are chosen before the cards exiled for delve")
    void targetsAreChosenBeforeDelve() {
        Card ownCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownCreature, new HolyDay(), new HolyDay()));
        harness.setHand(player1, List.of(new AfterlifeFromTheLoam()));
        addMana();

        harness.beginCast(player1, CastStart.fromHand(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(ownCreature.getId());
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .hasSize(3);
        assertThat(gd.stack).isEmpty();
    }
}
