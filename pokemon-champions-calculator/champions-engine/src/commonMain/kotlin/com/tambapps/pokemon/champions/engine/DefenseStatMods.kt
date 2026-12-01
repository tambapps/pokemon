package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.champions.data.Ability
import com.tambapps.pokemon.champions.data.Item
import com.tambapps.pokemon.champions.engine.description.CalcFactsBuilder

/** Ported from calcDefMods, scoped to the abilities of Champions and the items of its natdex data. */
internal object DefenseStatMods {

  fun resolve(
    defender: BattlePokemon,
    field: Battlefield,
    hitsPhysical: Boolean,
    facts: CalcFactsBuilder = CalcFactsBuilder(),
    defenderAbility: Ability = defender.resolvedAbility,
  ): List<Int> {
    val mods = mutableListOf<Int>()

    if (defenderAbility == Ability.FLOWER_GIFT && defender.species.name.value == "Cherrim" && field.weather == Weather.SUN && !hitsPhysical) {
      mods.add(0x1800)
      facts.defenderAbility(defenderAbility)
      facts.weather(field.weather)
    }
    val oneAndHalf = (defenderAbility == Ability.MARVEL_SCALE && defender.status.isNonHealthy && hitsPhysical) ||
      (defenderAbility == Ability.GRASS_PELT && field.terrain == Terrain.GRASSY && hitsPhysical)
    // the source reads the defender's own ability here, ignored or not (e.g. by Mold Breaker, which can't ignore it)
    val paradoxStat = defender.paradoxBoostedStat(field)
    if (oneAndHalf) {
      mods.add(0x1800)
      facts.defenderAbility(defenderAbility)
    } else if ((paradoxStat == BoostableStat.DEFENSE && hitsPhysical) || (paradoxStat == BoostableStat.SPECIAL_DEFENSE && !hitsPhysical)) {
      mods.add(0x14CD)
      facts.defenderAbility(defenderAbility)
    } else if (defenderAbility == Ability.FUR_COAT && hitsPhysical) {
      mods.add(0x2000)
      facts.defenderAbility(defenderAbility)
    }

    itemMod(defender, hitsPhysical)?.let {
      mods.add(it)
      facts.defenderItem(defender.effectiveItem)
    }

    return mods
  }

  /** The 1.5x items, else the 2x ones (Soul Dew's is only before Gen 7) */
  private fun itemMod(defender: BattlePokemon, hitsPhysical: Boolean): Int? {
    val item = defender.effectiveItem
    val species = defender.species.name.value
    val oneAndHalf = (item == Item.ASSAULT_VEST && !hitsPhysical) ||
      (item == Item.EVIOLITE && defender.species.canEvolve)
    if (oneAndHalf) return 0x1800
    val doubles = (item == Item.DEEP_SEA_SCALE && species == "Clamperl" && !hitsPhysical) ||
      (item == Item.METAL_POWDER && species == "Ditto" && hitsPhysical)
    return if (doubles) 0x2000 else null
  }
}
