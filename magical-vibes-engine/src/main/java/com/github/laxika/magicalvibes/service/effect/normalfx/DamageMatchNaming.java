package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Fixes the sources a resolving spell's or ability's {@link DamageMatch} names, for the effect it puts in force. */
@Component
@RequiredArgsConstructor
class DamageMatchNaming {

    private final GameQueryService gameQueryService;
    private final SubjectResolutionService subjectResolutionService;
    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final DamageSourceFilters damageSourceFilters;

    /**
     * {@code damage} with its sources as the spell or ability names them now, one for each object that deals it;
     * none when it names no source.
     */
    List<DamageMatch> withSourcesNamed(GameData gameData, StackEntry entry, CardEffect effect, DamageMatch damage) {
        if (damage.sources() != null) {
            PermanentPredicate sources = damageSourceFilters.fixed(gameData, entry, damage.sources());
            if (sources == null) {
                return List.of();
            }
            damage = damage.from(sources);
        }
        if (damage.sourceControllers() != null && !isJudgedLater(damage.sourceControllers())) {
            UUID controllerId = subjectResolutionService.player(gameData, entry, effect, damage.sourceControllers());
            if (controllerId == null) {
                return List.of();
            }
            damage = damage.fromSourcesControlledBy(Subjects.player(controllerId));
        }
        if (damage.dealers() == null) {
            return List.of(damage);
        }
        PermanentPredicate rule = switch (damage.dealers()) {
            case PermanentSubject.ControlledBy set -> subjectResolutionService.lastingRule(gameData, entry, effect, set);
            case PermanentSubject.Except except -> subjectResolutionService.lastingRule(gameData, entry, effect, except);
            default -> null;
        };
        if (rule != null) {
            return List.of(damage.withDealersNamed(rule));
        }
        List<DamageMatch> named = new ArrayList<>();
        for (UUID dealerId : dealerIds(gameData, entry, effect, damage.dealers())) {
            boolean spell = gameQueryService.findPermanentById(gameData, dealerId) == null
                    && gameData.stack.stream().anyMatch(onStack -> onStack.isIdentifiedBy(dealerId));
            named.add(damage.withDealerNamed(dealerId, spell ? gameData.graveyardEntryVersion(dealerId) : -1));
            // A later "source of your choice" may be this one even once it is gone (CR 609.7a).
            Card dealer = damageSourceChoiceSupport.sourceCard(gameData, dealerId);
            if (dealer != null) {
                gameData.addWaitingDamageSource(dealerId, dealer);
            }
        }
        return named;
    }

    private List<UUID> dealerIds(GameData gameData, StackEntry entry, CardEffect effect, PermanentSubject dealers) {
        return switch (dealers) {
            case PermanentSubject.Source ignored -> entry.getSourcePermanentId() == null ? List.of()
                    : List.of(entry.getSourcePermanentId());
            case PermanentSubject.Granter granter when granter.boundPermanentId() != null ->
                    List.of(granter.boundPermanentId());
            default -> subjectResolutionService.damageSourceIds(gameData, entry, effect, dealers);
        };
    }

    /** The one object whose damage {@code damage}, in force, is about as its log line names it, or {@code null}. */
    GameText.ObjectRef dealer(GameData gameData, DamageMatch damage) {
        UUID dealerId = damage.sourceId();
        if (dealerId == null) {
            return null;
        }
        Permanent permanent = gameQueryService.findPermanentById(gameData, dealerId);
        if (permanent != null) {
            return FaceDownVisibility.ref(gameData, permanent);
        }
        Card card = damageSourceChoiceSupport.sourceCard(gameData, dealerId);
        return card == null ? null : FaceDownVisibility.ref(gameData, card);
    }

    /** Whether {@code players} is judged as the damage would be dealt, not named as the spell or ability resolves. */
    static boolean isJudgedLater(PlayerSubject players) {
        return players instanceof PlayerSubject.You || players instanceof PlayerSubject.Each;
    }
}
