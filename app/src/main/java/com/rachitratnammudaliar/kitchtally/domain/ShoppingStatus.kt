package com.rachitratnammudaliar.kitchtally.domain

/** Where an item stands on the shopping list: one choice instead of three overlapping switches. */
enum class ShoppingStatus(val label: String, val hint: String) {
    AUTO("Automatic", "On the list when it runs out or runs low"),
    ADD("Add now", "On your shopping list now, even if some is left"),
    UNSURE("Not sure", "Kept off the list, even when it runs out, until you decide"),
    NEVER("No need again", "Never on the list. Shown last under All items");

    companion object {
        /** No need again wins over Not sure, which wins over Add now. */
        fun of(refillNeeded: Boolean, unsure: Boolean, noRebuy: Boolean): ShoppingStatus = when {
            noRebuy -> NEVER
            unsure -> UNSURE
            refillNeeded -> ADD
            else -> AUTO
        }
    }

    val refillNeeded: Boolean get() = this == ADD
    val unsure: Boolean get() = this == UNSURE
    val noRebuy: Boolean get() = this == NEVER
}
