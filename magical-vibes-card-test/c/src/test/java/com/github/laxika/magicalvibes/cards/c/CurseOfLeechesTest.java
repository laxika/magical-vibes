package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.l.LeechingLurker;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CurseOfLeeches.class, LeechingLurker.class})
class CurseOfLeechesTest extends BaseCardTest {

    @Test
    @DisplayName("At the enchanted player's upkeep by day, they lose 1 life and its controller gains 1")
    void enchantedPlayerLosesLifeAndControllerGainsLifeOnUpkeep() {
        placeCurse(player1, player2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        advanceToUpkeepByDay(player2, player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("As it becomes night, it transforms into Leeching Lurker and is no longer attached")
    void transformsIntoLeechingLurkerAtNight() {
        Permanent curse = placeCurse(player1, player2);
        gd.dayNight = DayNight.DAY;
        LastTurnFixtures.noSpellsCast(gd);

        advanceToUpkeep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(curse.getCard()).isInstanceOf(LeechingLurker.class);
        assertThat(curse.isTransformed()).isTrue();
        assertThat(curse.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("As it becomes day, the Lurker transforms and its controller chooses the player it is attached to")
    void transformsIntoCurseOfLeechesAtDayAndAttachesToChosenPlayer() {
        Permanent curse = placeCurse(player1, player2);
        curse.setCard(curse.getOriginalCard().getBackFaceCard());
        curse.setTransformed(true);
        curse.setAttachedTo(null);
        gd.dayNight = DayNight.NIGHT;
        gd.previousTurnActivePlayerId = player2.getId();
        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);

        harness.performUntapStep(player1);

        assertThat(curse.getCard()).isInstanceOf(CurseOfLeeches.class);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(curse.getAttachedTo()).isEqualTo(player2.getId());
        assertThat(curse.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Casting it when it is neither day nor night makes it day and enchants the target player")
    void castingEstablishesDayAndEnchantsTargetPlayer() {
        gd.dayNight = DayNight.NEITHER;
        harness.setHand(player1, List.of(new CurseOfLeeches()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();

        Permanent curse = findPermanent(player1, "Curse of Leeches");
        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(curse.getAttachedTo()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Cast at night, it enters as an unattached Leeching Lurker")
    void castingAtNightEntersAsUnattachedLurker() {
        gd.dayNight = DayNight.NIGHT;
        harness.setHand(player1, List.of(new CurseOfLeeches()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();

        Permanent lurker = findPermanent(player1, "Leeching Lurker");
        assertThat(lurker.isTransformed()).isTrue();
        assertThat(lurker.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Nothing happens at the upkeep of a player it doesn't enchant")
    void doesNotDrainDuringUnenchantedPlayersUpkeep() {
        placeCurse(player1, player2);

        advanceToUpkeepByDay(player1, player2);
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Enchanting its own controller, it makes them lose 1 life and gain 1 life")
    void enchantingControllerLosesAndGainsOneLife() {
        placeCurse(player1, player1);

        advanceToUpkeepByDay(player1, player2);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("It stays day when the previous turn's active player cast a spell")
    void staysDayWhenPreviousActivePlayerCastOneSpell() {
        Permanent curse = placeCurse(player1, player2);
        gd.dayNight = DayNight.DAY;
        gd.previousTurnActivePlayerId = player2.getId();
        LastTurnFixtures.spellsCast(gd, player2.getId(), 1);

        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(curse.isTransformed()).isFalse();
        assertThat(curse.getAttachedTo()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Leeching Lurker gains its controller life for its combat damage")
    void lurkerGainsLifeFromCombatDamage() {
        Permanent curse = placeCurse(player1, player2);
        gd.dayNight = DayNight.DAY;
        LastTurnFixtures.noSpellsCast(gd);
        harness.performUntapStep(player1);

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
        assertThat(curse.getAttachedTo()).isNull();
    }

    /** {@code previous} cast a spell in the turn before, so it stays day (CR 732.2a) and the Curse doesn't transform. */
    private void advanceToUpkeepByDay(Player active, Player previous) {
        gd.dayNight = DayNight.DAY;
        gd.previousTurnActivePlayerId = previous.getId();
        LastTurnFixtures.spellsCast(gd, previous.getId(), 1);
        advanceToUpkeep(active);
        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
    }

    private Permanent placeCurse(Player controller, Player enchantedPlayer) {
        Permanent permanent = harness.addToBattlefieldAndReturn(controller, new CurseOfLeeches());
        permanent.setAttachedTo(enchantedPlayer.getId());
        return permanent;
    }
}
