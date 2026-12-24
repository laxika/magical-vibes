import { BrowseCardInfo, Card } from '../services/websocket.service';

/** Maps a card-browser/deck-builder card info to the Card shape the card renderer expects. */
export function browseInfoToCard(info: BrowseCardInfo): Card {
  const powerNum = info.power != null ? (parseInt(info.power, 10) || 0) : null;
  const toughnessNum = info.toughness != null ? (parseInt(info.toughness, 10) || 0) : null;

  return {
    id: null,
    name: info.name,
    type: info.type,
    additionalTypes: info.additionalTypes ?? [],
    supertypes: info.supertypes ?? [],
    subtypes: info.subtypes ?? [],
    cardText: info.cardText,
    manaCost: info.manaCost,
    power: powerNum,
    toughness: toughnessNum,
    keywords: info.keywords ?? [],
    setCode: info.setCode,
    collectorNumber: info.collectorNumber,
    color: info.color,
    activatedAbilities: [],
    loyalty: info.loyalty,
    colors: (info.colors && info.colors.length > 0) ? info.colors : (info.color ? [info.color] : []),
    token: false,
    watermark: info.watermark ?? null,
    hasAlternateCastingCost: false,
    alternateCostManaCost: null,
    graveyardActivatedAbilities: [],
    prepareSpell: info.prepareSpell ? browseInfoToCard(info.prepareSpell) : null
  };
}
