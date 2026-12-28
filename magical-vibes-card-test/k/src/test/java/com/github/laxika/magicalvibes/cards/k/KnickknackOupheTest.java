package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.a.AncestralMask;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.s.SpreadingAlgae;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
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

@CardUsed({KnickknackOuphe.class, HolyStrength.class, AncestralMask.class, SpreadingAlgae.class})
class KnickknackOupheTest extends BaseCardTest {

    @Test
    @DisplayName("enters with X counters and puts an eligible Aura onto the battlefield attached")
    void entersWithCountersAndPutsEligibleAuraOntoBattlefield() {
        KnickknackOuphe ouphe = new KnickknackOuphe();
        Card eligibleAura = new HolyStrength();
        Card tooExpensiveAura = new AncestralMask();
        harness.setHand(player1, List.of(ouphe));
        harness.setLibrary(player1, List.of(eligibleAura, tooExpensiveAura));
        harness.addMana(player1, ManaColor.GREEN, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(2).build());
        harness.passBothPriorities();
        resolveAllTriggers();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.allCards()).containsExactly(eligibleAura, tooExpensiveAura);
        assertThat(choice.validCardIds()).containsExactly(eligibleAura.getId());

        harness.handleMultipleCardsChosen(player1, List.of(eligibleAura.getId()));

        Permanent ouphePermanent = findPermanent(player1, "Knickknack Ouphe");
        Permanent auraPermanent = findPermanent(player1, "Holy Strength");
        assertThat(ouphePermanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(auraPermanent.getAttachedTo()).isEqualTo(ouphePermanent.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(tooExpensiveAura);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
    @Test
    @DisplayName("An Aura with nothing it could enchant can't be chosen and goes to the bottom with the rest")
    void auraWithNoLegalHostStaysInLibrary() {
        KnickknackOuphe ouphe = new KnickknackOuphe();
        Card algae = new SpreadingAlgae();
        Card other = new AncestralMask();
        harness.setHand(player1, List.of(ouphe));
        harness.setLibrary(player1, List.of(algae, other));
        harness.addMana(player1, ManaColor.GREEN, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(2).build());
        harness.passBothPriorities();
        resolveAllTriggers();

        // Spreading Algae enchants a Swamp, and there is none: it can't be chosen at all (ruling), so nothing is asked.
        harness.assertNotOnBattlefield(player1, "Spreading Algae");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(algae);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(algae, other);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
