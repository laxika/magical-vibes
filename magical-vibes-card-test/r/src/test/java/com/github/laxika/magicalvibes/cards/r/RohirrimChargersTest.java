package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.s.SongOfTheDryads;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.l.LothlorienBlade;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RohirrimChargers.class, Forest.class, LothlorienBlade.class,
        SongOfTheDryads.class})
class RohirrimChargersTest extends BaseCardTest {

    @Test
    @DisplayName("Exerting reveals an Equipment and attaches it to the exerted creature")
    void exertingRevealsAndAttachesEquipment() {
        Permanent chargers = addCreatureReady(player1, new RohirrimChargers());
        harness.setLibrary(player1, List.of(new Forest(), new LothlorienBlade()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent blade = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof LothlorienBlade)
                .findFirst()
                .orElseThrow();
        assertThat(blade.getAttachedTo()).isEqualTo(chargers.getId());
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Forest");
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, chargers.getId())).isPositive();
    }

    @Test
    @DisplayName("Declining exert does not reveal or attach an Equipment")
    void decliningExertDoesNothing() {
        Permanent chargers = addCreatureReady(player1, new RohirrimChargers());
        harness.setLibrary(player1, List.of(new Forest(), new LothlorienBlade()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, chargers.getId())).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof LothlorienBlade);
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getClass)
                .containsExactly(Forest.class, LothlorienBlade.class);
    }

    @Test
    @DisplayName("With the exerted creature gone the Equipment still enters, unattached, and the rest go to the bottom")
    void equipmentEntersUnattachedWhenTheCreatureIsGone() {
        Permanent chargers = addCreatureReady(player1, new RohirrimChargers());
        harness.setLibrary(player1, List.of(new Forest(), new LothlorienBlade(), new LothlorienBlade()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        gd.playerBattlefields.get(player1.getId()).remove(chargers);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Lothlórien Blade")).singleElement()
                .satisfies(blade -> assertThat(blade.getAttachedTo()).isNull());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Lothlórien Blade", "Forest");
    }

    @Test
    @DisplayName("An Equipment that can't be attached to the exerted creature enters unattached")
    void equipmentEntersUnattachedWhenItCannotEquip() {
        Permanent chargers = addCreatureReady(player1, new RohirrimChargers());
        harness.setLibrary(player1, List.of(new LothlorienBlade()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.addToBattlefieldAndReturn(player2, new SongOfTheDryads()).setAttachedTo(chargers.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, chargers)).isFalse();
        assertThat(findPermanent(player1, "Lothlórien Blade").getAttachedTo()).isNull();
    }
}
