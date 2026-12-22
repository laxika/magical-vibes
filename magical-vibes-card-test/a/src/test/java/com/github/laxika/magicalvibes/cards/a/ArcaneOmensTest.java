package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.w.WiltLeafLiege;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcaneOmens.class, GrizzlyBears.class, SerraAngel.class, LightningBolt.class, GiantGrowth.class, WiltLeafLiege.class,
        Twincast.class})
class ArcaneOmensTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving with Converge 1 discards one card from target player's hand")
    void resolvesDiscardingOneCard() {
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new SerraAngel(), new LightningBolt())));
        harness.setHand(player1, List.of(new ArcaneOmens()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Resolving with Converge 5 discards five cards when possible")
    void resolvesDiscardingFiveCards() {
        harness.setHand(player2, new ArrayList<>(List.of(
                new GrizzlyBears(), new SerraAngel(), new LightningBolt(),
                new GiantGrowth(), new GrizzlyBears(), new SerraAngel())));
        harness.setHand(player1, List.of(new ArcaneOmens()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        for (int i = 0; i < 5; i++) {
            harness.handleCardChosen(player2, 0);
        }

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(5);
    }

    @Test
    @DisplayName("With no mana spent to cast it, the target player discards no cards")
    void noManaSpentDiscardsNothing() {
        harness.setHand(player2, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.setHand(player1, List.of());
        ArcaneOmens omens = new ArcaneOmens();
        gd.stack.add(new StackEntry(
                StackEntryType.SORCERY_SPELL,
                omens,
                player1.getId(),
                "Arcane Omens",
                omens.getSpellEffects(),
                0,
                player2.getId(),
                null
        ));

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A copy of the spell discards nothing, while the original still counts the colors spent on it")
    void copyCountsNoColorsAndOriginalKeepsItsCount() {
        ArcaneOmens omens = new ArcaneOmens();
        harness.setHand(player1, List.of(omens));
        harness.setHand(player2, List.of(new Twincast(), new GrizzlyBears(), new SerraAngel(), new LightningBolt()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, omens.getId());
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(3);

        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertInHand(player2, "Lightning Bolt");
    }

    @Test
    @DisplayName("Colorless mana does not add a color to converge")
    void colorlessManaDoesNotIncreaseDiscardCount() {
        harness.setHand(player1, List.of(new ArcaneOmens()));
        harness.setHand(player2, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 1);

        harness.assertInGraveyard(player2, "Serra Angel");
        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A player with fewer than X cards discards their entire hand")
    void discardsOnlyAvailableCards() {
        harness.setHand(player1, List.of(new ArcaneOmens()));
        harness.setHand(player2, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An empty hand does not require a discard choice")
    void emptyHandResolvesWithoutChoice() {
        harness.setHand(player1, List.of(new ArcaneOmens()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Arcane Omens");
    }

    @Test
    @DisplayName("Self-targeted discard does not apply opponent-caused discard replacements")
    void selfTargetDoesNotPutWiltLeafLiegeOntoBattlefield() {
        harness.setHand(player1, List.of(new ArcaneOmens(), new WiltLeafLiege(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castSorcery(player1, 0, player1.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Wilt-Leaf Liege");
        harness.assertNotOnBattlefield(player1, "Wilt-Leaf Liege");
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
