package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.k.KetramoseTheNewDawn;
import com.github.laxika.magicalvibes.cards.c.CoffinPurge;
import com.github.laxika.magicalvibes.cards.d.DontBlink;
import com.github.laxika.magicalvibes.cards.g.GristTheHungerTide;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mortivore;
import com.github.laxika.magicalvibes.cards.p.PullFromEternity;
import com.github.laxika.magicalvibes.cards.w.WhiteKnight;
import com.github.laxika.magicalvibes.cards.w.WretchedBonemass;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AltarOfTheWretched.class, WretchedBonemass.class, GrizzlyBears.class, HillGiant.class, AirElemental.class,
        WhiteKnight.class, Mortivore.class, PullFromEternity.class, CoffinPurge.class, DontBlink.class,
        GristTheHungerTide.class, KetramoseTheNewDawn.class})
class AltarOfTheWretchedTest extends BaseCardTest {

    @Test
    @DisplayName("Craft materials from the battlefield and from the graveyard are exiled as one event (CR 603.2c)")
    void craftMaterialsAreExiledTogether() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        harness.addToBattlefield(player1, new KetramoseTheNewDawn());
        Permanent permanentMaterial = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondPermanentMaterial = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        HillGiant graveyardMaterial = new HillGiant();
        harness.setGraveyard(player1, List.of(graveyardMaterial));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.handleMultipleCardsChosen(player1,
                List.of(permanentMaterial.getCard().getId(), secondPermanentMaterial.getCard().getId(),
                        graveyardMaterial.getId()));

        // One trigger for the Altar, which is exiled as a cost of its own, and one for the three materials.
        assertThat(gd.stack).filteredOn(entry -> entry.getCard() instanceof KetramoseTheNewDawn).hasSize(2);
    }

    @Test
    @DisplayName("ETB may sacrifice a nontoken creature to draw and mill its power")
    void etbSacrificeDrawsAndMillsEqualToPower() {
        harness.addToBattlefield(player1, new HillGiant());
        List<Card> library = List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        harness.setLibrary(player1, library);
        castAltar();

        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 3);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        harness.assertInGraveyard(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Declining the ETB sacrifice does nothing")
    void decliningEtbSacrificeDoesNothing() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        castAltar();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Craft returns Wretched Bonemass with crafted power and keywords")
    void craftUsesCreaturePowerAndKeywords() {
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AltarOfTheWretched());
        Permanent flyingMaterial = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent groundMaterial = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.handleMultipleCardsChosen(player1,
                List.of(flyingMaterial.getCard().getId(), groundMaterial.getCard().getId()));
        harness.passBothPriorities();

        Permanent bonemass = findBonemass();
        assertThat(gqs.getEffectivePower(gd, bonemass)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bonemass)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, bonemass, Keyword.FLYING)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(altar, flyingMaterial, groundMaterial);
    }

    @Test
    @DisplayName("The graveyard ability returns Altar of the Wretched to hand")
    void returnsFromGraveyardToHand() {
        AltarOfTheWretched altar = new AltarOfTheWretched();
        harness.setGraveyard(player1, List.of(altar));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(altar);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(altar);
    }

    @Test
    @DisplayName("Craft inherits first strike and protection from a graveyard material")
    void craftInheritsProtection() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        WhiteKnight material = new WhiteKnight();
        harness.setGraveyard(player1, List.of(material));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();

            Permanent bonemass = findBonemass();
            assertThat(gqs.getEffectivePower(gd, bonemass)).isEqualTo(2);
            assertThat(gqs.hasKeyword(gd, bonemass, Keyword.FIRST_STRIKE)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, bonemass, CardColor.BLACK)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, bonemass, CardColor.RED)).isFalse();
        });
    }

    @Test
    @DisplayName("Crafted Bonemass cannot attack immediately without haste")
    void craftedCreatureHasSummoningSickness() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        Permanent material = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();

            assertThat(als.canAttack(gd, findBonemass(), player1.getId())).isFalse();
        });
    }

    @Test
    @DisplayName("Bonemass uses and updates an exiled material's characteristic-defined power")
    void craftUsesCharacteristicDefinedPower() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        Permanent material = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Mortivore mortivore = new Mortivore();
        harness.setGraveyard(player1, List.of(mortivore, new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.handleMultipleCardsChosen(player1, List.of(material.getCard().getId(), mortivore.getId()));
        harness.passBothPriorities();

        Permanent bonemass = findBonemass();
        assertThat(gqs.getEffectivePower(gd, bonemass)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bonemass)).isEqualTo(6);
        harness.setGraveyard(player2, List.of(new HillGiant(), new GrizzlyBears()));
        assertThat(gqs.getEffectivePower(gd, bonemass)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, bonemass)).isEqualTo(7);
    }

    @Test
    @DisplayName("ETB uses the sacrificed creature's power including counters")
    void etbUsesLastKnownPower() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        castAltar();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("ETB can't sacrifice a creature token")
    void etbSacrificesOnlyNontokenCreature() {
        GrizzlyBears tokenCard = new GrizzlyBears();
        tokenCard.setToken(true);
        Permanent token = harness.addToBattlefieldAndReturn(player1, tokenCard);
        harness.addToBattlefield(player1, new HillGiant());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        castAltar();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(token);
        harness.assertInGraveyard(player1, "Hill Giant");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Craft can't be activated during an opponent's turn")
    void craftOnlyAtSorcerySpeed() {
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AltarOfTheWretched());
        Permanent material = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(altar, material);
    }

    @Test
    @DisplayName("Bonemass crafted only with a creature token is 0/0 and dies")
    void craftWithTokenGivesNoPower() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        HillGiant tokenCard = new HillGiant();
        tokenCard.setToken(true);
        harness.addToBattlefield(player1, tokenCard);
        activateCraft();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Altar of the Wretched");
    }

    @Test
    @DisplayName("Bonemass loses the power and keywords of a material that leaves exile")
    void materialLeavingExileNoLongerCounts() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        Permanent flyer = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        activateCraft();
        harness.handleMultipleCardsChosen(player1, List.of(flyer.getCard().getId(), bears.getCard().getId()));

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.passBothPriorities();
            harness.setHand(player1, List.of(new PullFromEternity()));
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.castInstant(player1, 0, flyer.getCard().getId());
            harness.passBothPriorities();

            Permanent bonemass = findBonemass();
            assertThat(gqs.getEffectivePower(gd, bonemass)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, bonemass)).isEqualTo(2);
            assertThat(gqs.hasKeyword(gd, bonemass, Keyword.FLYING)).isFalse();
        });
    }

    @Test
    @DisplayName("Grist in the graveyard is a creature card that can be used to craft")
    void craftAcceptsGristFromGraveyard() {
        harness.addToBattlefield(player1, new AltarOfTheWretched());
        harness.setGraveyard(player1, List.of(new GristTheHungerTide()));
        activateCraft();
        harness.passBothPriorities();

        Permanent bonemass = findBonemass();
        assertThat(gqs.getEffectivePower(gd, bonemass)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bonemass)).isEqualTo(1);
    }

    @Test
    @DisplayName("Craft doesn't return the Altar after it left exile and was exiled again")
    void craftDoesNotReturnNewExiledObject() {
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AltarOfTheWretched());
        harness.addToBattlefield(player1, new GrizzlyBears());
        activateCraft();
        Card altarCard = altar.getOriginalCard();
        harness.setHand(player1, List.of(new PullFromEternity(), new CoffinPurge()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, altarCard.getId());
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(altarCard);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0, altarCard.getId());
        harness.passBothPriorities();
        assertThat(gd.findExiledCard(altarCard.getId())).isNotNull();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.findExiledCard(altarCard.getId())).isNotNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Don't Blink shuffles the crafted Bonemass into its owner's library as it would enter from exile")
    void craftedBonemassEntersFromExile() {
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AltarOfTheWretched());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of());
        activateCraft();
        harness.castFromHand(player1, new DontBlink(), "{1}{U}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(altar.getOriginalCard());
    }

    private void activateCraft() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateAbility(player1, 0, null, null);
    }

    private Permanent findBonemass() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.isTransformed() && permanent.getCard() instanceof WretchedBonemass)
                .findFirst()
                .orElseThrow();
    }

    private void castAltar() {
        harness.castFromHand(player1, new AltarOfTheWretched(), "{2}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
