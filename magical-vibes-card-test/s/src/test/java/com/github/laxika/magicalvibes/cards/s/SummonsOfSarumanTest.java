package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SummonsOfSaruman.class, CounselOfTheSoratami.class, GrizzlyBears.class, Shock.class})
class SummonsOfSarumanTest extends BaseCardTest {

    @Test
    void amassesOrcsMillsAndCastsEligibleMilledSpellForFree() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        CounselOfTheSoratami tooExpensive = new CounselOfTheSoratami();
        Shock eligible = new Shock();
        harness.setLibrary(player1, List.of(tooExpensive, eligible));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 2);

        Permanent army = findPermanent(player1, "Orc Army");
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(tooExpensive, eligible);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(tooExpensive, eligible);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
    }

    @Test
    void flashbackExilesXGraveyardCardsAndTheSpell() {
        Card spell = new SummonsOfSaruman();
        Card costCardOne = new GrizzlyBears();
        Card costCardTwo = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(spell, costCardOne, costCardTwo));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).xValue(2)
                .pay(CostPayment.graveyardCards(CostKey.permission(0), List.of(0, 1)))
                .build());
        harness.passBothPriorities();

        Permanent army = findPermanent(player1, "Orc Army");
        assertThat(army.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(costCardTwo, costCardOne, spell);
    }

    @Test
    void acceptingOneMilledSpellDoesNotAllowCastingAnother() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Shock first = new Shock();
        Shock second = new Shock();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 2);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
    }

    @Test
    void mayDeclineCastingAndLeavesMilledSpellInGraveyard() {
        Shock milled = new Shock();
        Shock alreadyInGraveyard = new Shock();
        harness.setGraveyard(player1, List.of(alreadyInGraveyard));
        harness.setLibrary(player1, List.of(milled));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 1);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(findPermanent(player1, "Orc Army").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(milled, alreadyInGraveyard);
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void zeroXMillsNothingAndNewZeroToughnessArmyDies() {
        Shock libraryCard = new Shock();
        harness.setLibrary(player1, List.of(libraryCard));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void castsMilledSorceryWithManaValueExactlyX() {
        CounselOfTheSoratami spell = new CounselOfTheSoratami();
        GrizzlyBears drawnFirst = new GrizzlyBears();
        GrizzlyBears drawnSecond = new GrizzlyBears();
        harness.setLibrary(player1, List.of(spell, new GrizzlyBears(), new GrizzlyBears(),
                drawnFirst, drawnSecond));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 3);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnFirst, drawnSecond);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(spell);
        assertThat(findPermanent(player1, "Orc Army").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
    }
    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("A milled split card may be cast as a half whose mana value is X or less")
    void castsMilledSplitCardHalfWithinX() {
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        WearTear wearTear = new WearTear();
        harness.setLibrary(player1, List.of(wearTear));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 1);
        harness.handleMayAbilityChosen(player1, true);

        // X is 1: Wear // Tear's mana value is 3 and Wear's is 2, but Tear's is 1 (CR 709.3a), so Tear, the only
        // half that may be cast, is cast and asks for its enchantment target.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(chorusId).doesNotContain(fountainId);
        harness.handlePermanentChosen(player1, chorusId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }

    @Test
    @CardUsed(RestInPeace.class)
    @DisplayName("A milled spell a replacement exiled instead can be cast from exile (CR 701.17c)")
    void castsMilledSpellExiledByAReplacement() {
        harness.addToBattlefield(player2, new RestInPeace());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 1);

        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.findExiledCard(target.getCard().getId())).isNotNull();
    }

    @Test
    @CardUsed({SanctifierEnVec.class, WearTear.class, Opt.class})
    @DisplayName("A milled split card a replacement exiled stays exiled when no half can be cast")
    void exiledSplitCardWithNoCastableHalfStaysExiled() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        WearTear wearTear = new WearTear();
        Opt opt = new Opt();
        harness.setLibrary(player1, List.of(wearTear, opt));
        harness.setHand(player1, List.of(new SummonsOfSaruman()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 2);

        assertThat(gd.findExiledCard(wearTear.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(opt);
        while (!gd.pendingMayAbilities.isEmpty()
                && !gd.pendingMayAbilities.getFirst().sourceCard().getId().equals(wearTear.getId())) {
            harness.handleMayAbilityChosen(player1, false);
        }
        // Neither Wear nor Tear has a target: the card isn't cast, and nothing puts it into a hand.
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(wearTear.getId())).isNotNull();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(wearTear);
    }
}
