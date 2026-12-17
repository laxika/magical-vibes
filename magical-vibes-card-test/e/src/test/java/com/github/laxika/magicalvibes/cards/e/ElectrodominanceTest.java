package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.BankruptInBlood;
import com.github.laxika.magicalvibes.cards.l.LightningAxe;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.q.Quench;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Electrodominance.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        BankruptInBlood.class, EssenceCapture.class, Quench.class})
class ElectrodominanceTest extends BaseCardTest {

    @Test
    @DisplayName("Deals X damage and offers a nonland hand spell with mana value X or less")
    void dealsDamageAndOffersEligibleHandSpell() {
        Electrodominance electrodominance = new Electrodominance();
        GrizzlyBears eligibleSpell = new GrizzlyBears();
        HillGiant tooExpensiveSpell = new HillGiant();
        Forest land = new Forest();
        harness.setHand(player1, new ArrayList<>(List.of(electrodominance, eligibleSpell, tooExpensiveSpell, land)));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(eligibleSpell.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Does not offer hand spells whose mana value exceeds X")
    void noOfferForSpellsAboveX() {
        Electrodominance electrodominance = new Electrodominance();
        HillGiant tooExpensiveSpell = new HillGiant();
        harness.setHand(player1, new ArrayList<>(List.of(electrodominance, tooExpensiveSpell)));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, 1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(tooExpensiveSpell);
    }

    @Test
    @DisplayName("Declining the free cast leaves the eligible spell in hand")
    void decliningFreeCastLeavesSpellInHand() {
        Electrodominance electrodominance = new Electrodominance();
        GrizzlyBears eligibleSpell = new GrizzlyBears();
        harness.setHand(player1, new ArrayList<>(List.of(electrodominance, eligibleSpell)));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).contains(eligibleSpell);
    }

    @Test
    @DisplayName("Declining the free cast does not reveal the card that was offered")
    void decliningDoesNotRevealTheUncastCard() {
        harness.setHand(player1, List.of(new Electrodominance(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        int logSize = gd.gameLog.size();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.gameLog.subList(logSize, gd.gameLog.size()).stream()
                .map(GameLogEntry::plainText)).noneMatch(log -> log.contains("Grizzly Bears"));
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Offers no spell whose mandatory additional cost cannot be paid")
    void cannotCastSpellWithoutMandatoryAdditionalCost() {
        BankruptInBlood spell = new BankruptInBlood();
        harness.setHand(player1, List.of(new Electrodominance(), spell));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("An accepted spell with no legal targets stays in hand")
    void spellWithNoLegalTargetsStaysInHand() {
        EssenceCapture spell = new EssenceCapture();
        harness.setHand(player1, List.of(new Electrodominance(), spell));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
        harness.assertNotInGraveyard(player1, "Essence Capture");
    }

    @Test
    @DisplayName("The free spell can target Electrodominance while it resolves")
    void freeSpellCanTargetResolvingElectrodominance() {
        Electrodominance electrodominance = new Electrodominance();
        Quench spell = new Quench();
        harness.setHand(player1, List.of(electrodominance, spell));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds()).contains(electrodominance.getId());
        harness.handlePermanentChosen(player1, electrodominance.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(spell.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Quench");
    }

    @Test
    @DisplayName("With X of 0 it deals no damage and offers no spell with greater mana value")
    void zeroXDealsNoDamageAndDoesNotOfferPositiveManaValueSpell() {
        Electrodominance ineligibleSpell = new Electrodominance();
        harness.setHand(player1, List.of(new Electrodominance(), ineligibleSpell));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(ineligibleSpell);
    }

    @Test
    @DisplayName("Casting one spell withdraws the other offers")
    void acceptingOneSpellRemovesOtherFreeCastOffers() {
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.setHand(player1, List.of(new Electrodominance(), first, second));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(first.getId());
        assertThat(gd.playerHands.get(player1.getId())).contains(second);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("A lethally damaged creature stays until the free-cast choice is answered")
    void lethallyDamagedCreatureRemainsUntilTheFreeCastChoiceFinishes() {
        GrizzlyBears target = new GrizzlyBears();
        harness.addToBattlefield(player2, target);
        harness.setHand(player1, List.of(new Electrodominance(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, 2, harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.handleMayAbilityChosen(player1, true);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("Offers a split card whose half fits X and casts only a half that fits")
    void offersSplitCardByTheHalfThatFits() {
        WearTear wearTear = new WearTear();
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.setHand(player1, new ArrayList<>(List.of(new Electrodominance(), wearTear)));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, 1, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // Tear is the only half that fits, so it is cast without a choice of half and asks for an enchantment.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(chorusId).doesNotContain(fountainId);
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Tear");
    }
    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("Offers an Adventure whose own mana value is X or less on a card whose creature costs more")
    void offersAnAdventureThatFitsX() {
        BonecrusherGiant adventurer = new BonecrusherGiant();
        harness.setHand(player1, List.of(new Electrodominance(), adventurer));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice offer =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(offer).isNotNull();
        assertThat(offer.description().renderPublic()).contains("Stomp");
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(adventurer);
    }


    @Test
    @CardUsed(LightningAxe.class)
    @DisplayName("Offers a spell whose \"discard a card or pay {5}\" cost can be paid with mana left over after the free cast")
    void offersASpellWhoseAdditionalManaCostCanBePaid() {
        LightningAxe axe = new LightningAxe();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Electrodominance(), axe));
        harness.addMana(player1, ManaColor.RED, 8);

        harness.castInstant(player1, 0, 1, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(axe.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }
}
