package io.github.michael3dprint.mybambuddy.ui.filament

import io.github.michael3dprint.mybambuddy.domain.model.AmsUnit
import io.github.michael3dprint.mybambuddy.domain.model.Spool
import io.github.michael3dprint.mybambuddy.domain.policy.SlotLoadAssessment

/** An assignment the user has asked for and still has to confirm. */
data class PendingAssignment(val spool: Spool, val unit: AmsUnit, val trayId: Int, val assessment: SlotLoadAssessment)

/** A spool and slot the user has picked, waiting for them to put the spool in by hand and tap Loaded (design 55). [units] is every AMS unit the screen knew. */
data class PendingInsert(val spool: Spool, val unit: AmsUnit, val trayId: Int, val units: List<AmsUnit>, val assessment: SlotLoadAssessment)
