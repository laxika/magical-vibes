package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.k.KishlaVillage;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SaheeliConsulOfOversight.class, Opt.class, KishlaVillage.class, Forest.class})
class SaheeliConsulOfOversightTest extends BaseCardTest {

    @Test
    @DisplayName("Scrying creates a 1/1 flying Thopter artifact token")
    void scryCreatesThopter() {
        harness.addToBattlefield(player1, new SaheeliConsulOfOversight());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        scryWithOpt();

        List<Permanent> thopters = thopters();
        assertThat(thopters).hasSize(1);
        Permanent thopter = thopters.getFirst();
        assertThat(thopter.getCard().isToken()).isTrue();
        assertThat(thopter.getCard().getPower()).isEqualTo(1);
        assertThat(thopter.getCard().getToughness()).isEqualTo(1);
        assertThat(thopter.getCard().getKeywords()).contains(Keyword.FLYING);
        assertThat(thopter.getCard().hasType(CardType.ARTIFACT)).isTrue();
    }

    @Test
    @DisplayName("Surveilling creates a Thopter token")
    void surveilCreatesThopter() {
        harness.addToBattlefield(player1, new SaheeliConsulOfOversight());
        Permanent village = addReadyVillage();
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        surveilWith(village);

        assertThat(thopters()).hasSize(1);
    }

    @Test
    @DisplayName("Scrying then surveilling in the same turn creates only one Thopter")
    void triggersOnlyOnceEachTurn() {
        harness.addToBattlefield(player1, new SaheeliConsulOfOversight());
        Permanent village = addReadyVillage();
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        scryWithOpt();
        surveilWith(village);

        assertThat(thopters()).hasSize(1);
    }

    private Permanent addReadyVillage() {
        Permanent village = harness.addToBattlefieldAndReturn(player1, new KishlaVillage());
        village.untap();
        return village;
    }

    private void scryWithOpt() {
        harness.castFromHand(player1, new Opt(), "{U}");
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.passBothPriorities();
    }

    private void surveilWith(Permanent village) {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(village), 1, null, null);
        harness.passBothPriorities();
        answer();
    }

    private void answer() {
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
        harness.passBothPriorities();
    }

    private List<Permanent> thopters() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getSubtypes().contains(CardSubtype.THOPTER))
                .toList();
    }
}
