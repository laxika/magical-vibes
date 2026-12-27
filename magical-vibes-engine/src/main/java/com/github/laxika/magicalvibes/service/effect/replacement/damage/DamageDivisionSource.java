package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DamagePortion;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.replacement.UndividedDamage;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Asks whose damage an effect prevents or redirects when it takes only part of what several sources would deal at the
 * same time: the player, or the controller of the permanent, that the damage would be dealt to chooses (CR 615.7). One
 * source is decided at a time, each option an amount of its damage, and nothing else applies to the event until all of
 * it is divided. Damage it redirects is dealt to its new recipient together, once it is.
 */
@Component
@RequiredArgsConstructor
public class DamageDivisionSource implements ReplacementCandidateSource<DamageEvent> {

    private static final String FAMILY = "DamageDivision";

    private final GameQueryService gameQueryService;
    private final ObjectProvider<DamageSupport> damageSupport;

    @Override
    public Class<DamageEvent> eventType() {
        return DamageEvent.class;
    }

    @Override
    public List<ReplacementOption> applicable(GameData gameData, DamageEvent event) {
        UndividedDamage undivided = event.undivided();
        if (undivided == null) {
            return List.of();
        }
        DamagePortion source = event.portions().get(undivided.nextPortion());
        int others = 0;
        List<DamagePortion> otherSources = new ArrayList<>();
        for (int i = event.nextUndividedPortion(undivided.nextPortion() + 1); i >= 0;
             i = event.nextUndividedPortion(i + 1)) {
            others += event.portions().get(i).amount();
            otherSources.add(event.portions().get(i));
        }
        List<ReplacementOption> options = new ArrayList<>();
        for (int taken = Math.min(source.amount(), undivided.amount());
             taken >= Math.max(0, undivided.amount() - others); taken--) {
            // The applied keys only grow while the damage is divided, so no two divisions share a key.
            options.add(new ReplacementOption(FAMILY + ":" + event.appliedKeys().size() + ":" + taken,
                    label(gameData, undivided, source, taken, otherSources),
                    ReplacementOption.Kind.DIVISION, true));
        }
        return options;
    }

    /** "Prevent 3 damage from X and 2 from Y" when that leaves nothing to choose, "Prevent 3 damage from X" else. */
    private GameText label(GameData gameData, UndividedDamage undivided, DamagePortion source, int taken,
                           List<DamagePortion> otherSources) {
        GameText.Builder label = GameText.builder().text((undivided.isRedirected() ? "Redirect " : "Prevent ") + taken
                + " damage from ").ref(sourceName(gameData, source));
        if (otherSources.size() == 1) {
            label.text(" and " + (undivided.amount() - taken) + " from ").ref(sourceName(gameData, otherSources.getFirst()));
        }
        return label.build();
    }

    private GameText.ObjectRef sourceName(GameData gameData, DamagePortion portion) {
        Permanent source = gameQueryService.findPermanentById(gameData, portion.sourceId());
        return source != null ? FaceDownVisibility.ref(gameData, source)
                : FaceDownVisibility.ref(gameData, portion.own().entry());
    }

    @Override
    public DamageEvent transform(GameData gameData, DamageEvent event, ReplacementOption option) {
        return event.withTakenFromNext(taken(option));
    }

    @Override
    public ApplyResult<DamageEvent> apply(GameData gameData, DamageEvent event, ReplacementOption option) {
        DamageEvent after = transform(gameData, event, option);
        if (event.undivided().isRedirected() && after.undivided() == null) {
            damageSupport.getObject().redirect(gameData, event.takenDamage(taken(option)),
                    event.undivided().destinationId());
        }
        return new ApplyResult.Applied<>(after);
    }

    private static int taken(ReplacementOption option) {
        return Integer.parseInt(option.key().substring(option.key().lastIndexOf(':') + 1));
    }
}
