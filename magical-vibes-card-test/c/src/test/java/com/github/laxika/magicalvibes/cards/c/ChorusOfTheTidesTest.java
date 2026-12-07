package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ChorusOfTheTides.class, Forest.class, GiantGrowth.class, Shock.class})
class ChorusOfTheTidesTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a spell that targets Chorus of the Tides triggers scry 1")
    void castingSpellThatTargetsChorusTriggersScry() {
        harness.addToBattlefield(player1, new ChorusOfTheTides());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        UUID chorusId = harness.getPermanentId(player1, "Chorus of the Tides");
        harness.castAndResolveInstant(player1, 0, chorusId);

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).hasSize(1);

        harness.getGameService().handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A spell that targets a player does not trigger Chorus of the Tides")
    void targetingPlayerDoesNotTriggerHeroic() {
        harness.addToBattlefield(player1, new ChorusOfTheTides());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNull();
    }

    @Test
    @DisplayName("An opponent's spell that targets Chorus of the Tides does not trigger it")
    void opponentsSpellDoesNotTriggerHeroic() {
        harness.addToBattlefield(player1, new ChorusOfTheTides());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        UUID chorusId = harness.getPermanentId(player1, "Chorus of the Tides");
        harness.castAndResolveInstant(player2, 0, chorusId);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNull();
    }

    @Test
    @DisplayName("Heroic can put the top card on the bottom before the targeting spell resolves")
    void heroicCanBottomTopCard() {
        harness.addToBattlefield(player1, new ChorusOfTheTides());
        harness.setHand(player1, List.of(new GiantGrowth()));
        Forest top = new Forest();
        Forest next = new Forest();
        harness.setLibrary(player1, List.of(top, next));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player1, "Chorus of the Tides"));

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).containsExactly(top);
        // The heroic trigger stays on the stack above Giant Growth until it finishes resolving (CR 608.2n).
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName())
                .containsExactly("Giant Growth", "Chorus of the Tides");
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(), List.of(0)));
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(next, top);
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Giant Growth");
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Heroic with an empty library does not require a scry choice")
    void heroicWithEmptyLibrary() {
        harness.addToBattlefield(player1, new ChorusOfTheTides());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player1, "Chorus of the Tides"));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Heroic still scries after an opponent kills Chorus in response")
    void heroicResolvesAfterSourceLeavesBattlefield() {
        harness.addToBattlefield(player1, new ChorusOfTheTides());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.setHand(player2, List.of(new Shock()));
        Forest top = new Forest();
        harness.setLibrary(player1, List.of(top));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.RED, 1);
        UUID chorusId = harness.getPermanentId(player1, "Chorus of the Tides");

        harness.castInstant(player1, 0, chorusId);
        harness.castAndResolveInstant(player2, 0, chorusId);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.passBothPriorities();

        PendingInteraction.Scry scry = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(scry).isNotNull();
        assertThat(scry.cards()).containsExactly(top);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.passBothPriorities();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
        assertThat(gd.stack).isEmpty();
    }
}
