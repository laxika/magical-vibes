package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.c.CruelEdict;
import com.github.laxika.magicalvibes.cards.c.Chatterstorm;
import com.github.laxika.magicalvibes.cards.d.Damn;
import com.github.laxika.magicalvibes.cards.d.DarkestHour;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.d.DressDown;
import com.github.laxika.magicalvibes.cards.n.NestedShambler;
import com.github.laxika.magicalvibes.cards.u.UnholyHeat;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KalitasTraitorOfGhet.class, CruelEdict.class, SanctifierEnVec.class, NestedShambler.class, Chatterstorm.class, UnholyHeat.class, DressDown.class, Damn.class,
        DarkestHour.class, GrizzlyBears.class, MindRot.class, Shock.class})
class SanctifierEnVecTest extends BaseCardTest {

    @Test
    @DisplayName("Has protection from black and from red")
    void hasProtectionFromBlackAndRed() {
        Permanent sanctifier = harness.addToBattlefieldAndReturn(player1, new SanctifierEnVec());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, sanctifier, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, sanctifier, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, sanctifier, CardColor.GREEN)).isFalse();
    }

    @Test
    @DisplayName("Entering exiles every black and red card from all graveyards")
    void entersAndExilesBlackAndRedCardsFromAllGraveyards() {
        Card redCard = new UnholyHeat();
        Card blackCard = new NestedShambler();
        Card ownGreenCard = new Chatterstorm();
        Card opponentGreenCard = new Chatterstorm();
        harness.setGraveyard(player1, List.of(redCard, ownGreenCard));
        harness.setGraveyard(player2, List.of(blackCard, opponentGreenCard));

        castSanctifier();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ownGreenCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentGreenCard);
        assertThat(gd.findExiledCard(redCard.getId())).isNotNull();
        assertThat(gd.findExiledCard(blackCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("Exiles a dying black permanent and a resolving red spell instead of putting them into graveyards")
    void exilesBlackPermanentAndRedSpellInsteadOfGraveyards() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        Permanent shambler = harness.addToBattlefieldAndReturn(player2, new NestedShambler());
        harness.setHand(player1, List.of(new UnholyHeat()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, shambler.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(shambler.getCard());
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(shambler.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getName().equals("Unholy Heat"));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Unholy Heat"));
    }

    @Test
    @DisplayName("Stops exiling while Sanctifier en-Vec has lost all abilities")
    void abilityLossDisablesGraveyardReplacement() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        harness.addToBattlefield(player2, new DressDown());
        Permanent shambler = harness.addToBattlefieldAndReturn(player2, new NestedShambler());
        Card heat = new UnholyHeat();
        harness.setHand(player1, List.of(heat));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, shambler.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(shambler.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(heat);
        assertThat(gd.findExiledCard(shambler.getCard().getId())).isNull();
        assertThat(gd.findExiledCard(heat.getId())).isNull();
    }

    @Test
    @DisplayName("A green spell still goes to the graveyard")
    void greenSpellStillGoesToGraveyard() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        Card chatterstorm = new Chatterstorm();
        harness.setHand(player1, List.of(chatterstorm));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(chatterstorm);
        assertThat(gd.findExiledCard(chatterstorm.getId())).isNull();
        harness.assertOnBattlefield(player1, "Squirrel");
    }

    @Test
    @DisplayName("Entering exiles nothing when no graveyard holds a black or red card")
    void entersWithNoMatchingGraveyardCards() {
        Card greenCard = new Chatterstorm();
        harness.setGraveyard(player2, List.of(greenCard));

        castSanctifier();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(greenCard);
        assertThat(gd.findExiledCard(greenCard.getId())).isNull();
    }

    @Test
    @DisplayName("Exiles a black creature that dies at the same time as Sanctifier en-Vec")
    void exilesBlackCreatureDyingSimultaneouslyWithSanctifier() {
        Permanent sanctifier = harness.addToBattlefieldAndReturn(player1, new SanctifierEnVec());
        Permanent shambler = harness.addToBattlefieldAndReturn(player1, new NestedShambler());
        Card damn = new Damn();
        harness.setHand(player1, List.of(damn));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castWithOverload(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sanctifier.getCard(), damn);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shambler.getCard());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shambler.getCard());
        harness.assertNotOnBattlefield(player1, "Squirrel");
    }

    private void castSanctifier() {
        harness.setHand(player1, List.of(new SanctifierEnVec()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A dying black creature's controller chooses between Sanctifier en-Vec's and Kalitas's replacements")
    void dyingBlackCreatureOffersSanctifierAlongsideKalitas() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent shambler = harness.addToBattlefieldAndReturn(player2, new NestedShambler());
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Exile it", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player2, "Nested Shambler");

        harness.handleListChoice(player2, "Exile it");

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(shambler.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Reads a dying permanent's color as effects left it on the battlefield")
    void exilesPermanentMadeBlackByAnEffect() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        harness.addToBattlefield(player1, new DarkestHour());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(bears.getCard());
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("Exiles a discarded black card but not a discarded green one")
    void exilesDiscardedBlackCardOnly() {
        harness.addToBattlefield(player1, new SanctifierEnVec());
        Card shambler = new NestedShambler();
        Card chatterstorm = new Chatterstorm();
        harness.setHand(player2, new ArrayList<>(List.of(shambler, chatterstorm)));
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(chatterstorm);
        assertThat(gd.findExiledCard(shambler.getId())).isNotNull();
    }
}
