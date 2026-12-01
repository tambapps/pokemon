package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.champions.data.Ability
import com.tambapps.pokemon.champions.data.Move

// ported from abilityIgnore
internal val MOLD_BREAKERS = setOf(Ability.MOLD_BREAKER, Ability.TERAVOLT, Ability.TURBOBLAZE)

/** The moves ignoring the target's ability like Mold Breaker does (the Z-Moves and G-Max moves of the source aside) */
private val ABILITY_IGNORING_MOVES = setOf("Moongeist Beam", "Sunsteel Strike", "Photon Geyser")

/** The abilities neither Mold Breaker nor the moves ignoring abilities ignore */
internal val UNIGNORABLE_ABILITIES = setOf(
  Ability.SHADOW_SHIELD, Ability.FULL_METAL_BODY, Ability.PRISM_ARMOR, Ability.AS_ONE, Ability.PROTOSYNTHESIS,
  Ability.QUARK_DRIVE, Ability.TABLETS_OF_RUIN, Ability.VESSEL_OF_RUIN, Ability.SWORD_OF_RUIN, Ability.BEADS_OF_RUIN,
)

/** Whether [attacker]'s [move] ignores the target's ability (but [UNIGNORABLE_ABILITIES]) and its ally's Friend Guard */
internal fun ignoresAbilities(attacker: BattlePokemon, move: Move): Boolean =
  attacker.resolvedAbility in MOLD_BREAKERS || move.name.value in ABILITY_IGNORING_MOVES
