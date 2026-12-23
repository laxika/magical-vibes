package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.a.AncientSpring;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.c.CityOfBrass;
import com.github.laxika.magicalvibes.cards.d.DimirAqueduct;
import com.github.laxika.magicalvibes.cards.f.ForceSpike;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.g.GnatMiser;
import com.github.laxika.magicalvibes.cards.m.MossfireValley;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Sasaya.class, SasayasEssence.class, Forest.class, GnatMiser.class, CityOfBrass.class,
        MossfireValley.class, AncientSpring.class, DimirAqueduct.class, ForceSpike.class, LlanowarElves.class})
class SasayaTest extends BaseCardTest {

    @Test
    @DisplayName("A land sacrificed for its mana still counts the other lands with its name, as it last existed")
    void landSacrificedForItsManaStillCountsOtherLandsWithItsName() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new AncientSpring());
        harness.addToBattlefield(player1, new AncientSpring());

        harness.activateAbility(player1, 1, 1, null, null);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("Reveals the hand as a cost and flips with seven land cards")
    void revealsHandAndFlipsWithSevenLands() {
        Permanent sasaya = addSasaya();
        harness.setHand(player1, lands(7));

        harness.activateAbility(player1, 0, null, null);

        assertThat(gameLogContains("reveals their hand")).isTrue();
        assertThat(sasaya.isTransformed()).isFalse();

        harness.passBothPriorities();

        assertThat(sasaya.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Does not flip when fewer than seven hand cards are lands")
    void doesNotFlipWithFewerThanSevenLands() {
        Permanent sasaya = addSasaya();
        List<Card> hand = lands(6);
        hand.add(new GnatMiser());
        harness.setHand(player1, hand);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(sasaya.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Adds green mana for each other Forest controlled")
    void addsManaForEachOtherLandWithSameName() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
    }

    @Test
    @DisplayName("A face-down land has no name, so tapping it adds no bonus mana for the other lands")
    void faceDownLandSharesNoName() {
        addTransformedSasaya();
        Permanent hidden = harness.addToBattlefieldAndReturn(player1, new Forest());
        hidden.setFaceDown(0, 0, Set.of(CardType.LAND), Set.of(CardSubtype.FOREST));
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger when an opponent taps a land")
    void doesNotTriggerForOpponentsLand() {
        addTransformedSasaya();
        harness.addToBattlefield(player2, new Forest());

        harness.tapPermanent(player2, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adds the bonus when a same-name land produces a chosen color")
    void addsManaForSameNameLandProducingAnyColor() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new CityOfBrass());
        harness.addToBattlefield(player1, new CityOfBrass());

        harness.activateAbility(player1, 1, null, null);
        harness.handleListChoice(player1, "RED");
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("Each bonus mana's type is chosen before the payment the land was tapped for goes on")
    void eachBonusManaTypeIsChosenBeforeThePaymentGoesOn() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new DimirAqueduct());
        harness.addToBattlefield(player1, new DimirAqueduct());
        harness.addToBattlefield(player1, new DimirAqueduct());
        LlanowarElves elves = new LlanowarElves();
        harness.castFromHand(player1, elves, "{G}");
        harness.setHand(player2, List.of(new ForceSpike()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        gs.activateAbility(gd, player1, 1, 0, null, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLACK");

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.pendingInteractions).isEmpty();
        var manaPool = gd.playerManaPools.get(player1.getId());
        assertThat(manaPool.get(ManaColor.BLUE)).isEqualTo(2);
        assertThat(manaPool.get(ManaColor.BLACK)).isEqualTo(2);
    }

    @Test
    @DisplayName("Checks the seven-land condition when the ability resolves")
    void doesNotFlipIfHandDropsBelowSevenLandsInResponse() {
        Permanent sasaya = addSasaya();
        harness.setHand(player1, lands(7));

        harness.activateAbility(player1, 0, null, null);
        harness.setHand(player1, lands(6));
        harness.passBothPriorities();

        assertThat(sasaya.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Can flip if the seventh land enters the hand before resolution")
    void flipsIfHandReachesSevenLandsInResponse() {
        Permanent sasaya = addSasaya();
        harness.setHand(player1, lands(6));

        harness.activateAbility(player1, 0, null, null);
        harness.setHand(player1, lands(7));
        harness.passBothPriorities();

        assertThat(sasaya.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Flipping Sasaya does not perform a transformation")
    void flipsRatherThanTransforms() {
        addSasaya();
        harness.setHand(player1, lands(7));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gameLogContains(" flips to ")).isTrue();
        assertThat(gameLogContains(" transforms into ")).isFalse();
    }

    @Test
    @DisplayName("The creature face does not grant additional mana")
    void frontFaceDoesNotAddMana() {
        addSasaya();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's same-name land does not increase the bonus")
    void doesNotCountOpponentsMatchingLands() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Forest());

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Different land names do not increase the bonus")
    void doesNotCountDifferentlyNamedLands() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new CityOfBrass());

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A land producing two types grants only one bonus mana per other matching land")
    void multiTypeLandDoesNotMultiplyBonusByNumberOfTypes() {
        addTransformedSasaya();
        harness.addToBattlefield(player1, new MossfireValley());
        harness.addToBattlefield(player1, new MossfireValley());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isLessThanOrEqualTo(3);
        harness.handleListChoice(player1, "RED");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addSasaya() {
        return harness.addToBattlefieldAndReturn(player1, new Sasaya());
    }

    private Permanent addTransformedSasaya() {
        Permanent sasaya = addSasaya();
        sasaya.setTransformed(true);
        sasaya.setCard(sasaya.getOriginalCard().getBackFaceCard());
        return sasaya;
    }

    private List<Card> lands(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new Forest());
        }
        return cards;
    }
}
