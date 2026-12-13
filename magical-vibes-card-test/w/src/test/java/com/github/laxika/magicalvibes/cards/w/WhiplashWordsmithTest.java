package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WhiplashWordsmith.class})
class WhiplashWordsmithTest extends BaseCardTest {

    @Test
    @DisplayName("Enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent wordsmith = castWordsmith();

        assertThat(wordsmith.isPrepared()).isTrue();
        assertThat(wordsmith.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Has no flying or haste while no opponent was dealt noncombat damage this turn")
    void noKeywordsWithoutDamage() {
        Permanent wordsmith = castWordsmith();

        assertThat(gqs.hasKeyword(gd, wordsmith, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, wordsmith, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Vicious Verse damages the opponent and grants flying and haste for the turn")
    void viciousVerseGrantsFlyingAndHaste() {
        Permanent wordsmith = castWordsmith();
        int life = gd.playerLifeTotals.get(player2.getId());

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castFromExile(player1, wordsmith.getPreparedSpellCardId(), player2.getId());
        assertThat(wordsmith.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(life - 1);
        assertThat(gqs.hasKeyword(gd, wordsmith, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, wordsmith, Keyword.HASTE)).isTrue();
    }

    private Permanent castWordsmith() {
        harness.setHand(player1, List.of(new WhiplashWordsmith()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Whiplash Wordsmith");
    }
}
