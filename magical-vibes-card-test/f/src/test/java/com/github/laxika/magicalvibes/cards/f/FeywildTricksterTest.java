package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ContactOtherPlane;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FeywildTrickster.class, ContactOtherPlane.class, PixieGuide.class})
class FeywildTricksterTest extends BaseCardTest {

    @Test
    void createsAFaerieDragonWhenControllerRollsADie() {
        harness.forceDieRolls(9);
        harness.addToBattlefield(player1, new FeywildTrickster());
        Card first = new PixieGuide();
        Card second = new PixieGuide();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Faerie Dragon");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLUE);
        assertThat(token.getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.FAERIE, CardSubtype.DRAGON);
        assertThat(token.getCard().hasKeyword(Keyword.FLYING)).isTrue();
    }

    @Test
    void doesNotTriggerForAnOpponentsRoll() {
        harness.forceDieRolls(9);
        harness.addToBattlefield(player1, new FeywildTrickster());
        harness.setLibrary(player2, List.of(new PixieGuide(), new PixieGuide()));
        harness.setHand(player2, List.of(new ContactOtherPlane()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player2, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Faerie Dragon"));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Faerie Dragon"));
    }

    @Test
    void createsOnlyOneTokenWhenRollingWithAdvantage() {
        harness.forceDieRolls(9, 9);
        harness.addToBattlefield(player1, new FeywildTrickster());
        harness.addToBattlefield(player1, new PixieGuide());
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide()));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Faerie Dragon"));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Faerie Dragon"))
                .hasSize(1);
    }

    @Test
    void triggersAgainForEachSeparateRoll() {
        harness.forceDieRolls(9, 9);
        harness.addToBattlefield(player1, new FeywildTrickster());
        harness.setLibrary(player1, List.of(new PixieGuide(), new PixieGuide(),
                new PixieGuide(), new PixieGuide()));
        harness.setHand(player1, List.of(new ContactOtherPlane(), new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castAndResolveInstant(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Faerie Dragon"))
                .hasSize(2);
    }
}
