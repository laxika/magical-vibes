package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LanternSpirit;
import com.github.laxika.magicalvibes.cards.c.ChoreographedSparks;
import com.github.laxika.magicalvibes.cards.h.HardenedAcademic;
import com.github.laxika.magicalvibes.cards.s.ShikoParagonOfTheWay;
import com.github.laxika.magicalvibes.cards.s.SuspendAggression;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AntiquitiesOnTheLoose.class, LanternSpirit.class, ChoreographedSparks.class, HardenedAcademic.class,
        SuspendAggression.class, ShikoParagonOfTheWay.class})
class AntiquitiesOnTheLooseTest extends BaseCardTest {

    private List<Permanent> spiritTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && p.getCard().getName().equals("Spirit"))
                .toList();
    }

    private List<Permanent> spiritsYouControl() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getSubtypes().contains(CardSubtype.SPIRIT))
                .toList();
    }

    @Test
    @DisplayName("Normal cast creates two 2/2 red and white Spirit tokens without counters")
    void normalCastCreatesSpiritsWithoutCounters() {
        harness.setHand(player1, List.of(new AntiquitiesOnTheLoose()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        List<Permanent> spirits = spiritTokens();
        assertThat(spirits).hasSize(2);
        for (Permanent spirit : spirits) {
            assertThat(spirit.getCard().getPower()).isEqualTo(2);
            assertThat(spirit.getCard().getToughness()).isEqualTo(2);
            assertThat(spirit.getCard().getColors()).containsExactlyInAnyOrder(CardColor.RED, CardColor.WHITE);
            assertThat(spirit.getCard().getSubtypes()).contains(CardSubtype.SPIRIT);
            assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }
    }

    @Test
    @DisplayName("Flashback creates Spirit tokens with +1/+1 counters on each Spirit you control")
    void flashbackCreatesSpiritsWithCounters() {
        harness.setGraveyard(player1, List.of(new AntiquitiesOnTheLoose()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, null);

        List<Permanent> spirits = spiritTokens();
        assertThat(spirits).hasSize(2);
        for (Permanent spirit : spirits) {
            assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Flashback puts +1/+1 counters on Spirits already on the battlefield")
    void flashbackCountersExistingSpirits() {
        harness.setGraveyard(player1, List.of(new AntiquitiesOnTheLoose()));
        Permanent existingSpirit = harness.addToBattlefieldAndReturn(player1, new LanternSpirit());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(spiritTokens()).hasSize(2);
        assertThat(spiritsYouControl()).hasSize(3);
        assertThat(existingSpirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        for (Permanent spirit : spiritsYouControl()) {
            assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Flashback exiles Antiquities on the Loose after resolving")
    void flashbackExilesAfterResolving() {
        harness.setGraveyard(player1, List.of(new AntiquitiesOnTheLoose()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, null);

        harness.assertNotInGraveyard(player1, "Antiquities on the Loose");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Antiquities on the Loose"));
    }

    @Test
    @DisplayName("Flashback puts the sorcery on stack as cast from graveyard")
    void flashbackPutsSpellOnStackFromGraveyard() {
        harness.setGraveyard(player1, List.of(new AntiquitiesOnTheLoose()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castFlashback(player1, 0);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Antiquities on the Loose");
        assertThat(entry.isCastWithFlashback()).isTrue();
        assertThat(entry.getSourceZone()).isEqualTo(Zone.GRAVEYARD);
    }

    @Test
    @DisplayName("Casting from hand does not add counters to existing Spirits")
    void handCastDoesNotCounterExistingSpirits() {
        harness.setHand(player1, List.of(new AntiquitiesOnTheLoose(), new AntiquitiesOnTheLoose()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(spiritTokens()).hasSize(4).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Test
    @DisplayName("Flashback does not put counters on opposing Spirits")
    void flashbackDoesNotCounterOpposingSpirits() {
        Permanent opposingSpirit = harness.addToBattlefieldAndReturn(player2, new LanternSpirit());
        harness.setGraveyard(player1, List.of(new AntiquitiesOnTheLoose()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(opposingSpirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(spiritTokens()).hasSize(2).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @DisplayName("A copy of a flashback spell creates tokens without counters because it was not cast")
    void copiedFlashbackSpellDoesNotAddCounters() {
        AntiquitiesOnTheLoose spell = new AntiquitiesOnTheLoose();
        harness.setGraveyard(player1, List.of(spell));
        harness.setHand(player1, List.of(new ChoreographedSparks()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castFlashback(player1, 0);
        harness.castInstant(player1, 0, 0, spell.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(spiritTokens()).hasSize(2).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());

        harness.passBothPriorities();

        assertThat(spiritTokens()).hasSize(4).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @DisplayName("Casting from exile puts counters on Spirits you control but not on your other creatures")
    void exileCastCountersOnlySpirits() {
        Permanent nonSpirit = harness.addToBattlefieldAndReturn(player1, new HardenedAcademic());
        Permanent opposingSpirit = harness.addToBattlefieldAndReturn(player2, new LanternSpirit());
        AntiquitiesOnTheLoose spell = new AntiquitiesOnTheLoose();
        harness.setLibrary(player1, List.of(spell));
        harness.setHand(player1, List.of(new SuspendAggression()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, opposingSpirit.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, spell.getId());
        harness.passBothPriorities();

        assertThat(spiritTokens()).hasSize(2).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
        assertThat(nonSpirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertInGraveyard(player1, "Antiquities on the Loose");
    }

    @Test
    @DisplayName("A copy of the card that is cast from exile puts counters on each Spirit you control")
    void copyCastFromExileAddsCounters() {
        AntiquitiesOnTheLoose spell = new AntiquitiesOnTheLoose();
        harness.setGraveyard(player1, List.of(spell));
        harness.castFromHand(player1, new ShikoParagonOfTheWay(), "{2}{U}{R}{W}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(spiritTokens()).hasSize(2);
        assertThat(spiritsYouControl()).hasSize(3).allSatisfy(spirit ->
                assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }
}
