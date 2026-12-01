package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.PokeType
import com.tambapps.pokemon.champions.data.Ability
import com.tambapps.pokemon.champions.data.ChampionsDex
import com.tambapps.pokemon.champions.data.Item
import com.tambapps.pokemon.champions.data.Move
import com.tambapps.pokemon.champions.engine.description.CalcFactsBuilder

/** Ported from getMoveEffectiveness/getSingleTypeEffectiveness, scoped to mechanics reachable in Champions (no Tera, no Ring Target/Thousand Arrows edge items). */
object TypeEffectivenessCalculator {

  /** [effectiveType] is the move's type after Weather Ball/Terrain Pulse/-ate-ability resolution -- see [effectiveTypeOf]. */
  fun effectivenessOf(move: Move, effectiveType: PokeType, attacker: BattlePokemon, defender: BattlePokemon, field: Battlefield): Double =
    effectivenessOf(move, effectiveType, attacker, defender, field, CalcFactsBuilder())

  /** [defenderAbility]: the defender's ability as the move sees it, none when ignored (e.g. by Mold Breaker) */
  internal fun effectivenessOf(
    move: Move,
    effectiveType: PokeType,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    field: Battlefield,
    facts: CalcFactsBuilder,
    defenderAbility: Ability = defender.resolvedAbility,
  ): Double {
    // Struggle is Typeless: always neutral, no immunities, regardless of the defender's types.
    if (move.name.value == STRUGGLE_MOVE_NAME) return 1.0

    val primary = singleTypeEffectiveness(move, effectiveType, defender.species.primaryType, attacker, defender, field, facts)
    val secondary = defender.species.secondaryType
      ?.takeIf { it != defender.species.primaryType }
      ?.let { singleTypeEffectiveness(move, effectiveType, it, attacker, defender, field, facts) }
      ?: 1.0
    val effectiveness = primary * secondary
    // overrideTypeEffectiveness. Tera Shell at full HP: any hit not very effective, the source then writing it as the
    // attacker's ability
    if (defenderAbility == Ability.TERA_SHELL && defender.hp == defender.maxHp && effectiveness > 0.5) {
      facts.attackerAbility(Ability.TERA_SHELL)
      return 0.5
    }
    // An Iron Ball grounds its Flying-type holder, which then takes neutral Ground damage whatever its other type (e.g.
    // 1x on Charizard, not the 2x of its Fire type), unlike being grounded by Gravity; Thousand Arrows too.
    // Since Generation V: https://bulbapedia.bulbagarden.net/wiki/Iron_Ball
    val groundOverride = defender.hasType(PokeType.FLYING) && effectiveType == PokeType.GROUND &&
      (move.name.value == "Thousand Arrows" || defender.effectiveItem == Item.IRON_BALL) && !field.isGravity
    return if (groundOverride) 1.0 else effectiveness
  }

  private fun singleTypeEffectiveness(
    move: Move,
    effectiveType: PokeType,
    defendingType: PokeType,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    field: Battlefield,
    facts: CalcFactsBuilder,
  ): Double {
    // Scrappy/Mind's Eye are the ATTACKER's ability: they let normally-blocked Normal/Fighting moves hit Ghosts.
    val bypassesGhostImmunity = (attacker.resolvedAbility == Ability.SCRAPPY || attacker.resolvedAbility == Ability.MIND_S_EYE) &&
      defendingType == PokeType.GHOST &&
      (effectiveType == PokeType.NORMAL || effectiveType == PokeType.FIGHTING)
    if (bypassesGhostImmunity) {
      facts.attackerAbility(attacker.resolvedAbility)
      return 1.0
    }

    val groundHitsFlying = (field.isGravity || defender.effectiveItem == Item.IRON_BALL) &&
      defendingType == PokeType.FLYING &&
      effectiveType == PokeType.GROUND
    if (groundHitsFlying) {
      if (field.isGravity) facts.isGravity = true else facts.defenderItem(defender.effectiveItem)
      return 1.0
    }

    if (move.name.value == "Freeze-Dry" && defendingType == PokeType.WATER) return 2.0
    if (move.name.value == "Nihil Light" && defendingType == PokeType.FAIRY) return 1.0

    var effectiveness = ChampionsDex.typeChart.effectivenessOf(effectiveType, defendingType)
    if (defender.effectiveItem == Item.RING_TARGET && effectiveness == 0.0) {
      facts.defenderItem(defender.effectiveItem)
      effectiveness = 1.0
    }
    if (move.name.value == "Flying Press") {
      effectiveness *= ChampionsDex.typeChart.effectivenessOf(PokeType.FLYING, defendingType)
    }
    return effectiveness
  }
}
